# Local AI — Uncensored Web UI + Termux/Linux Agent + Android APK

Project ini menjalankan AI lokal (GGUF/llama.cpp) dengan tampilan web ChatGPT-style modern (Liquid Glass) dan mode Agent/Terminal. Cocok untuk **Android Termux (arm64, RAM 8GB+ direkomendasikan)** dan Linux.

> Repo ini **tidak** menyertakan file model GGUF besar. Model di-download lewat `wget/curl` (lihat katalog model).

## Fitur utama

- UI web baru: Liquid Glass / Frosted / Gradient / Solid (tampilan) + warna bebas/custom (terpisah).
- Chat streaming stabil (tanpa glitch), Bahasa Indonesia / English.
- Agent mode + `/term <command>` untuk terminal Termux/Linux.
- Browser search tool (`/search`, `/browse`, tombol Browser).
- Katalog model (uncensored + normal/safe) dengan perintah download `wget/curl`.
- Script start untuk Android Termux dan Linux.
- Source Android APK (WebView launcher) + GitHub Actions build APK.

## 1) Android Termux (arm64) — paling stabil

```bash
pkg update -y
pkg install -y python wget curl git clang cmake

cd ~
git clone https://github.com/dhx333666/uncensored-ai-web-ui.git uncensored-ai
cd ~/uncensored-ai

mkdir -p Shared/models && cd Shared/models
# Pilih model (contoh uncensored ringan, stabil untuk RAM 8GB+)
wget -c --show-progress -O gemma-2-2b-it-abliterated-Q4_K_M.gguf \
  "https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf"

cd ~/uncensored-ai
bash Android/start-web.sh
```

Buka: `http://localhost:3333`

Stop:
```bash
bash Android/stop-web.sh        # stop web
bash Android/stop-web.sh --all  # stop web + engine
```

## 2) Linux (Ubuntu/Debian)

```bash
sudo apt update
sudo apt install -y python3 wget curl git build-essential cmake

git clone https://github.com/dhx333666/uncensored-ai-web-ui.git
cd uncensored-ai-web-ui

# build llama.cpp server (sekali saja)
git clone https://github.com/ggml-org/llama.cpp Shared/bin/llama.cpp
cmake -S Shared/bin/llama.cpp -B Shared/bin/llama.cpp/build -DLLAMA_BUILD_SERVER=ON
cmake --build Shared/bin/llama.cpp/build -j --target llama-server
cp Shared/bin/llama.cpp/build/bin/llama-server Shared/bin/llama-server

# download model
mkdir -p Shared/models
wget -c --show-progress -O Shared/models/gemma-2-2b-it-abliterated-Q4_K_M.gguf \
  "https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf"

bash Linux/start-web.sh
```

## 3) Android APK

Folder `android-app/` berisi source APK (WebView launcher) yang menghubungkan ke server lokal Termux (`http://127.0.0.1:3333`) atau server Linux di LAN.

- Tombol **Setup / Install** menampilkan perintah `wget/curl` untuk install Termux + download model + jalankan agent.
- Tombol **Open Termux** membuka Termux.
- URL server bisa diganti (mis. `http://192.168.x.x:3333`).

### Download / build APK
- GitHub Actions workflow: `.github/workflows/build-apk.yml` akan build APK (artifact `LocalAI-apk`).
- Build manual di Linux dengan Android SDK:
  ```bash
  cd android-app
  # butuh Android SDK platform 34 + build-tools 34.0.0
  bash build-apk.sh   # (sesuaikan SDK path; di Termux perlu android.jar+framework lengkap)
  ```

## Model katalog (contoh, RAM 8GB+)

| Model | Tipe | Ukuran | RAM saran | Catatan |
|---|---|---:|---:|---|
| Gemma 2 2B Abliterated Q4_K_M | Uncensored | 1.6 GB | 4-8 GB | Paling ringan/stabil untuk HP |
| Llama 3.2 3B Abliterated Q4_K_M | Uncensored | 2.0 GB | 6-8 GB | Lebih baru, masih ringan |
| Qwen2.5 3B Abliterated Q4_K_M | Uncensored | 2.1 GB | 6-8 GB | Multilingual |
| Dolphin 2.8 Mistral 7B v02 Q4_K_M | Uncensored | 4.4 GB | 8-12 GB | Coding/chat kuat |
| Dolphin 2.9 Llama 3 8B Q4_K_M | Uncensored | 4.9 GB | 8-12 GB | Paling pintar (butuh RAM/swap) |
| Llama 3.2 3B Instruct Q4_K_M | Normal/Safe | 2.0 GB | 6-8 GB | Resmi Meta |
| Qwen2.5 1.5B Instruct Q4_K_M | Normal/Safe | 1.0 GB | 4-6 GB | Sangat ringan |
| Phi-3.5 Mini Instruct Q4_K_M | Normal/Safe | 2.4 GB | 6-8 GB | Reasoning bagus |

Semua link download ada di UI (Settings → Katalog Model) dengan perintah `wget/curl`.

## Catatan stabilitas (HP 8GB)

- Default aman: `-c 2048 -t 4 -np 1 -cb`.
- Jangan pakai `-np 4` di HP kecil; bikin context pecah & lambat.
- Jika HP panas (thermal throttling) jawaban bisa melambat; ini normal.
- UI mobile mematikan blur/aurora berat otomatis untuk mencegah glitch.

## Keamanan

`/api/terminal` memberi akses shell lokal. Gunakan hanya di perangkat pribadi. Jangan expose port ke internet publik.
