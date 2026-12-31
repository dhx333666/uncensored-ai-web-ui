# Local AI — ChatGPT-style Web UI (Termux)

UI web baru untuk model GGUF uncensored lokal (`gemma-2-2b-it-abliterated-Q4_K_M.gguf`). Engine & model lama tetap dipakai tanpa diubah. Semua UI desktop/legacy lama sudah dihapus; hanya tampilan baru ini yang dipakai.

## File yang diperlukan

- `Shared/ChatGPTUI.html` — UI baru (mobile + desktop, animasi, settings lengkap)
- `Shared/web_server.py` — API, proxy llama.cpp, terminal bridge, browser search
- `Shared/logo.svg`, `Shared/icon-192.png`, `Shared/icon-512.png`, `Shared/manifest.json` — logo & pintasan HP
- `Android/start-web.sh`, `Android/stop-web.sh` — jalankan / matikan layanan
- `~/.termux/boot/start-uncensored-ai.sh` — autostart Termux:Boot
- `Shared/chat_data/` — history chat, settings, profil, skill, MCP
- `Shared/models/*.gguf` & `Shared/bin/llama-server-android` + `Shared/bin/llama.cpp/build/bin/` — model & engine (jangan dihapus)

## Warna & Tampilan dipisah

Settings → **Tampilan** punya 2 bagian independen:

1. **Warna / Color**: Navy Aurora, Charcoal, Black, White, Violet, Rose, atau **Warna Custom Bebas** (3 color picker: Background, Accent, Text).
2. **Tampilan / Display Style**: **Liquid Glass**, **Frosted Glass**, **Gradient**, **Solid**.

Keduanya bisa dikombinasikan bebas — misalnya `White + Liquid Glass`, `Black + Liquid Glass`, `Violet + Solid`, dll. Liquid Glass **bukan lagi theme**, melainkan efek tampilan yang bisa diterapkan ke warna mana pun.

## Fitur

- Bahasa UI: **Bahasa Indonesia / English** (tombol 🌐 di header)
- Streaming dengan efek mengetik kiri→kanan + cursor, kartu **Berpikir…**, **Menjalankan command**, **Membuat script**, **Mencari web**
- Browser / Web Search: tombol 🌐 Browser atau `/search <query>`, `/browse <url>`
- Command `/` & `@`: `/term <cmd>`, `/new`, `/clear`, `/model`, skill custom
- Skill manager + MCP config (`Shared/chat_data/mcp.json`), upload gambar/PDF/teks
- Context mode UI **Unlimited** (batas nyata tetap `-c` llama-server & RAM HP)

## Logo & pintasan di HP

- Logo AI: `Shared/logo.svg` (dipakai di sidebar, favicon, dan avatar assistant).
- Buka `http://localhost:3333` di Chrome Android → menu **⋮ → Tambahkan ke Layar Utama / Install app → Tambah**.
- Tombol **📲** di header membuka panduan + tombol **Pasang Sekarang** bila didukung browser.

## Performa HP Android

`Android/start-web.sh` memakai `-t 4 -np 1 -cb -c 2048` (1 slot penuh, 4 thread, hemat RAM & panas). Bisa di-override:

```bash
CTX_SIZE=4096 THREADS=4 NP=1 bash Android/start-web.sh
```

Jika HP panas (~60°C+), inference otomatis melambat karena thermal throttling. Di HP, animasi aurora & backdrop-filter berat dimatikan otomatis agar tidak glitch saat AI menjawab.

## Menjalankan & berhenti

```bash
cd ~/uncensored-ai
bash Android/start-web.sh
# buka http://localhost:3333

bash Android/stop-web.sh        # web server saja
bash Android/stop-web.sh --all  # web + engine
```

Autostart: install & buka sekali **Termux:Boot**, matikan battery optimization untuk Termux & Termux:Boot. Script boot tidak membuka browser otomatis (`NO_OPEN_BROWSER=1`).

## Keamanan

`/api/terminal` memberi akses shell Termux lokal. Pakai hanya di perangkat pribadi; jangan expose port 3333 ke internet publik tanpa proteksi.
