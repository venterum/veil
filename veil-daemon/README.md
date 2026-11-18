# veil-daemon

Linux build of the Veil core: runs the same Xray-core and the same JSON config
as the Android app, plus a control socket for `veilctl` and the future desktop
UI.

## Build

```bash
./compile-veil-daemon.sh              # host architecture
GOARCH=arm64 ./compile-veil-daemon.sh # cross-compile
```

Outputs `veil-daemon/bin/veil-daemon` and `veil-daemon/bin/veilctl`.
Requires Go 1.27+; Xray-core is pinned in `go.mod` to the app's version.

## Run without systemd

```bash
# proxy-only, no root needed
veil-daemon/bin/veil-daemon
veil-daemon/bin/veilctl start config.json
veil-daemon/bin/veilctl status

# TUN: root or CAP_NET_ADMIN, extra flags for the interface
sudo veil-daemon/bin/veil-daemon -tun-gateway 10.77.0.1/30 -tun-routes '0.0.0.0/1,128.0.0.0/1'
```

`-c config.json` still starts the core immediately, `-test` validates and
prints the effective config, `SIGHUP` reloads.

## Install as a service

```bash
sudo ./install-veil-daemon.sh
sudo usermod -aG veil "$USER"   # then re-login
veilctl status
```

The unit runs `/usr/local/bin/veil-daemon` and exposes `/run/veil/veil.sock`
(root:veil, 0660). Members of the `veil` group can control it. Logs:
`journalctl -u veil-daemon -f`.

The service starts idle; run `veilctl start <config>` (or send `start` from the
UI) to bring the core up. `systemctl reload veil-daemon` sends SIGHUP and
restarts the core from the same config file.

## Config

Export it from the Android app: long-press a profile → **Export full config to
clipboard**, save to a file. TUN fields the app leaves to VpnService
(`gateway`, `autoSystemRoutingTable`) are filled by the daemon; override them
with `-tun-gateway` / `-tun-routes`, and add `-tun-dns` on systems running
systemd-resolved.
