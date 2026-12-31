#!/data/data/com.termux/files/usr/bin/bash
# Start web UI + engine in background (for boot/autostart)
DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(dirname "$DIR")"
bash "$ROOT/Android/start-web.sh" >/dev/null 2>&1 &
