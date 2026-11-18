package main

import (
	"fmt"
	"net"
	"os"
	"path/filepath"
	"testing"

	"github.com/venterum/veil/veil-daemon/internal/ctl"
)

func freePort(t *testing.T) int {
	t.Helper()
	listener, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	defer listener.Close()
	return listener.Addr().(*net.TCPAddr).Port
}

// writeConfig writes a proxy-only config: no tun, so tests run without root.
func writeConfig(t *testing.T, port int) string {
	t.Helper()
	path := filepath.Join(t.TempDir(), "config.json")
	body := fmt.Sprintf(`{
  "log": {"loglevel": "warning"},
  "inbounds": [{"tag":"socks","listen":"127.0.0.1","port":%d,"protocol":"socks","settings":{"auth":"noauth","udp":true}}],
  "outbounds": [{"tag":"proxy","protocol":"freedom"}]
}`, port)
	if err := os.WriteFile(path, []byte(body), 0o600); err != nil {
		t.Fatal(err)
	}
	return path
}

func TestStartStatusStop(t *testing.T) {
	d := newDaemon(tunOptions{})
	if s := d.snapshot(); s.Running {
		t.Fatal("daemon must start idle")
	}

	path := writeConfig(t, freePort(t))
	if err := d.Start(path); err != nil {
		t.Fatalf("start: %v", err)
	}
	s := d.snapshot()
	if !s.Running || s.Config != path || s.TUN {
		t.Fatalf("unexpected status: %+v", s)
	}
	if err := d.Stop(); err != nil {
		t.Fatalf("stop: %v", err)
	}
	if s := d.snapshot(); s.Running {
		t.Fatal("still running after stop")
	}
}

func TestBadConfigKeepsDaemonIdle(t *testing.T) {
	d := newDaemon(tunOptions{})
	resp := d.handle(ctl.Request{Cmd: "start", Config: filepath.Join(t.TempDir(), "missing.json")})
	if resp.OK || resp.Error == "" {
		t.Fatalf("expected an error, got %+v", resp)
	}
	if s := d.snapshot(); s.Running {
		t.Fatal("daemon must stay idle after a failed start")
	}

	resp = d.handle(ctl.Request{Cmd: "start", Config: writeConfig(t, freePort(t))})
	if !resp.OK {
		t.Fatalf("start after bad config: %s", resp.Error)
	}
	defer d.Stop()
}

func TestReload(t *testing.T) {
	d := newDaemon(tunOptions{})
	if err := d.Start(writeConfig(t, freePort(t))); err != nil {
		t.Fatal(err)
	}
	defer d.Stop()

	if err := d.Reload(); err != nil {
		t.Fatalf("reload: %v", err)
	}
	if !d.snapshot().Running {
		t.Fatal("reload left the daemon stopped")
	}
}

func TestSocketRoundTrip(t *testing.T) {
	d := newDaemon(tunOptions{})
	socket := filepath.Join(t.TempDir(), ctl.SocketName)
	server, err := serveSocket(socket, d)
	if err != nil {
		t.Fatal(err)
	}
	defer server.Close()

	resp, err := ctl.Do(socket, ctl.Request{Cmd: "status"})
	if err != nil {
		t.Fatal(err)
	}
	if !resp.OK || resp.Status == nil || resp.Status.Running {
		t.Fatalf("status: %+v", resp)
	}

	resp, err = ctl.Do(socket, ctl.Request{Cmd: "start", Config: writeConfig(t, freePort(t))})
	if err != nil {
		t.Fatal(err)
	}
	if !resp.OK || resp.Status == nil || !resp.Status.Running {
		t.Fatalf("start: %+v", resp)
	}

	resp, err = ctl.Do(socket, ctl.Request{Cmd: "stop"})
	if err != nil {
		t.Fatal(err)
	}
	if !resp.OK || resp.Status == nil || resp.Status.Running {
		t.Fatalf("stop: %+v", resp)
	}
}

func TestSecondServerOnSameSocketFails(t *testing.T) {
	socket := filepath.Join(t.TempDir(), ctl.SocketName)
	server, err := serveSocket(socket, newDaemon(tunOptions{}))
	if err != nil {
		t.Fatal(err)
	}
	defer server.Close()

	if _, err := serveSocket(socket, newDaemon(tunOptions{})); err == nil {
		t.Fatal("second daemon must not take over a live socket")
	}
}
