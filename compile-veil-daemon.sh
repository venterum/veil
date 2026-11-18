#!/bin/bash
set -o errexit
set -o pipefail
set -o nounset

# Build veil-daemon (the Linux build of the Veil core) and veilctl (its client).
#
# Usage:
#   ./compile-veil-daemon.sh              # host architecture
#   GOARCH=arm64 ./compile-veil-daemon.sh # cross-compile
#
# Requires Go 1.27+; the Xray-core version is pinned in veil-daemon/go.mod to
# the one the Android app uses (AndroidLibXrayLite/go.mod), so both builds
# speak the same config, including the tun inbound.

__dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
version="$(git -C "$__dir" describe --tags --always --dirty 2>/dev/null || echo dev)"
goarch="${GOARCH:-$(go env GOARCH)}"

cd "$__dir/veil-daemon"
CGO_ENABLED=0 GOOS=linux GOARCH="$goarch" go build \
    -trimpath \
    -ldflags "-s -w -X main.buildVersion=$version" \
    -o bin/veil-daemon \
    .
CGO_ENABLED=0 GOOS=linux GOARCH="$goarch" go build \
    -trimpath \
    -ldflags "-s -w" \
    -o bin/veilctl \
    ./cmd/veilctl

echo "veil-daemon/bin/veil-daemon ($(bin/veil-daemon -version))"
echo "veil-daemon/bin/veilctl"
