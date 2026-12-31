#!/data/data/com.termux/files/usr/bin/bash
set -e
echo "=== Local AI (Termux) ==="
pkg update -y >/dev/null 2>&1 || true
pkg install -y python wget curl git clang cmake >/dev/null 2>&1 || pkg install -y python wget curl git
cd ~
if [ ! -d uncensored-ai ]; then
  git clone https://github.com/dhx333666/uncensored-ai-web-ui.git uncensored-ai
fi
cd ~/uncensored-ai
mkdir -p Shared/models
# use model installed by APK if present
APK_MODEL_DIR="/sdcard/Android/data/com.localai.app/files/models"
if [ -d "$APK_MODEL_DIR" ]; then
  for f in "$APK_MODEL_DIR"/*.gguf; do
    [ -f "$f" ] || continue
    base=$(basename "$f")
    if [ ! -f "Shared/models/$base" ]; then
      echo "Menyalin model dari APK: $base"
      cp "$f" "Shared/models/$base" || ln -s "$f" "Shared/models/$base" || true
    fi
  done
fi
cd Shared/models
MODEL="gemma-2-2b-it-abliterated-Q4_K_M.gguf"
URL="https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf"
if ! ls *.gguf >/dev/null 2>&1; then
  echo "Downloading model..."
  wget -c --show-progress -O "$MODEL" "$URL" || curl -L -C - --progress-bar -o "$MODEL" "$URL"
fi
cd ~/uncensored-ai
bash Android/start-web.sh
echo "READY. Buka app Local AI (http://127.0.0.1:3333)"
