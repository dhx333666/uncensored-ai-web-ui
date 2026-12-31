# Local AI (Standalone Android APK) — v2.6

Aplikasi Android **standalone all-in-one** untuk Local AI (chat, browser, model manager, skills, setup). Tampilan chat **sama seperti website** (Liquid Glass UI) di dalam app.

## Download APK
- Releases: https://github.com/dhx333666/uncensored-ai-web-ui/releases/tag/apk-latest
- APK: https://github.com/dhx333666/uncensored-ai-web-ui/releases/download/apk-latest/LocalAI.apk

## Fitur
- **Chat UI sama seperti website** (WebView UI Liquid Glass).
- **Install model langsung di dalam APK** (download ke storage app, ada progress) — tanpa Termux.
- **Install Engine AI langsung di dalam APK** (download llama.cpp arm64) — tanpa Termux.
- **Terminal bawaan di dalam APK** (local shell) + opsi Termux/Linux/Debian.
- **Browser** in-app.
- **Skills** tersimpan lokal di app.
- **Theme**: Liquid Glass / AMOLED / Light.
- **Menu bawah liquid glass** dengan animasi gelembung.

## Pilihan cara pakai

### 1) Full di dalam APK (tanpa Termux)
1. Install `LocalAI.apk`
2. Tab **Model** → **Install di APK** (model tersimpan di app)
3. Tab **Setup** → **Install Engine** → **Start Engine**
4. Tab **Chat** (langsung jalan di APK)

### 2) Opsi Termux (terminal eksternal)
```bash
curl -fsSL https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/termux-engine.sh | bash
```

### 2) Linux
```bash
curl -fsSL https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/linux-engine.sh | bash
```
Lalu set URL server di app ke `http://IP_LINUX:3333`.

## Model
Gemma 2 2B Abliterated (default), Llama 3.2 3B Abliterated, Qwen2.5 3B Abliterated, Dolphin Mistral 7B, Dolphin Llama3 8B, Llama 3.2 3B Instruct, Qwen2.5 1.5B Instruct, Phi-3.5 Mini.

## Catatan
- Download/install model dilakukan di dalam APK.
- Inference GGUF memakai engine llama.cpp lokal (dijalankan oleh 1 command) — paling stabil di Android/Termux & Linux.
- Jangan expose server ke internet publik.
