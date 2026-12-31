#!/data/data/com.termux/files/usr/bin/bash
# ===================================================
#  UNLOCKED Portable AI - Android Launcher (Web UI)
#  Starts llama-server + ChatGPT-style web interface
# ===================================================

echo "==================================================="
echo "   UNLOCKED Portable AI - Android Web Launcher"
echo "==================================================="
echo ""

if [ -z "$TERMUX_VERSION" ] && [ ! -d "/data/data/com.termux" ]; then
  echo "ERROR: This script must run inside Termux!"
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
USB_ROOT="$(dirname "$SCRIPT_DIR")"
SHARED_DIR="$USB_ROOT/Shared"
SHARED_BIN="$SHARED_DIR/bin"
MODELS_DIR="$SHARED_DIR/models"
LOG_FILE="$SHARED_DIR/llama-server.log"
PID_FILE="$SHARED_DIR/.llama-server.pid"
WEB_PID_FILE="$SHARED_DIR/.web-server.pid"

PORT_LLM=8080
PORT_WEB=${CHAT_PORT:-3333}
# Context & threads tuned for Android CPU/RAM (UI has no artificial message limit).
# Single slot (-np 1) avoids context splitting and keeps streaming smooth on phones.
CTX_SIZE=${CTX_SIZE:-2048}
THREADS=${THREADS:-4}
NP=${NP:-1}
NGL=${NGL:-0}

if [ ! -f "$SHARED_BIN/llama-server-android" ]; then
  echo "ERROR: Android engine not found. Run: bash Android/install.sh"
  exit 1
fi

MODEL_FILE=$(ls "$MODELS_DIR"/*.gguf 2>/dev/null | head -n 1)
if [ -z "$MODEL_FILE" ]; then
  echo "ERROR: No .gguf models found in Shared/models/"
  exit 1
fi

echo "Model:   $(basename "$MODEL_FILE")"
echo "Ctx:     $CTX_SIZE (server) | UI: unlimited mode"
echo "Threads: $THREADS"
echo ""

# Wakelock
termux-wake-lock 2>/dev/null || true

# Start llama-server if not running
if curl -s "http://127.0.0.1:${PORT_LLM}/v1/models" > /dev/null 2>&1; then
  echo "[OK] Llama engine already running on :$PORT_LLM"
else
  echo "Starting llama-server..."
  "$SHARED_BIN/llama-server-android" \
    -m "$MODEL_FILE" \
    -c "$CTX_SIZE" \
    --host 127.0.0.1 \
    --port "$PORT_LLM" \
    -t "$THREADS" \
    -ngl "$NGL" \
    -cb \
    -np "$NP" \
    > "$LOG_FILE" 2>&1 &
  LLAMA_PID=$!
  echo $LLAMA_PID > "$PID_FILE"
  echo "Loading model into memory..."
  WAIT_COUNT=0
  until grep -q "model loaded" "$LOG_FILE" 2>/dev/null && curl -s "http://127.0.0.1:${PORT_LLM}/v1/models" > /dev/null 2>&1; do
    sleep 1
    WAIT_COUNT=$((WAIT_COUNT + 1))
    if [ "$WAIT_COUNT" -ge 120 ]; then
      echo "ERROR: Engine failed to start. Check: $LOG_FILE"
      tail -n 40 "$LOG_FILE" 2>/dev/null || true
      exit 1
    fi
    printf "."
  done
  echo ""
  echo "[OK] Engine online"
fi

# Detect LAN IP
LOCAL_IP="127.0.0.1"
if command -v ip >/dev/null 2>&1; then
  LOCAL_IP=$(ip route get 1 2>/dev/null | awk '{for(i=1;i<=NF;i++)if($i=="src"){print $(i+1);exit}}')
fi
[ -z "$LOCAL_IP" ] && LOCAL_IP="127.0.0.1"

# Stop previous web server
if [ -f "$WEB_PID_FILE" ]; then
  OLD_PID=$(cat "$WEB_PID_FILE" 2>/dev/null)
  if [ -n "$OLD_PID" ] && kill -0 "$OLD_PID" 2>/dev/null; then
    kill "$OLD_PID" 2>/dev/null || true
  fi
fi

echo "Starting ChatGPT-style web server..."
if command -v python3 >/dev/null 2>&1; then
  nohup python3 "$SHARED_DIR/web_server.py" --no-browser --llama-cpp > "$SHARED_DIR/web-server.log" 2>&1 &
  WEB_PID=$!
elif command -v python >/dev/null 2>&1; then
  nohup python "$SHARED_DIR/web_server.py" --no-browser --llama-cpp > "$SHARED_DIR/web-server.log" 2>&1 &
  WEB_PID=$!
else
  echo "ERROR: Python not found"
  exit 1
fi
echo $WEB_PID > "$WEB_PID_FILE"
sleep 1

TARGET_URL="http://localhost:${PORT_WEB}"
echo ""
echo "==================================================="
echo "  LOCAL AI IS READY"
echo "==================================================="
echo "  Local:   http://localhost:${PORT_WEB}"
echo "  Network: http://${LOCAL_IP}:${PORT_WEB}"
echo "  Engine:  http://127.0.0.1:${PORT_LLM}"
echo "  Model:   $(basename "$MODEL_FILE")"
echo "  Web log: $SHARED_DIR/web-server.log"
echo "==================================================="
echo ""

# open browser (best effort, skip on boot/autostart)
if [ "${NO_OPEN_BROWSER:-0}" != "1" ]; then
  am start -a android.intent.action.VIEW -d "$TARGET_URL" >/dev/null 2>&1 || \
    termux-open-url "$TARGET_URL" >/dev/null 2>&1 || true
fi

echo "Web server running in background (PID $WEB_PID)."
echo "Stop web: bash Android/stop-web.sh"
echo "Stop all: bash Android/stop-web.sh --all"
