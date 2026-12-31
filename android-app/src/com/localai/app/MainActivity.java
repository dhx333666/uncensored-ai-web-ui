package com.localai.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final String PREFS = "localai";
    private static final String KEY_URL = "url";
    private static final String DEFAULT_URL = "http://127.0.0.1:3333";

    private WebView webView;
    private LinearLayout homePanel;
    private LinearLayout modelsPanel;
    private LinearLayout terminalPanel;
    private LinearLayout topBar;
    private TextView statusText;
    private EditText urlInput;
    private SharedPreferences prefs;
    private String currentTab = "home";

    private static final String[][] MODELS = new String[][]{
            // name, file, size/ram, url, note
            {"Gemma 2 2B Abliterated (Uncensored) - RECOMMENDED", "gemma-2-2b-it-abliterated-Q4_K_M.gguf", "1.6GB | RAM 4-8GB",
                    "https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf",
                    "Paling ringan & stabil untuk HP 8GB+. Uncensored."},
            {"Llama 3.2 3B Abliterated (Uncensored)", "Llama-3.2-3B-Instruct-abliterated-Q4_K_M.gguf", "2.0GB | RAM 6-8GB",
                    "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-abliterated-GGUF/resolve/main/Llama-3.2-3B-Instruct-abliterated-Q4_K_M.gguf",
                    "Lebih baru, masih ringan. Uncensored."},
            {"Qwen2.5 3B Abliterated (Uncensored)", "Qwen2.5-3B-Instruct-abliterated-Q4_K_M.gguf", "2.1GB | RAM 6-8GB",
                    "https://huggingface.co/bartowski/Qwen2.5-3B-Instruct-abliterated-GGUF/resolve/main/Qwen2.5-3B-Instruct-abliterated-Q4_K_M.gguf",
                    "Multilingual, uncensored."},
            {"Dolphin 2.8 Mistral 7B v02 (Uncensored)", "dolphin-2.8-mistral-7b-v02-q4_K_M.gguf", "4.4GB | RAM 8-12GB",
                    "https://huggingface.co/cognitivecomputations/dolphin-2.8-mistral-7b-v02-gguf/resolve/main/dolphin-2.8-mistral-7b-v02-q4_K_M.gguf",
                    "Lebih pintar, butuh RAM besar/swap. Uncensored."},
            {"Dolphin 2.9 Llama 3 8B (Uncensored)", "dolphin-2.9-llama3-8b-v2.9-q4_K_M.gguf", "4.9GB | RAM 8-12GB",
                    "https://huggingface.co/cognitivecomputations/dolphin-2.9-llama3-8b-v2.9-gguf/resolve/main/dolphin-2.9-llama3-8b-v2.9-q4_K_M.gguf",
                    "Sangat pintar, berat. Uncensored."},
            {"Llama 3.2 3B Instruct (Normal/Safe)", "Llama-3.2-3B-Instruct-Q4_K_M.gguf", "2.0GB | RAM 6-8GB",
                    "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf",
                    "Model normal/aman (bukan uncensored)."},
            {"Qwen2.5 1.5B Instruct (Normal/Safe)", "qwen2.5-1.5b-instruct-q4_k_m.gguf", "1.0GB | RAM 4-6GB",
                    "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
                    "Sangat ringan, normal/aman."},
            {"Phi-3.5 Mini Instruct (Normal/Safe)", "Phi-3.5-mini-instruct-Q4_K_M.gguf", "2.4GB | RAM 6-8GB",
                    "https://huggingface.co/bartowski/Phi-3.5-mini-instruct-GGUF/resolve/main/Phi-3.5-mini-instruct-Q4_K_M.gguf",
                    "Reasoning bagus, normal/aman."}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        w.setStatusBarColor(Color.parseColor("#06101f"));
        w.setNavigationBarColor(Color.parseColor("#06101f"));
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#06101f"));

        // Top bar
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.VERTICAL);
        topBar.setPadding(dp(16), dp(14), dp(16), dp(10));
        topBar.setBackgroundColor(Color.parseColor("#0d1d35"));
        root.addView(topBar);

        TextView title = new TextView(this);
        title.setText("Local AI");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        topBar.addView(title);

        statusText = new TextView(this);
        statusText.setText("Local uncensored AI agent • Termux / Linux • arm64");
        statusText.setTextColor(Color.parseColor("#9ec5e8"));
        statusText.setTextSize(12);
        statusText.setPadding(0, dp(4), 0, dp(10));
        topBar.addView(statusText);

        // Nav buttons
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        topBar.addView(nav);
        Button bHome = navBtn("Chat", "home"); nav.addView(bHome, navLp());
        Button bModels = navBtn("Model", "models"); LinearLayout.LayoutParams ml=navLp(); ml.leftMargin=dp(6); nav.addView(bModels, ml);
        Button bTerm = navBtn("Terminal", "terminal"); LinearLayout.LayoutParams tl=navLp(); tl.leftMargin=dp(6); nav.addView(bTerm, tl);
        Button bSetup = navBtn("Setup", "setup"); LinearLayout.LayoutParams sl=navLp(); sl.leftMargin=dp(6); nav.addView(bSetup, sl);

        // Content frame
        FrameLayout content = new FrameLayout(this);
        content.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(content);

        // WebView (chat)
        webView = new WebView(this);
        webView.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        content.addView(webView);
        setupWebView();

        // Home/setup panel
        homePanel = makeScrollPanel();
        content.addView(homePanel);
        buildHomePanel();

        // Models panel
        modelsPanel = makeScrollPanel();
        content.addView(modelsPanel);
        buildModelsPanel();

        // Terminal panel
        terminalPanel = makeScrollPanel();
        content.addView(terminalPanel);
        buildTerminalPanel();

        setContentView(root);
        showTab("home");
        // try connect automatically
        tryConnect(false);
    }

    private LinearLayout.LayoutParams navLp() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private Button navBtn(String label, final String tab) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.parseColor("#1a3458"));
        b.setPadding(dp(4), dp(8), dp(4), dp(8));
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showTab(tab); }
        });
        return b;
    }

    private LinearLayout makeScrollPanel() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setBackgroundColor(Color.parseColor("#06101f"));
        p.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        p.setLayoutParams(lp);
        return p;
    }

    private ScrollView wrapScroll(LinearLayout inner) {
        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        sv.addView(inner);
        return sv;
    }

    private void showTab(String tab) {
        currentTab = tab;
        homePanel.setVisibility(tab.equals("home") || tab.equals("setup") ? View.VISIBLE : View.GONE);
        modelsPanel.setVisibility(tab.equals("models") ? View.VISIBLE : View.GONE);
        terminalPanel.setVisibility(tab.equals("terminal") ? View.VISIBLE : View.GONE);
        webView.setVisibility(tab.equals("chat") ? View.VISIBLE : View.GONE);
        if (tab.equals("chat")) {
            tryConnect(true);
        }
        if (tab.equals("setup")) {
            // homePanel already contains setup; just show
            homePanel.setVisibility(View.VISIBLE);
        }
    }

    private void buildHomePanel() {
        ScrollView sv = new ScrollView(this);
        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(16), dp(16), dp(16), dp(24));
        sv.addView(inner);
        homePanel.addView(sv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        addH2(inner, "Hubungkan ke Server Local AI");
        addP(inner, "APK ini adalah aplikasi Local AI (chat + model manager + tutorial agent). Engine/model berjalan di Termux (Android) atau Linux, lalu APK ini terhubung ke server lokal.");

        addLabel(inner, "Server URL");
        urlInput = new EditText(this);
        urlInput.setText(getSavedUrl());
        urlInput.setTextColor(Color.WHITE);
        urlInput.setHint("http://127.0.0.1:3333");
        urlInput.setHintTextColor(Color.parseColor("#7f95b2"));
        urlInput.setSingleLine(true);
        urlInput.setBackgroundColor(Color.parseColor("#183050"));
        urlInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        inner.addView(urlInput, lpTop(8));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        inner.addView(row, lpTop(10));
        Button connectBtn = makeButton("Buka Chat", true);
        connectBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showTab("chat"); } });
        row.addView(connectBtn, rowParam(1f));
        Button saveBtn = makeButton("Simpan URL", false);
        LinearLayout.LayoutParams sp = rowParam(1f); sp.leftMargin = dp(8);
        saveBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { saveUrlFromInput(); Toast.makeText(MainActivity.this,"URL disimpan",Toast.LENGTH_SHORT).show(); } });
        row.addView(saveBtn, sp);

        Button testBtn = makeButton("Tes Koneksi", false);
        testBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { testConnection(); } });
        inner.addView(testBtn, lpTop(8));

        addDivider(inner);
        addH2(inner, "Quick Setup (Termux)");
        addP(inner, "Install Termux (F-Droid), lalu jalankan command ini. Setelah server jalan, tekan Buka Chat.");
        final String quick = quickTermuxCmd();
        addCodeBox(inner, quick);
        LinearLayout r2 = new LinearLayout(this); r2.setOrientation(LinearLayout.HORIZONTAL); inner.addView(r2, lpTop(8));
        Button copyQuick = makeButton("Copy Command", true);
        copyQuick.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { copyText(quick); } });
        r2.addView(copyQuick, rowParam(1f));
        Button openTermux = makeButton("Open Termux", false);
        LinearLayout.LayoutParams op = rowParam(1f); op.leftMargin=dp(8);
        openTermux.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { copyText(quick); openTermux(); } });
        r2.addView(openTermux, op);

        addDivider(inner);
        addP(inner, "Linux: jalankan server di Linux lalu isi URL LAN (contoh http://192.168.1.10:3333). Lihat tab Terminal untuk command.");
    }

    private void buildModelsPanel() {
        ScrollView sv = new ScrollView(this);
        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(16), dp(16), dp(16), dp(24));
        sv.addView(inner);
        modelsPanel.addView(sv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        addH2(inner, "Model Manager (GGUF)");
        addP(inner, "Pilih model, download lewat APK (DownloadManager), lalu pindahkan ke folder Termux: ~/uncensored-ai/Shared/models/ . Setelah itu restart server.");

        Button copyAll = makeButton("Copy semua perintah download (wget)", false);
        copyAll.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { copyText(allWgetCmd()); } });
        inner.addView(copyAll, lpTop(8));

        for (int i = 0; i < MODELS.length; i++) {
            final String[] m = MODELS[i];
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(12), dp(12), dp(12), dp(12));
            card.setBackgroundColor(Color.parseColor("#132743"));
            LinearLayout.LayoutParams clp = lpTop(10);
            inner.addView(card, clp);

            TextView name = new TextView(this);
            name.setText(m[0]);
            name.setTextColor(Color.WHITE);
            name.setTextSize(14);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(name);

            TextView meta = new TextView(this);
            meta.setText(m[2] + "\n" + m[4] + "\nFile: " + m[1]);
            meta.setTextColor(Color.parseColor("#b8cee6"));
            meta.setTextSize(12);
            meta.setPadding(0, dp(6), 0, dp(8));
            card.addView(meta);

            LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); card.addView(r);
            Button dl = makeButton("Download", true);
            dl.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { downloadModel(m[1], m[3]); } });
            r.addView(dl, rowParam(1f));
            Button copy = makeButton("Copy wget", false);
            LinearLayout.LayoutParams cp = rowParam(1f); cp.leftMargin=dp(8);
            copy.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { copyText(wgetCmd(m[1], m[3])); } });
            r.addView(copy, cp);
        }

        addDivider(inner);
        addP(inner, "Setelah download selesai (folder Download), pindahkan ke Termux:");
        addCodeBox(inner, "mv ~/storage/downloads/NAMA_MODEL.gguf ~/uncensored-ai/Shared/models/\ncd ~/uncensored-ai && bash Android/start-web.sh");
    }

    private void buildTerminalPanel() {
        ScrollView sv = new ScrollView(this);
        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(16), dp(16), dp(16), dp(24));
        sv.addView(inner);
        terminalPanel.addView(sv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        addH2(inner, "Jadikan AI Agent (Termux / Linux)");
        addP(inner, "Model AI berjalan lokal di terminal (llama.cpp). APK ini dipakai sebagai kontrol/chat. Gunakan command di bawah untuk install & konek.");

        addH3(inner, "Termux (Android arm64, RAM 8GB+)");
        final String termux = termuxFullCmd();
        addCodeBox(inner, termux);
        addCopyOpenRow(inner, termux);

        addDivider(inner);
        addH3(inner, "Linux (Ubuntu/Debian)");
        final String linux = linuxFullCmd();
        addCodeBox(inner, linux);
        Button copyLinux = makeButton("Copy Linux command", false);
        copyLinux.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { copyText(linux); } });
        inner.addView(copyLinux, lpTop(8));

        addDivider(inner);
        addH3(inner, "Perintah Agent di dalam chat");
        addCodeBox(inner, "/term ls -la\n/term pwd\n/term pkg update -y\n/term python3 --version\n/search berita terbaru AI\n/browse https://example.com");
        addP(inner, "Aktifkan Agent mode di Settings web UI. Command /term dijalankan lewat server lokal (aman: hanya device sendiri).");
    }

    private void addCopyOpenRow(LinearLayout inner, final String cmd) {
        LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); inner.addView(r, lpTop(8));
        Button copy = makeButton("Copy", true);
        copy.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { copyText(cmd); } });
        r.addView(copy, rowParam(1f));
        Button open = makeButton("Open Termux", false);
        LinearLayout.LayoutParams op = rowParam(1f); op.leftMargin=dp(8);
        open.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { copyText(cmd); openTermux(); } });
        r.addView(open, op);
    }

    private String quickTermuxCmd() {
        return "pkg update -y && pkg install -y python wget curl git clang cmake\n"
                + "cd ~ && git clone https://github.com/dhx333666/uncensored-ai-web-ui.git uncensored-ai\n"
                + "cd ~/uncensored-ai/Shared/models\n"
                + "wget -c --show-progress -O gemma-2-2b-it-abliterated-Q4_K_M.gguf \"https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf\"\n"
                + "cd ~/uncensored-ai && bash Android/start-web.sh";
    }

    private String termuxFullCmd() {
        return "# TERMUX (Android arm64, RAM 8GB+)\n"
                + "pkg update -y && pkg install -y python wget curl git clang cmake\n"
                + "termux-setup-storage\n"
                + "cd ~ && git clone https://github.com/dhx333666/uncensored-ai-web-ui.git uncensored-ai\n"
                + "cd ~/uncensored-ai\n"
                + "mkdir -p Shared/models && cd Shared/models\n"
                + "# Download model (pilih 1)\n"
                + wgetCmd(MODELS[0][1], MODELS[0][3]) + "\n"
                + "# " + wgetCmd(MODELS[1][1], MODELS[1][3]) + "\n"
                + "cd ~/uncensored-ai && bash Android/start-web.sh\n"
                + "# lalu buka APK ini -> Buka Chat (http://127.0.0.1:3333)";
    }

    private String linuxFullCmd() {
        return "# LINUX (Ubuntu/Debian)\n"
                + "sudo apt update && sudo apt install -y python3 wget curl git build-essential cmake\n"
                + "git clone https://github.com/dhx333666/uncensored-ai-web-ui.git\n"
                + "cd uncensored-ai-web-ui\n"
                + "git clone https://github.com/ggml-org/llama.cpp Shared/bin/llama.cpp\n"
                + "cmake -S Shared/bin/llama.cpp -B Shared/bin/llama.cpp/build -DLLAMA_BUILD_SERVER=ON\n"
                + "cmake --build Shared/bin/llama.cpp/build -j --target llama-server\n"
                + "cp Shared/bin/llama.cpp/build/bin/llama-server Shared/bin/llama-server\n"
                + "mkdir -p Shared/models && cd Shared/models\n"
                + wgetCmd(MODELS[0][1], MODELS[0][3]) + "\n"
                + "cd ../.. && bash Linux/start-web.sh\n"
                + "# lalu buka APK ini -> set URL http://IP_LINUX:3333 -> Buka Chat";
    }

    private String wgetCmd(String file, String url) {
        return "wget -c --show-progress -O " + file + " \"" + url + "\"";
    }

    private String allWgetCmd() {
        StringBuilder sb = new StringBuilder();
        sb.append("mkdir -p ~/uncensored-ai/Shared/models && cd ~/uncensored-ai/Shared/models\n");
        for (String[] m : MODELS) {
            sb.append("# ").append(m[0]).append("\n");
            sb.append(wgetCmd(m[1], m[3])).append("\n\n");
        }
        return sb.toString();
    }

    private void downloadModel(String fileName, String url) {
        try {
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            req.setTitle("Local AI model: " + fileName);
            req.setDescription("Downloading GGUF model for Local AI");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
            req.allowScanningByMediaScanner();
            dm.enqueue(req);
            Toast.makeText(this, "Download dimulai: " + fileName + " (cek notifikasi)", Toast.LENGTH_LONG).show();
            showMoveHint(fileName);
        } catch (Exception e) {
            Toast.makeText(this, "Download gagal: " + e.getMessage() + ". Coba Copy wget.", Toast.LENGTH_LONG).show();
        }
    }

    private void showMoveHint(final String fileName) {
        final String cmd = "mv ~/storage/downloads/" + fileName + " ~/uncensored-ai/Shared/models/\ncd ~/uncensored-ai && bash Android/start-web.sh";
        new AlertDialog.Builder(this)
                .setTitle("Setelah download selesai")
                .setMessage("File akan masuk ke folder Download. Pindahkan ke Termux dengan command:\n\n" + cmd)
                .setPositiveButton("Copy command", (d,w) -> copyText(cmd))
                .setNegativeButton("OK", null)
                .show();
    }

    private void testConnection() {
        saveUrlFromInput();
        final String url = getSavedUrl();
        statusText.setText("Menguji koneksi... " + url);
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    java.net.URL u = new java.net.URL(url + (url.endsWith("/") ? "" : "/") + "api/health");
                    java.net.HttpURLConnection c = (java.net.HttpURLConnection) u.openConnection();
                    c.setConnectTimeout(4000);
                    c.setReadTimeout(4000);
                    int code = c.getResponseCode();
                    java.io.InputStream is = (code >= 200 && code < 400) ? c.getInputStream() : c.getErrorStream();
                    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[1024]; int n;
                    if (is != null) { while ((n = is.read(buf)) > 0) { baos.write(buf, 0, n); if (baos.size() > 4000) break; } is.close(); }
                    final String body = baos.toString("UTF-8");
                    final boolean ok = code == 200 && body.contains("\"ok\"");
                    runOnUiThread(new Runnable() { @Override public void run() {
                        statusText.setText(ok ? "Terhubung ✓ " + url : "Server merespon tapi belum siap: " + url);
                        Toast.makeText(MainActivity.this, ok ? "Koneksi OK" : "Belum siap: " + body, Toast.LENGTH_LONG).show();
                    }});
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() { @Override public void run() {
                        statusText.setText("Gagal konek: " + e.getMessage());
                        Toast.makeText(MainActivity.this, "Gagal konek. Pastikan server Termux jalan.", Toast.LENGTH_LONG).show();
                    }});
                }
            }
        }).start();
    }

    private void tryConnect(boolean userInitiated) {
        saveUrlFromInput();
        final String url = getSavedUrl();
        statusText.setText("Menghubungkan ke " + url + " ...");
        webView.setVisibility(View.VISIBLE);
        homePanel.setVisibility(View.GONE);
        modelsPanel.setVisibility(View.GONE);
        terminalPanel.setVisibility(View.GONE);
        currentTab = "chat";
        webView.loadUrl(url);
    }

    private void saveUrlFromInput() {
        if (urlInput == null) return;
        String url = urlInput.getText().toString().trim();
        if (url.isEmpty()) url = DEFAULT_URL;
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "http://" + url;
        while (url.endsWith("/")) url = url.substring(0, url.length()-1);
        saveUrl(url);
        urlInput.setText(url);
    }

    private void setupWebView() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        String ua = s.getUserAgentString();
        if (ua == null) ua = "LocalAI";
        s.setUserAgentString(ua + " LocalAI-APK/1.1");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                statusText.setText("Terhubung: " + url);
            }
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame()) {
                    showConnectError("Server belum jalan di " + getSavedUrl());
                }
            }
            @Override @SuppressWarnings("deprecation")
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                showConnectError("Gagal konek: " + description);
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onConsoleMessage(ConsoleMessage cm) { return true; }
        });
        webView.setBackgroundColor(Color.parseColor("#06101f"));
    }

    private void showConnectError(String msg) {
        statusText.setText(msg);
        webView.setVisibility(View.GONE);
        showTab("home");
        Toast.makeText(this, "Server belum terhubung. Jalankan Termux lalu Connect.", Toast.LENGTH_LONG).show();
    }

    // ---------- UI helpers ----------
    private void addH2(LinearLayout p, String t) { TextView v=new TextView(this); v.setText(t); v.setTextColor(Color.WHITE); v.setTextSize(18); v.setTypeface(Typeface.DEFAULT_BOLD); v.setPadding(0,dp(6),0,dp(6)); p.addView(v); }
    private void addH3(LinearLayout p, String t) { TextView v=new TextView(this); v.setText(t); v.setTextColor(Color.parseColor("#dff3ff")); v.setTextSize(15); v.setTypeface(Typeface.DEFAULT_BOLD); v.setPadding(0,dp(10),0,dp(4)); p.addView(v); }
    private void addP(LinearLayout p, String t) { TextView v=new TextView(this); v.setText(t); v.setTextColor(Color.parseColor("#bfd3ea")); v.setTextSize(13); v.setLineSpacing(0,1.25f); v.setPadding(0,dp(2),0,dp(6)); p.addView(v); }
    private void addLabel(LinearLayout p, String t) { TextView v=new TextView(this); v.setText(t); v.setTextColor(Color.parseColor("#e6f2ff")); v.setTextSize(13); v.setTypeface(Typeface.DEFAULT_BOLD); p.addView(v, lpTop(8)); }
    private void addDivider(LinearLayout p) { View v=new View(this); v.setBackgroundColor(Color.parseColor("#27405f")); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)); lp.topMargin=dp(14); lp.bottomMargin=dp(8); p.addView(v,lp); }
    private void addCodeBox(LinearLayout p, String code) {
        TextView v=new TextView(this); v.setText(code); v.setTextColor(Color.parseColor("#d8f3ff")); v.setTextSize(12);
        v.setTypeface(Typeface.MONOSPACE); v.setBackgroundColor(Color.parseColor("#0a1a30"));
        v.setPadding(dp(12),dp(12),dp(12),dp(12)); v.setTextIsSelectable(true);
        p.addView(v, lpTop(6));
    }
    private Button makeButton(String text, boolean primary) {
        Button b = new Button(this);
        b.setText(text); b.setAllCaps(false); b.setTextSize(13);
        b.setTextColor(primary ? Color.parseColor("#04232d") : Color.WHITE);
        b.setBackgroundColor(primary ? Color.parseColor("#7ae7d6") : Color.parseColor("#223a5e"));
        b.setPadding(dp(10), dp(10), dp(10), dp(10));
        return b;
    }
    private LinearLayout.LayoutParams lpTop(int topDp) { LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.topMargin=dp(topDp); return lp; }
    private LinearLayout.LayoutParams rowParam(float weight) { return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight); }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private String getSavedUrl() { return prefs.getString(KEY_URL, DEFAULT_URL); }
    private void saveUrl(String url) { prefs.edit().putString(KEY_URL, url).apply(); }

    private void copyText(String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("LocalAI", text));
            Toast.makeText(this, "Disalin", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Gagal copy: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void openTermux() {
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage("com.termux");
            if (i != null) { startActivity(i); return; }
        } catch (Exception ignored) {}
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://f-droid.org/en/packages/com.termux/"));
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Install Termux dari F-Droid", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onBackPressed() {
        if ("chat".equals(currentTab) && webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        if (!"home".equals(currentTab)) {
            showTab("home");
            return;
        }
        super.onBackPressed();
    }
}
