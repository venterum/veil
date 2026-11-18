package main

import (
	"errors"
	"fmt"
	"os"
	"strings"
	"sync"
	"time"

	"github.com/venterum/veil/veil-daemon/internal/ctl"
	core "github.com/xtls/xray-core/core"
	coreserial "github.com/xtls/xray-core/infra/conf/serial"
	_ "github.com/xtls/xray-core/main/distro/all"
)

type tunOptions struct {
	gateway string
	routes  string
	dns     bool
}

// daemon owns the single Xray instance and the state reported over the socket.
type daemon struct {
	tun tunOptions

	mu      sync.Mutex
	inst    *core.Instance
	config  string
	started time.Time
	hasTun  bool
}

func newDaemon(tun tunOptions) *daemon {
	return &daemon{tun: tun}
}

func (d *daemon) Start(path string) error {
	d.mu.Lock()
	defer d.mu.Unlock()
	return d.startLocked(path)
}

func (d *daemon) startLocked(path string) error {
	if d.inst != nil {
		return errors.New("already running")
	}
	raw, err := os.ReadFile(path)
	if err != nil {
		return err
	}
	effective, hasTun, err := applyLinuxTunDefaults(raw, d.tun)
	if err != nil {
		return fmt.Errorf("%s: %w", path, err)
	}
	config, err := coreserial.LoadJSONConfig(strings.NewReader(string(effective)))
	if err != nil {
		return fmt.Errorf("%s: %w", path, err)
	}
	inst, err := core.New(config)
	if err != nil {
		return fmt.Errorf("core init: %w", err)
	}
	if err := inst.Start(); err != nil {
		_ = inst.Close()
		return fmt.Errorf("core start: %w", err)
	}
	d.inst = inst
	d.config = path
	d.started = time.Now()
	d.hasTun = hasTun
	return nil
}

func (d *daemon) Stop() error {
	d.mu.Lock()
	defer d.mu.Unlock()
	return d.stopLocked()
}

func (d *daemon) stopLocked() error {
	if d.inst == nil {
		return nil
	}
	err := d.inst.Close()
	d.inst = nil
	d.config = ""
	d.started = time.Time{}
	d.hasTun = false
	return err
}

// Reload restarts the core from the same config file.
func (d *daemon) Reload() error {
	d.mu.Lock()
	defer d.mu.Unlock()
	if d.config == "" {
		return errors.New("not running")
	}
	path := d.config
	if err := d.stopLocked(); err != nil {
		return err
	}
	return d.startLocked(path)
}

func (d *daemon) snapshot() ctl.Status {
	d.mu.Lock()
	defer d.mu.Unlock()
	s := ctl.Status{Running: d.inst != nil, Xray: core.Version()}
	if d.inst != nil {
		s.Uptime = int64(time.Since(d.started).Seconds())
		s.Config = d.config
		s.TUN = d.hasTun
	}
	return s
}
