// Command veilctl talks to a running veil-daemon over its unix socket.
package main

import (
	"encoding/json"
	"flag"
	"fmt"
	"os"

	"github.com/venterum/veil/veil-daemon/internal/ctl"
)

func main() {
	socket := flag.String("socket", "", "unix socket path (default: live user socket, then /run/veil/veil.sock; VEIL_SOCKET wins)")
	jsonOut := flag.Bool("json", false, "print the raw JSON response")
	flag.Usage = func() {
		fmt.Fprintf(os.Stderr, "usage: veilctl [-socket path] [-json] status|start <config>|stop|reload|version\n")
	}
	flag.Parse()

	args := flag.Args()
	if len(args) == 0 {
		flag.Usage()
		os.Exit(2)
	}

	req := ctl.Request{Cmd: args[0]}
	switch req.Cmd {
	case "start":
		if len(args) < 2 {
			fmt.Fprintln(os.Stderr, "veilctl: start needs a config path")
			os.Exit(2)
		}
		req.Config = args[1]
	case "status", "stop", "reload", "version":
	default:
		fmt.Fprintf(os.Stderr, "veilctl: unknown command %q\n", req.Cmd)
		os.Exit(2)
	}

	path := *socket
	if path == "" {
		path = os.Getenv("VEIL_SOCKET")
	}
	if path == "" {
		path = ctl.DefaultSocketPath()
	}

	resp, err := ctl.Do(path, req)
	if err != nil {
		fmt.Fprintf(os.Stderr, "veilctl: %v\n", err)
		os.Exit(1)
	}
	if !resp.OK {
		fmt.Fprintf(os.Stderr, "veilctl: %s\n", resp.Error)
		os.Exit(1)
	}

	if *jsonOut {
		data, err := json.Marshal(resp)
		if err != nil {
			fmt.Fprintf(os.Stderr, "veilctl: %v\n", err)
			os.Exit(1)
		}
		fmt.Println(string(data))
		return
	}

	if resp.Version != "" {
		fmt.Printf("veil-daemon %s\n", resp.Version)
	}
	if resp.Status != nil {
		printStatus(resp.Status)
	}
}

func printStatus(s *ctl.Status) {
	if !s.Running {
		fmt.Printf("stopped (xray %s)\n", s.Xray)
		return
	}
	fmt.Printf("running %ds, config=%s, tun=%t, xray=%s\n", s.Uptime, s.Config, s.TUN, s.Xray)
}
