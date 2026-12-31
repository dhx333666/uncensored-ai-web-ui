#!/usr/bin/env bash
set -euo pipefail
echo "==================================================="
echo "   UNLOCKED Portable AI - Linux Web Launcher"
echo "==================================================="

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(dirname "$SCRIPT_DIR")"
SHARED_DIR="$ROOT/Shared"
MODELS_DIR="$SHARED_DIR/models"
BIN_DIR="$SHARED_DIR/bin"
PORT_LLM="${PORT_LLM:-8080}"
PORT_WEB="${CHAT_PORT:-3333}"
CTX_SIZE="${CTX_SIZE:-4096}"
THREADS="${THREADS:-$(nproc 2>/dev/null || echo 4)}"
NP="${NP:-1}"

mkdir -p "$MODELS_DIR"

MODEL_FILE="$(ls "$MODELS_DIR"/*.gguf 2>/dev/null | head -n 1 || true)"
if [ -z "$MODEL_FILE" ]; then
  echo "No GGUF model found in $MODELS_DIR"
  echo "Download one, for example:"
  echo "  wget -c -O $MODELS_DIR/gemma-2-2b-it-abliterated-Q4_K_M.gguf \"https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf\""
  exit 1
fi

# find llama-server binary
LLAMA=""
for c in "$BIN_DIR/llama-server" "$BIN_DIR/llama-server-linux" llama-server; do
  if command -v "$c" >/dev/null 2>&1 || [ -x "$c" ]; then LLAMA="$c"; break; fi
done
if [ -z "$LLAMA" ]; then
  echo "llama-server not found. Build llama.cpp or place binary in Shared/bin/llama-server"
  echo "Example: git clone https://github.com/ggml-org/llama.cpp && cmake -B build -DLLAMA_BUILD_SERVER=ON && cmake --build build -j --target llama-server"
  exit 1
fi

if curl -s "http://127.0.0.1:${PORT_LLM}/v1/models" >/dev/null 2>&1; then
  echo "[OK] Engine already running on :$PORT_LLM"
else
  echo "Starting llama-server: $(basename "$MODEL_FILE")"
  "$LLAMA" -m "$MODEL_FILE" -c "$CTX_SIZE" --host 127.0.0.1 --port "$PORT_LLM" -t "$THREADS" -cb -np "$NP" > "$SHARED_DIR/llama-server.log" 2>&1 &
  echo $! > "$SHARED_DIR/.llama-server.pid"
  for i in $(seq 1 120); do
    if curl -s "http://127.0.0.1:${PORT_LLM}/v1/models" >/dev/null 2>&1; then break; fi
    sleep 1
  done
fi

python3 "$SHARED_DIR/web_server.py" --no-browser --llama-cpp > "$SHARED_DIR/web-server.log" 2>&1 &
echo $! > "$SHARED_DIR/.web-server.pid"
sleep 1
echo "Ready: http://localhost:${PORT_WEB}"
echo "Model: $(basename "$MODEL_FILE")"
