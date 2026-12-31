#!/usr/bin/env bash
set -e
echo "=== Local AI (Linux) ==="
if command -v apt >/dev/null 2>&1; then
  sudo apt update -y >/dev/null 2>&1 || true
  sudo apt install -y python3 wget curl git build-essential cmake >/dev/null 2>&1 || true
fi
cd ~
if [ ! -d uncensored-ai-web-ui ]; then
  git clone https://github.com/dhx333666/uncensored-ai-web-ui.git
fi
cd ~/uncensored-ai-web-ui
mkdir -p Shared/models
MODEL="gemma-2-2b-it-abliterated-Q4_K_M.gguf"
URL="https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf"
if ! ls Shared/models/*.gguf >/dev/null 2>&1; then
  wget -c --show-progress -O "Shared/models/$MODEL" "$URL" || curl -L -C - --progress-bar -o "Shared/models/$MODEL" "$URL"
fi
bash Linux/start-web.sh
echo "READY. http://127.0.0.1:3333"
