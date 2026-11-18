// Command veil-daemon runs Xray-core on Linux with the same JSON config the
// Veil Android app passes to Libv2ray.StartLoop. It fills in the fields the app
// leaves to VpnService: the TUN interface addresses and the routes.
//
// Without -c the daemon starts idle and waits for commands on the unix socket
// (status/start/stop/reload/version), see veilctl.
package main

import (
	"context"
	"encoding/json"
	"flag"
	"fmt"
	"log"
	"os"
	"os/signal"
	"strings"
	"syscall"

	"github.com/venterum/veil/veil-daemon/internal/ctl"
	clog "github.com/xtls/xray-core/common/log"
	core "github.com/xtls/xray-core/core"
	coreserial "github.com/xtls/xray-core/infra/conf/serial"
	_ "github.com/xtls/xray-core/main/distro/all"
)

var buildVersion = "dev"

func main() {
	log.SetFlags(0)
	log.SetPrefix("veil-daemon: ")
	// Xray logs to stdout by default, which would corrupt -test output.
	clog.RegisterHandler(clog.NewLogger(clog.CreateStderrLogWriter()))

	configPath := flag.String("c", "", "start with this config; without it the daemon waits for a start command")
	socketPath := flag.String("socket", ctl.DefaultSocketPath(), "control socket path; empty disables it")
	validate := flag.Bool("test", false, "validate the config and print the effective JSON without starting")
	gateway := flag.String("tun-gateway", "10.77.0.1/30", "TUN interface addresses, comma separated, when the config has none")
	routes := flag.String("tun-routes", "0.0.0.0/1,128.0.0.0/1", "routes via TUN, comma separated; add ::/1,8000::/1 for IPv6")
	tunDNS := flag.Bool("tun-dns", false, "point systemd-resolved at the TUN gateway (needs resolvectl)")
	version := flag.Bool("version", false, "print the version and exit")
	flag.Parse()

	if *version {
		fmt.Printf("veil-daemon %s, Xray-core %s\n", buildVersion, core.Version())
		return
	}

	tun := tunOptions{gateway: *gateway, routes: *routes, dns: *tunDNS}

	if *validate {
		if *configPath == "" {
			flag.Usage()
			os.Exit(2)
		}
		raw, err := os.ReadFile(*configPath)
		if err != nil {
			log.Fatalf("%v", err)
		}
		effective, _, err := applyLinuxTunDefaults(raw, tun)
		if err != nil {
			log.Fatalf("%s: %v", *configPath, err)
		}
		if _, err := coreserial.LoadJSONConfig(strings.NewReader(string(effective))); err != nil {
			log.Fatalf("%s: %v", *configPath, err)
		}
		os.Stdout.Write(effective)
		return
	}

	d := newDaemon(tun)
	if *socketPath != "" {
		server, err := serveSocket(*socketPath, d)
		if err != nil {
			log.Fatalf("control socket: %v", err)
		}
		defer server.Close()
		log.Printf("control socket: %s", *socketPath)
	}
	if *configPath != "" {
		if err := d.Start(*configPath); err != nil {
			log.Fatalf("%v", err)
		}
		log.Printf("running, Xray-core %s", core.Version())
	}

	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	hup := make(chan os.Signal, 1)
	signal.Notify(hup, syscall.SIGHUP)
	defer signal.Stop(hup)
	go func() {
		for range hup {
			if err := d.Reload(); err != nil {
				log.Printf("reload: %v", err)
			}
		}
	}()

	<-ctx.Done()
	log.Printf("stopping")
	if err := d.Stop(); err != nil {
		log.Printf("core close: %v", err)
	}
}

// applyLinuxTunDefaults rewrites the first tun inbound that misses the fields
// Android fills from VpnService.Builder. Configs without a tun inbound are
// returned untouched, which keeps proxy-only mode usable without root.
func applyLinuxTunDefaults(raw []byte, tun tunOptions) ([]byte, bool, error) {
	var doc map[string]any
	if err := json.Unmarshal(raw, &doc); err != nil {
		return nil, false, err
	}

	inbounds, _ := doc["inbounds"].([]any)
	hasTun := false
	changed := false
	for _, item := range inbounds {
		inbound, ok := item.(map[string]any)
		if !ok || inbound["protocol"] != "tun" {
			continue
		}
		hasTun = true

		settings, ok := inbound["settings"].(map[string]any)
		if !ok {
			settings = map[string]any{}
			inbound["settings"] = settings
		}
		if empty(settings["gateway"]) {
			settings["gateway"] = splitList(tun.gateway)
			changed = true
		}
		if empty(settings["autoSystemRoutingTable"]) {
			settings["autoSystemRoutingTable"] = splitList(tun.routes)
			changed = true
		}
		if tun.dns && settings["autoSystemDnsToGateway"] != true {
			settings["autoSystemDnsToGateway"] = true
			changed = true
		}
	}

	if !changed {
		return raw, hasTun, nil
	}
	out, err := json.MarshalIndent(doc, "", "  ")
	if err != nil {
		return nil, hasTun, err
	}
	return out, hasTun, nil
}

func empty(value any) bool {
	switch v := value.(type) {
	case nil:
		return true
	case []any:
		return len(v) == 0
	case string:
		return strings.TrimSpace(v) == ""
	}
	return false
}

func splitList(value string) []any {
	parts := strings.Split(value, ",")
	out := make([]any, 0, len(parts))
	for _, part := range parts {
		if part = strings.TrimSpace(part); part != "" {
			out = append(out, part)
		}
	}
	return out
}
