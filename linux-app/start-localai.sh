#!/usr/bin/env bash
set -e
ROOT="$HOME/.local/share/local-ai"
mkdir -p "$ROOT"
cd "$ROOT"
if [ ! -d app ]; then
  git clone https://github.com/dhx333666/uncensored-ai-web-ui.git app
fi
cd app
# start engine if not running
if ! curl -s http://127.0.0.1:8080/v1/models >/dev/null 2>&1; then
  bash android-app/linux-engine.sh >/tmp/localai-engine.log 2>&1 || true
fi
# open UI
URL="http://127.0.0.1:3333"
# start web ui if present
if [ -f Shared/web_server.py ]; then
  if ! curl -s "$URL/api/health" >/dev/null 2>&1; then
    nohup python3 Shared/web_server.py --no-browser --llama-cpp >/tmp/localai-web.log 2>&1 &
    sleep 2
  fi
fi
if command -v google-chrome >/dev/null 2>&1; then google-chrome --app="$URL" >/dev/null 2>&1 & exit 0; fi
if command -v chromium-browser >/dev/null 2>&1; then chromium-browser --app="$URL" >/dev/null 2>&1 & exit 0; fi
if command -v chromium >/dev/null 2>&1; then chromium --app="$URL" >/dev/null 2>&1 & exit 0; fi
xdg-open "$URL" >/dev/null 2>&1 || echo "Buka $URL"
