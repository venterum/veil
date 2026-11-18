package main

import (
	"bufio"
	"encoding/json"
	"fmt"
	"net"
	"os"
	"path/filepath"
	"time"

	"github.com/venterum/veil/veil-daemon/internal/ctl"
)

func (d *daemon) handle(req ctl.Request) ctl.Response {
	switch req.Cmd {
	case "status":
		return withStatus(d)
	case "start":
		if req.Config == "" {
			return ctl.Response{Error: "config is required"}
		}
		if err := d.Start(req.Config); err != nil {
			return ctl.Response{Error: err.Error()}
		}
		return withStatus(d)
	case "stop":
		if err := d.Stop(); err != nil {
			return ctl.Response{Error: err.Error()}
		}
		return withStatus(d)
	case "reload":
		if err := d.Reload(); err != nil {
			return ctl.Response{Error: err.Error()}
		}
		return withStatus(d)
	case "version":
		s := d.snapshot()
		return ctl.Response{OK: true, Version: buildVersion, Status: &s}
	default:
		return ctl.Response{Error: fmt.Sprintf("unknown command %q", req.Cmd)}
	}
}

func withStatus(d *daemon) ctl.Response {
	s := d.snapshot()
	return ctl.Response{OK: true, Status: &s}
}

type socketServer struct {
	listener net.Listener
	path     string
}

func serveSocket(path string, d *daemon) (*socketServer, error) {
	if parent := filepath.Dir(path); parent != "" {
		if err := os.MkdirAll(parent, 0o755); err != nil {
			return nil, err
		}
	}
	// A live socket means another daemon; a stale file can be replaced.
	if conn, err := net.DialTimeout("unix", path, 200*time.Millisecond); err == nil {
		_ = conn.Close()
		return nil, fmt.Errorf("another daemon is listening on %s", path)
	}
	_ = os.Remove(path)

	ln, err := net.Listen("unix", path)
	if err != nil {
		return nil, err
	}
	if err := os.Chmod(path, 0o660); err != nil {
		_ = ln.Close()
		return nil, err
	}

	go func() {
		for {
			conn, err := ln.Accept()
			if err != nil {
				return
			}
			go handleConn(conn, d)
		}
	}()
	return &socketServer{listener: ln, path: path}, nil
}

func (s *socketServer) Close() error {
	err := s.listener.Close()
	_ = os.Remove(s.path)
	return err
}

func handleConn(conn net.Conn, d *daemon) {
	defer conn.Close()
	_ = conn.SetDeadline(time.Now().Add(30 * time.Second))

	line, err := bufio.NewReader(conn).ReadBytes('\n')
	if err != nil && len(line) == 0 {
		return
	}
	var req ctl.Request
	if err := json.Unmarshal(line, &req); err != nil {
		writeResponse(conn, ctl.Response{Error: "invalid request: " + err.Error()})
		return
	}
	writeResponse(conn, d.handle(req))
}

func writeResponse(conn net.Conn, resp ctl.Response) {
	data, err := json.Marshal(resp)
	if err != nil {
		return
	}
	_, _ = conn.Write(append(data, '\n'))
}
