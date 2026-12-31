# Local AI (Standalone Android APK) — v2

Aplikasi Android **standalone all-in-one** untuk Local AI (chat, browser, model manager, skills, setup agent terminal). UI modern dark/glass, native (bukan WebUI project lama).

## Download APK
- Releases: https://github.com/dhx333666/uncensored-ai-web-ui/releases/tag/apk-latest
- APK: https://github.com/dhx333666/uncensored-ai-web-ui/releases/download/apk-latest/LocalAI.apk

## Fitur (all-in-one)
- **Chat AI native** (streaming) langsung ke engine lokal.
- **Browser** in-app.
- **Model Manager**: download model GGUF dari APK (DownloadManager) + command `wget/curl`.
- **Skills**: skill custom tersimpan lokal di app.
- **Setup**: 1 command untuk hubungkan engine Termux/Linux.

## Cara pakai (Termux Android, arm64, RAM 8GB+)
1. Install `LocalAI.apk`.
2. Buka Termux, jalankan **1 command**:

```bash
curl -fsSL https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/termux-engine.sh | bash
```

Atau wget:
```bash
wget -qO- https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/termux-engine.sh | bash
```

3. Buka app Local AI → tab **Chat** (engine default `http://127.0.0.1:8080`).

## Linux
```bash
curl -fsSL https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/linux-engine.sh | bash
```
Lalu set Engine URL di app ke `http://IP_LINUX:8080`.

## Model (contoh)
- Gemma 2 2B Abliterated Q4_K_M (uncensored, ringan/stabil) — default
- Llama 3.2 3B Abliterated Q4_K_M (uncensored)
- Qwen2.5 3B Abliterated Q4_K_M (uncensored)
- Dolphin 2.8 Mistral 7B v02 Q4_K_M (uncensored)
- Dolphin 2.9 Llama 3 8B Q4_K_M (uncensored)
- Llama 3.2 3B Instruct Q4_K_M (normal/safe)
- Qwen2.5 1.5B Instruct Q4_K_M (normal/safe)
- Phi-3.5 Mini Instruct Q4_K_M (normal/safe)

## Catatan
- App UI mandiri. Inference lokal memakai engine llama.cpp yang dijalankan oleh 1 command (paling stabil untuk GGUF di Termux/Linux).
- Jangan expose engine ke internet publik.
