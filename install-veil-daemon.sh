#!/bin/bash
set -o errexit
set -o pipefail
set -o nounset

# Install veil-daemon, veilctl and the systemd unit.
# Run ./compile-veil-daemon.sh first, then this script as root:
#   sudo ./install-veil-daemon.sh

__dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

if [[ "$(id -u)" -ne 0 ]]; then
    echo "install-veil-daemon.sh must run as root" >&2
    exit 1
fi
if [[ ! -x "$__dir/veil-daemon/bin/veil-daemon" || ! -x "$__dir/veil-daemon/bin/veilctl" ]]; then
    echo "binaries are missing: run ./compile-veil-daemon.sh first" >&2
    exit 1
fi

install -Dm755 "$__dir/veil-daemon/bin/veil-daemon" /usr/local/bin/veil-daemon
install -Dm755 "$__dir/veil-daemon/bin/veilctl" /usr/local/bin/veilctl

# The socket is root:veil 0660, so this group decides who may control the daemon.
getent group veil >/dev/null || groupadd --system veil

install -Dm644 "$__dir/veil-daemon/systemd/veil-daemon.service" /etc/systemd/system/veil-daemon.service
systemctl daemon-reload
systemctl enable veil-daemon.service
systemctl restart veil-daemon.service

echo "veil-daemon installed; control socket: /run/veil/veil.sock"
echo "allow your user to control it: sudo usermod -aG veil \${SUDO_USER:-\$USER} && re-login"
