#!/usr/bin/env bash
set -e
echo "=== Local AI Engine (Linux) ==="
if command -v apt >/dev/null 2>&1; then
  sudo apt update -y >/dev/null 2>&1 || true
  sudo apt install -y python3 wget curl git build-essential cmake >/dev/null 2>&1 || true
fi
mkdir -p ~/local-ai/models
cd ~/local-ai/models
MODEL="gemma-2-2b-it-abliterated-Q4_K_M.gguf"
URL="https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf"
if [ ! -f "$MODEL" ]; then
  wget -c --show-progress -O "$MODEL" "$URL" || curl -L -C - --progress-bar -o "$MODEL" "$URL"
fi
BIN=""
for c in llama-server ~/local-ai/bin/llama-server /usr/local/bin/llama-server; do
  if command -v "$c" >/dev/null 2>&1 || [ -x "$c" ]; then BIN="$c"; break; fi
done
if [ -z "$BIN" ]; then
  echo "Building llama.cpp (once)..."
  mkdir -p ~/local-ai/src && cd ~/local-ai/src
  [ -d llama.cpp ] || git clone https://github.com/ggml-org/llama.cpp
  cmake -S llama.cpp -B llama.cpp/build -DLLAMA_BUILD_SERVER=ON
  cmake --build llama.cpp/build -j --target llama-server
  mkdir -p ~/local-ai/bin
  cp llama.cpp/build/bin/llama-server ~/local-ai/bin/llama-server
  BIN=~/local-ai/bin/llama-server
fi
echo "Starting engine on http://127.0.0.1:8080 ..."
pkill -f "llama-server.*8080" >/dev/null 2>&1 || true
nohup "$BIN" -m ~/local-ai/models/"$MODEL" -c 4096 --host 127.0.0.1 --port 8080 -t "$(nproc 2>/dev/null||echo 4)" -cb -np 1 > ~/local-ai/engine.log 2>&1 &
echo $! > ~/local-ai/engine.pid
echo "READY. Buka app Local AI / hubungkan ke http://IP_LINUX:8080"
