#!/data/data/com.termux/files/usr/bin/bash
# Setup Debian terminal (proot) in Termux + connect Local AI
set -e
echo "=== Debian Terminal untuk Local AI ==="
pkg update -y || true
pkg install -y proot-distro curl wget git python || true
if ! proot-distro list 2>/dev/null | grep -q debian; then
  proot-distro install debian
fi
echo "Masuk Debian: proot-distro login debian"
echo "Di dalam Debian, jalankan:"
echo "  apt update && apt install -y curl wget git python3 build-essential cmake"
echo "  curl -fsSL https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/linux-engine.sh | bash"
proot-distro login debian
