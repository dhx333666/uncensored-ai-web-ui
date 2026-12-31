package com.localai.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.ConsoleMessage;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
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
    private LinearLayout errorPanel;
    private TextView errorText;
    private EditText urlInput;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        w.setStatusBarColor(Color.parseColor("#06101f"));
        w.setNavigationBarColor(Color.parseColor("#06101f"));
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#06101f"));

        webView = new WebView(this);
        webView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(webView);

        // Error / setup panel (shown when server is not reachable)
        errorPanel = new LinearLayout(this);
        errorPanel.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        errorPanel.setPadding(pad, dp(36), pad, pad);
        errorPanel.setBackgroundColor(Color.parseColor("#06101f"));
        errorPanel.setVisibility(View.GONE);
        FrameLayout.LayoutParams ep = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        root.addView(errorPanel, ep);

        TextView title = new TextView(this);
        title.setText("Local AI");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        errorPanel.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Local uncensored AI agent (Termux / Linux)\nServer belum terhubung.");
        sub.setTextColor(Color.parseColor("#b6c9e0"));
        sub.setTextSize(14);
        sub.setPadding(0, dp(8), 0, dp(18));
        errorPanel.addView(sub);

        TextView urlLabel = new TextView(this);
        urlLabel.setText("Server URL (Termux lokal / Linux LAN):");
        urlLabel.setTextColor(Color.parseColor("#dce9fa"));
        errorPanel.addView(urlLabel);

        urlInput = new EditText(this);
        urlInput.setText(getSavedUrl());
        urlInput.setTextColor(Color.WHITE);
        urlInput.setHint("http://127.0.0.1:3333");
        urlInput.setHintTextColor(Color.parseColor("#7f95b2"));
        urlInput.setSingleLine(true);
        urlInput.setBackgroundColor(Color.parseColor("#183050"));
        urlInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ip.topMargin = dp(8);
        ip.bottomMargin = dp(12);
        errorPanel.addView(urlInput, ip);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        errorPanel.addView(row);

        Button connectBtn = makeButton("Connect", true);
        connectBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { connect(); }
        });
        row.addView(connectBtn, rowParam(1f));

        Button setupBtn = makeButton("Setup / Install", false);
        setupBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSetup(); }
        });
        LinearLayout.LayoutParams sp2 = rowParam(1f); sp2.leftMargin = dp(8);
        row.addView(setupBtn, sp2);

        Button termuxBtn = makeButton("Open Termux", false);
        termuxBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openTermux(); }
        });
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = dp(10);
        errorPanel.addView(termuxBtn, tp);

        errorText = new TextView(this);
        errorText.setTextColor(Color.parseColor("#ffb4b4"));
        errorText.setTextSize(12);
        errorText.setPadding(0, dp(14), 0, 0);
        errorPanel.addView(errorText);

        TextView hint = new TextView(this);
        hint.setText("\nCara cepat:\n1. Install Termux + jalankan script setup (tombol Setup / Install).\n2. Setelah server jalan, tekan Connect.\n3. Untuk Linux, jalankan server di Linux lalu isi URL LAN.");
        hint.setTextColor(Color.parseColor("#93a9c4"));
        hint.setTextSize(12);
        errorPanel.addView(hint);

        setContentView(root);
        setupWebView();
        connect();
    }

    private Button makeButton(String text, boolean primary) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(primary ? Color.parseColor("#04232d") : Color.WHITE);
        b.setBackgroundColor(primary ? Color.parseColor("#7ae7d6") : Color.parseColor("#223a5e"));
        b.setPadding(dp(10), dp(10), dp(10), dp(10));
        return b;
    }

    private LinearLayout.LayoutParams rowParam(float weight) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
        return lp;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private String getSavedUrl() {
        return prefs.getString(KEY_URL, DEFAULT_URL);
    }

    private void saveUrl(String url) {
        prefs.edit().putString(KEY_URL, url).apply();
    }

    private void connect() {
        String url = urlInput.getText().toString().trim();
        if (url.isEmpty()) url = DEFAULT_URL;
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "http://" + url;
        saveUrl(url);
        errorText.setText("");
        errorPanel.setVisibility(View.GONE);
        webView.setVisibility(View.VISIBLE);
        webView.loadUrl(url);
    }

    private void setupWebView() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setUserAgentString(s.getUserAgentString() + " LocalAI-APK/1.0");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                // keep showing webview
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame()) {
                    showError("Tidak bisa terhubung ke server.\n" + getSavedUrl() + "\n\nPastikan server jalan di Termux: bash ~/uncensored-ai/Android/start-web.sh");
                }
            }

            @Override
            @SuppressWarnings("deprecation")
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                showError("Tidak bisa terhubung: " + description + "\n" + failingUrl);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onConsoleMessage(ConsoleMessage cm) { return true; }
        });
    }

    private void showError(String msg) {
        webView.setVisibility(View.GONE);
        errorPanel.setVisibility(View.VISIBLE);
        errorText.setText(msg);
    }

    private void showSetup() {
        final String cmd = "# TERMUX (Android arm64, RAM 8GB+)\n"
                + "pkg update -y && pkg install -y python wget curl git clang cmake\n"
                + "cd ~ && [ -d uncensored-ai ] || git clone https://github.com/dhx333666/uncensored-ai-web-ui.git uncensored-ai\n"
                + "cd ~/uncensored-ai\n"
                + "mkdir -p Shared/models && cd Shared/models\n"
                + "# Model uncensored ringan/stabil (pilih salah satu)\n"
                + "wget -c --show-progress -O gemma-2-2b-it-abliterated-Q4_K_M.gguf \"https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf\"\n"
                + "# wget -c --show-progress -O Llama-3.2-3B-Instruct-abliterated-Q4_K_M.gguf \"https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-abliterated-GGUF/resolve/main/Llama-3.2-3B-Instruct-abliterated-Q4_K_M.gguf\"\n"
                + "# wget -c --show-progress -O dolphin-2.9-llama3-8b-v2.9-q4_K_M.gguf \"https://huggingface.co/cognitivecomputations/dolphin-2.9-llama3-8b-v2.9-gguf/resolve/main/dolphin-2.9-llama3-8b-v2.9-q4_K_M.gguf\"\n"
                + "cd ~/uncensored-ai && bash Android/start-web.sh\n\n"
                + "# LINUX (Ubuntu/Debian)\n"
                + "# sudo apt update && sudo apt install -y python3 wget curl git build-essential cmake\n"
                + "# git clone https://github.com/dhx333666/uncensored-ai-web-ui.git && cd uncensored-ai-web-ui\n"
                + "# (download model ke Shared/models lalu jalankan server sesuai README)";

        ScrollView sv = new ScrollView(this);
        TextView tv = new TextView(this);
        tv.setText(cmd);
        tv.setTextSize(12);
        tv.setTextColor(Color.WHITE);
        tv.setPadding(dp(16), dp(16), dp(16), dp(16));
        tv.setTextIsSelectable(true);
        sv.addView(tv);

        new AlertDialog.Builder(this)
                .setTitle("Setup Termux / Linux")
                .setView(sv)
                .setPositiveButton("Copy", (d, w) -> copyText(cmd))
                .setNeutralButton("Open Termux", (d, w) -> { copyText(cmd); openTermux(); })
                .setNegativeButton("Close", null)
                .show();
    }

    private void copyText(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("LocalAI setup", text));
        Toast.makeText(this, "Command disalin. Paste di Termux.", Toast.LENGTH_LONG).show();
    }

    private void openTermux() {
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage("com.termux");
            if (i != null) {
                startActivity(i);
                return;
            }
        } catch (Exception ignored) {}
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("termux://"));
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Termux belum terpasang. Install dari F-Droid.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.getVisibility() == View.VISIBLE && webView.canGoBack()) {
            webView.goBack();
        } else if (errorPanel.getVisibility() != View.VISIBLE && webView.getVisibility() == View.VISIBLE) {
            // show setup instead of exiting accidentally
            webView.loadUrl(getSavedUrl());
        } else {
            super.onBackPressed();
        }
    }
}
