#!/data/data/com.termux/files/usr/bin/bash
set -e
echo "=== Local AI Engine (Termux) ==="
pkg update -y >/dev/null 2>&1 || true
pkg install -y wget curl llama-cpp >/dev/null 2>&1 || pkg install -y wget curl
mkdir -p ~/local-ai/models
cd ~/local-ai/models
MODEL="gemma-2-2b-it-abliterated-Q4_K_M.gguf"
URL="https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf"
if [ ! -f "$MODEL" ]; then
  echo "Downloading model..."
  wget -c --show-progress -O "$MODEL" "$URL" || curl -L -C - --progress-bar -o "$MODEL" "$URL"
fi
# find server binary
BIN=""
for c in llama-server ~/uncensored-ai/Shared/bin/llama-server-android /data/data/com.termux/files/usr/bin/llama-server; do
  if command -v "$c" >/dev/null 2>&1 || [ -x "$c" ]; then BIN="$c"; break; fi
done
if [ -z "$BIN" ]; then
  echo "llama-server not found. Installing llama-cpp..."
  pkg install -y llama-cpp
  BIN="$(command -v llama-server || true)"
fi
if [ -z "$BIN" ]; then echo "ERROR: llama-server unavailable"; exit 1; fi
echo "Starting engine on http://127.0.0.1:8080 ..."
pkill -f "llama-server.*8080" >/dev/null 2>&1 || true
nohup "$BIN" -m "$MODEL" -c 2048 --host 127.0.0.1 --port 8080 -t 4 -cb -np 1 > ~/local-ai/engine.log 2>&1 &
echo $! > ~/local-ai/engine.pid
sleep 2
echo "READY. Buka app Local AI (tab Chat)."
