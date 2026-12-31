#!/data/data/com.termux/files/usr/bin/bash
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
USB_ROOT="$(dirname "$SCRIPT_DIR")"
SHARED_DIR="$USB_ROOT/Shared"
WEB_PID_FILE="$SHARED_DIR/.web-server.pid"
PID_FILE="$SHARED_DIR/.llama-server.pid"

if [ -f "$WEB_PID_FILE" ]; then
  PID=$(cat "$WEB_PID_FILE" 2>/dev/null)
  [ -n "$PID" ] && kill "$PID" 2>/dev/null && echo "Stopped web server ($PID)" || echo "Web server not running"
  rm -f "$WEB_PID_FILE"
else
  # fallback by port
  pkill -f "web_server.py --no-browser --llama-cpp" 2>/dev/null && echo "Stopped web server" || echo "Web server not running"
fi

if [ "${1:-}" = "--all" ]; then
  if [ -f "$PID_FILE" ]; then
    PID=$(cat "$PID_FILE" 2>/dev/null)
    [ -n "$PID" ] && kill "$PID" 2>/dev/null && echo "Stopped llama-server ($PID)" || true
    rm -f "$PID_FILE"
  fi
  pkill -f "llama-server-android" 2>/dev/null || true
  termux-wake-unlock 2>/dev/null || true
  echo "Stopped engine."
fi
