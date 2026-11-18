package main

import (
	"encoding/json"
	"testing"
)

func TestApplyLinuxTunDefaults(t *testing.T) {
	const tunConfig = `{"inbounds":[{"protocol":"tun","settings":{"name":"xray0"}}]}`
	const socksConfig = `{"inbounds":[{"protocol":"socks","port":1080}]}`

	out, hasTun, err := applyLinuxTunDefaults([]byte(tunConfig), tunOptions{gateway: "10.77.0.1/30", routes: "0.0.0.0/1,128.0.0.0/1"})
	if err != nil {
		t.Fatalf("tun: %v", err)
	}
	if !hasTun {
		t.Fatal("tun: inbound not detected")
	}
	var doc struct {
		Inbounds []struct {
			Settings struct {
				Gateway    []string `json:"gateway"`
				Routes     []string `json:"autoSystemRoutingTable"`
				AutoDNS    bool     `json:"autoSystemDnsToGateway"`
				KeepByName string   `json:"name"`
			} `json:"settings"`
		} `json:"inbounds"`
	}
	if err := json.Unmarshal(out, &doc); err != nil {
		t.Fatalf("tun: %v", err)
	}
	settings := doc.Inbounds[0].Settings
	if len(settings.Gateway) != 1 || settings.Gateway[0] != "10.77.0.1/30" {
		t.Fatalf("gateway = %v", settings.Gateway)
	}
	if len(settings.Routes) != 2 {
		t.Fatalf("routes = %v", settings.Routes)
	}
	if settings.KeepByName != "xray0" {
		t.Fatalf("name = %q", settings.KeepByName)
	}
	if settings.AutoDNS {
		t.Fatal("system DNS taken over without -tun-dns")
	}

	out, hasTun, err = applyLinuxTunDefaults([]byte(socksConfig), tunOptions{gateway: "10.77.0.1/30"})
	if err != nil {
		t.Fatalf("socks: %v", err)
	}
	if hasTun || string(out) != socksConfig {
		t.Fatal("socks: config without a tun inbound was modified")
	}
}
