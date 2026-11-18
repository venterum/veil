// Package ctl defines the veil-daemon control protocol: newline-delimited
// JSON over a unix socket. Shared by the daemon and veilctl.
package ctl

import (
	"bufio"
	"encoding/json"
	"fmt"
	"net"
	"os"
	"path/filepath"
	"time"
)

const SocketName = "veil-daemon.sock"

// SystemSocket is where the systemd unit places the socket.
const SystemSocket = "/run/veil/veil.sock"

type Request struct {
	Cmd    string `json:"cmd"`
	Config string `json:"config,omitempty"`
}

type Status struct {
	Running bool   `json:"running"`
	Uptime  int64  `json:"uptime,omitempty"`
	Config  string `json:"config,omitempty"`
	TUN     bool   `json:"tun,omitempty"`
	Xray    string `json:"xray"`
}

type Response struct {
	OK      bool    `json:"ok"`
	Error   string  `json:"error,omitempty"`
	Version string  `json:"version,omitempty"`
	Status  *Status `json:"status,omitempty"`
}

// DefaultSocketPath prefers a live user socket, then the system service socket,
// then the default user location. VEIL_SOCKET overrides it in veilctl, -socket
// in the daemon.
func DefaultSocketPath() string {
	if os.Geteuid() == 0 {
		return SystemSocket
	}
	userSocket := ""
	if dir := os.Getenv("XDG_RUNTIME_DIR"); dir != "" {
		userSocket = filepath.Join(dir, SocketName)
		if _, err := os.Stat(userSocket); err == nil {
			return userSocket
		}
	}
	if _, err := os.Stat(SystemSocket); err == nil {
		return SystemSocket
	}
	if userSocket != "" {
		return userSocket
	}
	return filepath.Join(os.TempDir(), fmt.Sprintf("veil-daemon-%d.sock", os.Getuid()))
}

// Do sends one request and reads one response.
func Do(socket string, req Request) (Response, error) {
	var resp Response
	conn, err := net.DialTimeout("unix", socket, 2*time.Second)
	if err != nil {
		return resp, err
	}
	defer conn.Close()
	_ = conn.SetDeadline(time.Now().Add(30 * time.Second))

	data, err := json.Marshal(req)
	if err != nil {
		return resp, err
	}
	if _, err := conn.Write(append(data, '\n')); err != nil {
		return resp, err
	}
	line, err := bufio.NewReader(conn).ReadBytes('\n')
	if err != nil && len(line) == 0 {
		return resp, err
	}
	if err := json.Unmarshal(line, &resp); err != nil {
		return resp, err
	}
	return resp, nil
}
