#!/data/data/com.termux/files/usr/bin/bash
set -e
echo "=== Local AI Termux Setup (arm64) ==="
pkg update -y || true
pkg install -y python wget curl git clang cmake || pkg install -y python wget curl git
cd ~
if [ ! -d uncensored-ai ]; then
  git clone https://github.com/dhx333666/uncensored-ai-web-ui.git uncensored-ai
fi
cd ~/uncensored-ai
mkdir -p Shared/models
cd Shared/models
if [ ! -f gemma-2-2b-it-abliterated-Q4_K_M.gguf ]; then
  wget -c --show-progress -O gemma-2-2b-it-abliterated-Q4_K_M.gguf "https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf" || curl -L -C - --progress-bar -o gemma-2-2b-it-abliterated-Q4_K_M.gguf "https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf"
fi
cd ~/uncensored-ai
bash Android/start-web.sh
echo "Buka app Local AI / http://localhost:3333"
