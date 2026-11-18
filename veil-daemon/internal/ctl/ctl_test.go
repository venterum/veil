package ctl

import (
	"os"
	"path/filepath"
	"testing"
)

func TestDefaultSocketPathUsesXdgWhenNoSystemSocket(t *testing.T) {
	if os.Geteuid() == 0 {
		t.Skip("root always uses the system socket")
	}
	if _, err := os.Stat(SystemSocket); err == nil {
		t.Skip("a system veil-daemon is running")
	}

	dir := t.TempDir()
	t.Setenv("XDG_RUNTIME_DIR", dir)
	if got, want := DefaultSocketPath(), filepath.Join(dir, SocketName); got != want {
		t.Fatalf("got %s, want %s", got, want)
	}
}
