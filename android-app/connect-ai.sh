#!/usr/bin/env bash
# Local AI - connect script (Termux/Linux/Debian)
set -e
HOST="${1:-127.0.0.1}"
PORT="${2:-3333}"
echo "=== Local AI Connect ==="
echo "Target: http://$HOST:$PORT"
# check engine
if command -v curl >/dev/null 2>&1; then
  if curl -fsS "http://$HOST:$PORT/api/health" >/dev/null 2>&1; then
    echo "OK: server terhubung."
    exit 0
  fi
fi
echo "Server belum jalan. Menjalankan Local AI..."
if [ -d "$HOME/uncensored-ai" ]; then
  cd "$HOME/uncensored-ai" && bash Android/start-web.sh
elif [ -d "$HOME/uncensored-ai-web-ui" ]; then
  cd "$HOME/uncensored-ai-web-ui" && bash Linux/start-web.sh
else
  echo "Project belum ada. Jalankan setup dulu."
  exit 1
fi
