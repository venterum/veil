# veil-desktop

Compose Desktop frontend for Linux. Talks to `veil-daemon` over its unix socket
and drives start/stop/reload; config is the full JSON exported from the
Android app (long-press a profile → **Export full config to clipboard**).

## Run

```bash
# from the repo root
cd veil && ./gradlew -p ../veil-desktop run
```

The UI resolves the socket in this order: `VEIL_SOCKET`, a live
`/run/veil/veil.sock`, `$XDG_RUNTIME_DIR/veil-daemon.sock`, `/tmp`. The socket
field in the UI can be edited at runtime.

## Package

```bash
cd veil && ./gradlew -p ../veil-desktop createDistributable
# or packageDeb / packageAppImage with jpackage available
```

Icons, tray integration and profile management are not implemented yet; this
is the skeleton that validates the daemon protocol and the Compose stack.
