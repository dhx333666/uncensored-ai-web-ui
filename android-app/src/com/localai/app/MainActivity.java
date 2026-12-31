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
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final String PREFS = "localai";
    private static final String KEY_ENGINE = "engine_url";
    private static final String KEY_CHATS = "chats_json";
    private static final String KEY_SKILLS = "skills_json";
    private static final String DEFAULT_ENGINE = "http://127.0.0.1:3333";
    private static int BG = Color.parseColor("#07111f");
    private static int BG2 = Color.parseColor("#0d1b2f");
    private static int CARD = Color.parseColor("#12243d");
    private static int CARD2 = Color.parseColor("#18304f");
    private static int STROKE = Color.parseColor("#2a4668");
    private static int TEXT = Color.parseColor("#eef6ff");
    private static int MUTED = Color.parseColor("#9bb3cc");
    private static int ACCENT = Color.parseColor("#7ae7d6");
    private static int ACCENT2 = Color.parseColor("#38bdf8");
    private static int DANGER = Color.parseColor("#fb7185");
    private static final String KEY_THEME = "theme";

    private SharedPreferences prefs;
    private FrameLayout content;
    private LinearLayout navBar, chatPanel, modelsPanel, skillsPanel, setupPanel, terminalPanel;
    private TextView terminalOutput;
    private EditText terminalInput;
    private WebView webView, browserView;
    private ScrollView chatScroll;
    private LinearLayout chatList;
    private EditText chatInput, engineInput;
    private TextView statusDot, statusText, titleText;
    private String currentTab = "chat";
    private JSONArray chatMessages = new JSONArray();
    private volatile boolean generating = false;
    private LinearLayout installedModelsBox = null;

    private static final String[][] MODELS = new String[][]{
            {"Gemma 2 2B Abliterated", "gemma-2-2b-it-abliterated-Q4_K_M.gguf", "1.6 GB • RAM 4-8 GB • uncensored", "https://huggingface.co/bartowski/gemma-2-2b-it-abliterated-GGUF/resolve/main/gemma-2-2b-it-abliterated-Q4_K_M.gguf"},
            {"Llama 3.2 3B Abliterated", "Llama-3.2-3B-Instruct-abliterated-Q4_K_M.gguf", "2.0 GB • RAM 6-8 GB • uncensored", "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-abliterated-GGUF/resolve/main/Llama-3.2-3B-Instruct-abliterated-Q4_K_M.gguf"},
            {"Qwen2.5 3B Abliterated", "Qwen2.5-3B-Instruct-abliterated-Q4_K_M.gguf", "2.1 GB • RAM 6-8 GB • uncensored", "https://huggingface.co/bartowski/Qwen2.5-3B-Instruct-abliterated-GGUF/resolve/main/Qwen2.5-3B-Instruct-abliterated-Q4_K_M.gguf"},
            {"Dolphin 2.8 Mistral 7B v02", "dolphin-2.8-mistral-7b-v02-q4_K_M.gguf", "4.4 GB • RAM 8-12 GB • uncensored", "https://huggingface.co/cognitivecomputations/dolphin-2.8-mistral-7b-v02-gguf/resolve/main/dolphin-2.8-mistral-7b-v02-q4_K_M.gguf"},
            {"Dolphin 2.9 Llama 3 8B", "dolphin-2.9-llama3-8b-v2.9-q4_K_M.gguf", "4.9 GB • RAM 8-12 GB • uncensored", "https://huggingface.co/cognitivecomputations/dolphin-2.9-llama3-8b-v2.9-gguf/resolve/main/dolphin-2.9-llama3-8b-v2.9-q4_K_M.gguf"},
            {"Llama 3.2 3B Instruct", "Llama-3.2-3B-Instruct-Q4_K_M.gguf", "2.0 GB • RAM 6-8 GB • normal", "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf"},
            {"Qwen2.5 1.5B Instruct", "qwen2.5-1.5b-instruct-q4_k_m.gguf", "1.0 GB • RAM 4-6 GB • normal", "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf"},
            {"Phi-3.5 Mini Instruct", "Phi-3.5-mini-instruct-Q4_K_M.gguf", "2.4 GB • RAM 6-8 GB • normal", "https://huggingface.co/bartowski/Phi-3.5-mini-instruct-GGUF/resolve/main/Phi-3.5-mini-instruct-Q4_K_M.gguf"}
    };

    private void applyTheme() {
        String t = prefs.getString(KEY_THEME, "liquid");
        if ("light".equals(t)) { BG=Color.parseColor("#f5f7fb"); BG2=Color.parseColor("#ffffff"); CARD=Color.parseColor("#ffffff"); CARD2=Color.parseColor("#eef2f8"); STROKE=Color.parseColor("#d7e0ec"); TEXT=Color.parseColor("#18212b"); MUTED=Color.parseColor("#5e6f82"); ACCENT=Color.parseColor("#0ea5a4"); ACCENT2=Color.parseColor("#2563eb"); DANGER=Color.parseColor("#e11d48"); }
        else if ("amoled".equals(t)) { BG=Color.parseColor("#000000"); BG2=Color.parseColor("#0a0a0a"); CARD=Color.parseColor("#121212"); CARD2=Color.parseColor("#1b1b1b"); STROKE=Color.parseColor("#2a2a2a"); TEXT=Color.parseColor("#f5f5f5"); MUTED=Color.parseColor("#a3a3a3"); ACCENT=Color.parseColor("#7ae7d6"); ACCENT2=Color.parseColor("#38bdf8"); DANGER=Color.parseColor("#fb7185"); }
        else { BG=Color.parseColor("#07111f"); BG2=Color.parseColor("#0d1b2f"); CARD=Color.parseColor("#12243d"); CARD2=Color.parseColor("#18304f"); STROKE=Color.parseColor("#2a4668"); TEXT=Color.parseColor("#eef6ff"); MUTED=Color.parseColor("#9bb3cc"); ACCENT=Color.parseColor("#7ae7d6"); ACCENT2=Color.parseColor("#38bdf8"); DANGER=Color.parseColor("#fb7185"); }
    }
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        applyTheme();
        Window w = getWindow(); w.setStatusBarColor(BG); w.setNavigationBarColor(BG2);
        loadChat();

        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG);
        root.addView(buildHeader());
        content = new FrameLayout(this); content.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(content);

        buildChatPanel();
        buildBrowserPanel();
        buildModelsPanel();
        buildSkillsPanel();
        buildTerminalPanel();
        buildSetupPanel();

        navBar = buildNav(); root.addView(navBar);
        setContentView(root);
        showTab("chat");
        testConnection(false);
    }

    private View buildHeader() {
        LinearLayout h = new LinearLayout(this); h.setOrientation(LinearLayout.HORIZONTAL); h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(dp(16), dp(16), dp(14), dp(12)); GradientDrawable hg=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{BG2, CARD}); hg.setCornerRadii(new float[]{0,0,0,0,dp(22),dp(22),dp(22),dp(22)}); h.setBackground(hg);
        LinearLayout icon = new LinearLayout(this); icon.setGravity(Gravity.CENTER); icon.setBackground(round(ACCENT, dp(14)));
        h.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));
        TextView it = new TextView(this); it.setText("AI"); it.setTextColor(Color.parseColor("#05302a")); it.setTypeface(Typeface.DEFAULT_BOLD); it.setTextSize(14); icon.addView(it);
        LinearLayout t = new LinearLayout(this); t.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); tlp.leftMargin = dp(12); h.addView(t, tlp);
        titleText = tv("Local AI", 20, TEXT, true); t.addView(titleText);
        statusText = tv("Standalone app • chat • model • browser • agent", 12, MUTED, false); t.addView(statusText);
        statusDot = tv("●", 14, Color.parseColor("#fbbf24"), false); h.addView(statusDot);
        return h;
    }

    private LinearLayout buildNav() {
        LinearLayout n = new LinearLayout(this); n.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Color.parseColor("#3a1e3f66"), Color.parseColor("#ee0b1828")});
        bg.setCornerRadii(new float[]{dp(28),dp(28),dp(28),dp(28),0,0,0,0});
        bg.setStroke(dp(1), Color.parseColor("#66c8e8ff"));
        n.setBackground(bg); n.setPadding(dp(8),dp(10),dp(8),dp(16)); n.setElevation(dp(12));
        n.addView(navItem("💬","Chat","chat")); n.addView(navItem("🌐","Browser","browser")); n.addView(navItem("📦","Model","models")); n.addView(navItem("⚡","Skills","skills")); n.addView(navItem("🖥️","Terminal","terminal"));
        n.addView(navItem("🔌","Setup","setup"));
        return n;
    }
    private View navItem(String icon, String label, final String tab) {
        final FrameLayout wrap = new FrameLayout(this);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f); lp.leftMargin=dp(3); lp.rightMargin=dp(3); wrap.setLayoutParams(lp);
        wrap.setTag(tab);
        final View bubble = new View(this);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(dp(52),dp(52), Gravity.CENTER);
        GradientDrawable bbg = new GradientDrawable(); bbg.setShape(GradientDrawable.OVAL); bbg.setColor(Color.parseColor("#66" + String.format("%06X", (ACCENT & 0xFFFFFF)))); bbg.setStroke(dp(1), Color.parseColor("#99dff7ff"));
        bubble.setBackground(bbg); bubble.setAlpha(0f); bubble.setScaleX(0.35f); bubble.setScaleY(0.35f);
        wrap.addView(bubble, blp);
        final LinearLayout inner = new LinearLayout(this); inner.setOrientation(LinearLayout.VERTICAL); inner.setGravity(Gravity.CENTER_HORIZONTAL);
        inner.setPadding(dp(4),dp(10),dp(4),dp(8));
        wrap.addView(inner, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        TextView i=tv(icon,20,TEXT,false); i.setGravity(Gravity.CENTER); inner.addView(i);
        TextView l=tv(label,11,MUTED,false); l.setGravity(Gravity.CENTER); l.setPadding(0,dp(4),0,0); inner.addView(l);
        wrap.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){ animateBubble(wrap,bubble); showTab(tab); }});
        return wrap;
    }
    private void animateBubble(final View wrap, final View bubble) {
        bubble.animate().cancel(); wrap.animate().cancel();
        bubble.setAlpha(0.95f); bubble.setScaleX(0.35f); bubble.setScaleY(0.35f);
        bubble.animate().alpha(0f).scaleX(2.0f).scaleY(2.0f).setDuration(420).start();
        wrap.setScaleX(0.88f); wrap.setScaleY(0.88f);
        wrap.animate().scaleX(1f).scaleY(1f).setDuration(260).start();
    }
    private void refreshNav() {
        for(int i=0;i<navBar.getChildCount();i++){
            View v = navBar.getChildAt(i); boolean a=currentTab.equals(v.getTag());
            if (v instanceof FrameLayout) {
                FrameLayout f = (FrameLayout) v;
                if (f.getChildCount()>1 && f.getChildAt(1) instanceof LinearLayout) {
                    LinearLayout inner = (LinearLayout) f.getChildAt(1);
                    if (inner.getChildCount()>1 && inner.getChildAt(1) instanceof TextView) ((TextView)inner.getChildAt(1)).setTextColor(a?ACCENT:MUTED);
                    if (inner.getChildCount()>0 && inner.getChildAt(0) instanceof TextView) ((TextView)inner.getChildAt(0)).setTextSize(a?22:19);
                    inner.setBackground(round(a?Color.parseColor("#38" + String.format("%06X",(ACCENT & 0xFFFFFF))):Color.TRANSPARENT, dp(16)));
                }
            }
        }
    }

    // ---------------- CHAT (WebView = same UI as website) ----------------
    private void buildChatPanel() {
        chatPanel = new LinearLayout(this); chatPanel.setOrientation(LinearLayout.VERTICAL); chatPanel.setBackgroundColor(BG);
        chatPanel.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        content.addView(chatPanel);
        webView = makeWebView(true);
        webView.setVisibility(View.VISIBLE);
        chatPanel.addView(webView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void renderChat() {
        chatList.removeAllViews();
        if (chatMessages.length() == 0) {
            chatList.addView(heroCard("Halo 👋", "Ini aplikasi Local AI mandiri. Chat, model, browser, skills semua ada di sini.\n\nUntuk jawaban AI, jalankan 1 command di tab Setup (Termux/Linux) lalu balik ke Chat."));
            LinearLayout sug = card(); LinearLayout.LayoutParams lp=lp(0,10,0,0); chatList.addView(sug, lp);
            addMuted(sug, "Contoh: \"Buatkan script backup folder\" • \"Jelaskan kode ini\" • /term pwd");
        }
        for (int i=0;i<chatMessages.length();i++) {
            JSONObject m = chatMessages.optJSONObject(i); if (m==null) continue;
            String role = m.optString("role"); String text = m.optString("content");
            boolean user = "user".equals(role);
            LinearLayout bubble = new LinearLayout(this); bubble.setOrientation(LinearLayout.VERTICAL);
            bubble.setBackground(round(user?Color.parseColor("#1b3d5e"):CARD, dp(18)));
            bubble.setPadding(dp(14),dp(10),dp(14),dp(10));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = dp(8); blp.gravity = user?Gravity.END:Gravity.START; blp.leftMargin = user?dp(40):0; blp.rightMargin = user?0:dp(40);
            chatList.addView(bubble, blp);
            TextView who = tv(user?"Kamu":"Local AI", 11, user?ACCENT:MUTED, true); bubble.addView(who);
            TextView body = tv(text, 14, TEXT, false); body.setLineSpacing(0,1.3f); body.setPadding(0,dp(4),0,0); body.setTextIsSelectable(true); bubble.addView(body);
        }
        chatScroll.post(new Runnable(){@Override public void run(){ chatScroll.fullScroll(View.FOCUS_DOWN); }});
    }

    private void appendMessage(String role, String content) {
        try { JSONObject o=new JSONObject(); o.put("role",role); o.put("content",content); chatMessages.put(o); saveChat(); } catch(Exception ignored) {}
    }
    private void updateLastAssistant(String content) {
        try {
            if (chatMessages.length()>0) {
                JSONObject last = chatMessages.getJSONObject(chatMessages.length()-1);
                if ("assistant".equals(last.optString("role"))) { last.put("content", content); saveChat(); return; }
            }
            appendMessage("assistant", content);
        } catch(Exception ignored) {}
    }

    private void sendMessage() {
        final String text = chatInput.getText().toString().trim();
        if (text.isEmpty() || generating) return;
        chatInput.setText("");
        appendMessage("user", text);
        appendMessage("assistant", "...");
        renderChat();
        generating = true;
        statusDot.setTextColor(Color.parseColor("#fbbf24")); statusText.setText("AI sedang berpikir...");
        new Thread(new Runnable(){ @Override public void run(){ callEngine(text); } }).start();
    }

    private void callEngine(final String userText) {
        final String engine = getEngineUrl();
        StringBuilder out = new StringBuilder();
        try {
            JSONArray msgs = new JSONArray();
            // include recent messages (simple, capped)
            int start = Math.max(0, chatMessages.length() - 12);
            for (int i=start;i<chatMessages.length()-1;i++) { // exclude placeholder assistant
                JSONObject m = chatMessages.optJSONObject(i); if(m==null) continue;
                String r=m.optString("role"), c=m.optString("content");
                if(!"user".equals(r) && !"assistant".equals(r)) continue;
                if(c==null||c.trim().isEmpty()||"...".equals(c)) continue;
                JSONObject mm=new JSONObject(); mm.put("role",r); mm.put("content",c); msgs.put(mm);
            }
            // ensure last is user
            if (msgs.length()==0 || !"user".equals(msgs.getJSONObject(msgs.length()-1).optString("role"))) {
                JSONObject mm=new JSONObject(); mm.put("role","user"); mm.put("content",userText); msgs.put(mm);
            }

            JSONObject body = new JSONObject();
            body.put("model", "local-model");
            body.put("stream", true);
            body.put("messages", msgs);
            body.put("temperature", 0.7);

            URL url = new URL(engine + "/v1/chat/completions");
            HttpURLConnection c = (HttpURLConnection) url.openConnection();
            c.setConnectTimeout(10000); c.setReadTimeout(120000);
            c.setRequestMethod("POST"); c.setRequestProperty("Content-Type", "application/json");
            c.setDoOutput(true);
            OutputStream os = c.getOutputStream(); os.write(body.toString().getBytes("UTF-8")); os.close();
            int code = c.getResponseCode();
            InputStream is = (code>=200&&code<400)?c.getInputStream():c.getErrorStream();
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("data: ")) {
                    String data = line.substring(6).trim();
                    if ("[DONE]".equals(data)) break;
                    try {
                        JSONObject j = new JSONObject(data);
                        JSONArray choices = j.optJSONArray("choices");
                        if (choices!=null && choices.length()>0) {
                            JSONObject delta = choices.getJSONObject(0).optJSONObject("delta");
                            if (delta!=null) {
                                String chunk = delta.optString("content", "");
                                if (!chunk.isEmpty()) {
                                    out.append(chunk);
                                    final String snap = out.toString();
                                    runOnUiThread(new Runnable(){@Override public void run(){ updateLastAssistant(snap); renderChat(); }});
                                }
                            }
                        }
                    } catch(Exception ignored) {}
                } else if (line.trim().startsWith("{") && out.length()==0) {
                    // maybe non-stream json error
                    try { JSONObject j=new JSONObject(line.trim()); if(j.has("error")) { out.append("Error: ").append(j.optJSONObject("error").optString("message", line.trim())); } } catch(Exception ignored) {}
                }
            }
            br.close();
            if (out.length()==0) out.append("(Tidak ada respons. Pastikan engine sudah jalan di tab Setup.)");
            final String finalText = out.toString();
            runOnUiThread(new Runnable(){@Override public void run(){
                updateLastAssistant(finalText); renderChat();
                generating=false; statusDot.setTextColor(Color.parseColor("#4ade80")); statusText.setText("Siap");
            }});
        } catch (final Exception e) {
            runOnUiThread(new Runnable(){@Override public void run(){
                updateLastAssistant("Gagal terhubung ke engine.\n\nPastikan kamu sudah jalankan 1 command di tab Setup (Termux/Linux).\n\nDetail: " + e.getMessage());
                renderChat(); generating=false; statusDot.setTextColor(DANGER); statusText.setText("Engine belum terhubung");
            }});
        }
    }

    // ---------------- BROWSER ----------------
    private void buildBrowserPanel() {
        browserView = new WebView(this); browserView.setBackgroundColor(BG);
        browserView.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        content.addView(browserView);
        WebSettings s = browserView.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setLoadWithOverviewMode(true); s.setUseWideViewPort(true);
        s.setSupportZoom(true); s.setBuiltInZoomControls(true); s.setDisplayZoomControls(false);
        String ua=s.getUserAgentString(); if(ua==null) ua="LocalAI"; s.setUserAgentString(ua+" LocalAI-APK/2.0");
        browserView.setWebViewClient(new WebViewClient());
        browserView.setWebChromeClient(new WebChromeClient(){ @Override public boolean onConsoleMessage(ConsoleMessage cm){ return true; } });
    }


    private WebView makeWebView(final boolean mainChat) {
        WebView wv = new WebView(this);
        wv.setBackgroundColor(BG);
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        String ua = s.getUserAgentString(); if (ua==null) ua="LocalAI"; s.setUserAgentString(ua+" LocalAI-APK/2.1");
        wv.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                if (mainChat) { statusDot.setTextColor(Color.parseColor("#4ade80")); statusText.setText("Terhubung • " + url); }
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, android.webkit.WebResourceError error) {
                if (mainChat && request != null && request.isForMainFrame()) { showConnectError("Server belum jalan di " + getEngineUrl()); }
            }
        });
        wv.setWebChromeClient(new WebChromeClient(){ @Override public boolean onConsoleMessage(ConsoleMessage cm){ return true; } });
        return wv;
    }
    // ---------------- MODELS ----------------
    private void renderInstalledModels(LinearLayout box){
        box.removeAllViews();
        java.io.File dir = getExternalFilesDir("models");
        java.io.File[] files = dir!=null?dir.listFiles():null;
        LinearLayout c = card(); box.addView(c);
        c.addView(tv("Model terinstall di app",15,TEXT,true));
        if(files==null || files.length==0){ TextView t=tv("Belum ada model. Download di bawah.",12,MUTED,false); t.setPadding(0,dp(6),0,0); c.addView(t); }
        else {
            for(final java.io.File f: files){
                if(f.getName().endsWith(".gguf")){
                    TextView t=tv("✓ "+f.getName()+" ("+(f.length()/1024/1024)+" MB)",12,ACCENT,false); t.setPadding(0,dp(6),0,0); c.addView(t);
                }
            }
        }
    }
    private void buildModelsPanel() {
        modelsPanel = panel();
        ScrollView sv = scroll(modelsPanel); final LinearLayout p = inner(sv);
        p.addView(heroCard("Model Manager", "Install model langsung di dalam APK (tanpa Termux). Download internal + progress + tersimpan di app."));
        installedModelsBox = new LinearLayout(this); installedModelsBox.setOrientation(LinearLayout.VERTICAL); p.addView(installedModelsBox, lp(0,10,0,0));
        renderInstalledModels(installedModelsBox);
        p.addView(btn("Refresh daftar model", false, new Runnable(){@Override public void run(){ renderInstalledModels(installedModelsBox); toast("Diperbarui"); }}), lp(0,10,0,0));
        for (int i=0;i<MODELS.length;i++) {
            final String[] m=MODELS[i]; LinearLayout card=card(); p.addView(card, lp(0,10,0,0));
            card.addView(tv(m[0],15,TEXT,true));
            TextView meta=tv(m[2]+"\n"+m[1],12,MUTED,false); meta.setPadding(0,dp(6),0,dp(10)); meta.setLineSpacing(0,1.25f); card.addView(meta);
            LinearLayout r=row(card);
            r.addView(btn("Install di APK", true, new Runnable(){@Override public void run(){ downloadModel(m[1],m[3]); renderInstalledModels(installedModelsBox); }}), rowLp(1f,0));
            r.addView(btn("Copy wget", false, new Runnable(){@Override public void run(){ copyText(wgetCmd(m[1],m[3])); }}), rowLp(1f,8));
        }
        addSection(p,"Model sudah di APK (tanpa Termux)");
        addMuted(p,"Install/download model 100% di dalam APK. Termux/Linux hanya dipakai untuk menjalankan engine/terminal AI (opsional koneksi), bukan untuk install model.");
        final String auto = "curl -fsSL https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/termux-engine.sh | bash";
        p.addView(codeBox(auto), lp(0,8,0,0));
        p.addView(btn("Copy command engine (opsional, Termux)", false, new Runnable(){@Override public void run(){ copyText(auto); }}), lp(0,8,0,0));
    }

    // ---------------- SKILLS ----------------
    private void buildSkillsPanel() {
        skillsPanel = panel(); ScrollView sv=scroll(skillsPanel); final LinearLayout p=inner(sv);
        p.addView(heroCard("Skills & Agent", "Skill tersimpan di aplikasi. Prompt skill dipakai saat chat. Agent terminal jalan via command di Termux/Linux."));
        addSection(p, "Skill bawaan");
        for(String b: new String[]{"/term <command> (di terminal Termux)", "Mode coding", "Mode rangkum", "Mode translate"}) p.addView(chipText(b), lp(0,8,0,0));
        addSection(p, "Skill custom");
        final LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); p.addView(list);
        final EditText name=input("","nama-skill"); p.addView(name, lp(0,10,0,0));
        final EditText prompt=input("","instruksi skill..."); prompt.setSingleLine(false); prompt.setMinLines(3); prompt.setGravity(Gravity.TOP); p.addView(prompt, lp(0,8,0,0));
        p.addView(btn("Simpan Skill", true, new Runnable(){@Override public void run(){ saveSkill(name.getText().toString(), prompt.getText().toString()); name.setText(""); prompt.setText(""); renderSkills(list); }}), lp(0,8,0,0));
        renderSkills(list);
    }
    private void renderSkills(LinearLayout list){ list.removeAllViews(); try{ JSONArray arr=loadSkills(); if(arr.length()==0){ addMuted(list,"Belum ada skill custom."); return;} for(int i=0;i<arr.length();i++){ final int idx=i; JSONObject o=arr.getJSONObject(i); LinearLayout c=card(); list.addView(c,lp(0,8,0,0)); c.addView(tv("/"+o.optString("name"),14,TEXT,true)); TextView d=tv(o.optString("prompt"),12,MUTED,false); d.setPadding(0,dp(4),0,dp(6)); c.addView(d); TextView del=tv("Hapus",12,DANGER,true); del.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){ deleteSkill(idx); renderSkills(list); }}); c.addView(del);} }catch(Exception e){ addMuted(list,"Gagal memuat skill."); } }
    private JSONArray loadSkills(){ try{return new JSONArray(prefs.getString(KEY_SKILLS,"[]"));}catch(Exception e){return new JSONArray();} }
    private void saveSkill(String name,String prompt){ name=name.trim().toLowerCase().replaceAll("[^a-z0-9_-]","" ); prompt=prompt.trim(); if(name.isEmpty()||prompt.isEmpty()){ toast("Nama & prompt wajib"); return;} try{ JSONArray arr=loadSkills(); JSONObject o=new JSONObject(); o.put("name",name); o.put("prompt",prompt); arr.put(o); prefs.edit().putString(KEY_SKILLS,arr.toString()).apply(); toast("Skill disimpan"); }catch(Exception e){ toast("Gagal simpan"); } }
    private void deleteSkill(int idx){ try{ JSONArray arr=loadSkills(); JSONArray out=new JSONArray(); for(int i=0;i<arr.length();i++) if(i!=idx) out.put(arr.get(i)); prefs.edit().putString(KEY_SKILLS,out.toString()).apply(); }catch(Exception ignored){} }

    // ---------------- SETUP ----------------
    private void setThemeMode(String mode){ prefs.edit().putString(KEY_THEME, mode).apply(); recreate(); }

    private void buildTerminalPanel() {
        terminalPanel = panel(); ScrollView sv = scroll(terminalPanel); final LinearLayout p = inner(sv);
        p.addView(heroCard("Terminal AI & Connect", "Hubungkan ke terminal AI (Termux/Linux/Debian). Jalankan command di server lokal, atau copy script koneksi."));

        addSection(p, "Connect Script (1 command)");
        final String connect = "curl -fsSL https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/connect-ai.sh | bash";
        p.addView(codeBox(connect), lp(0,8,0,0));
        LinearLayout r0=row(p);
        r0.addView(btn("Copy connect", true, new Runnable(){@Override public void run(){ copyText(connect); }}), rowLp(1f,0));
        r0.addView(btn("Open Termux", false, new Runnable(){@Override public void run(){ copyText(connect); openTermux(); }}), rowLp(1f,8));

        addSection(p, "Debian Terminal (Termux proot)");
        final String deb = "curl -fsSL https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/debian-terminal-setup.sh | bash";
        addMuted(p, "Buat terminal Linux Debian khusus (proot-distro) di Termux, lalu connect ke Local AI.");
        p.addView(codeBox(deb), lp(0,8,0,0));
        p.addView(btn("Copy Debian setup", false, new Runnable(){@Override public void run(){ copyText(deb); }}), lp(0,8,0,0));

        addSection(p, "Terminal Console (via server lokal)");
        addMuted(p, "Kirim command ke server Local AI (/api/terminal). Berguna saat engine/server sudah jalan.");
        terminalOutput = tv("Output terminal akan muncul di sini...\n", 12, Color.parseColor("#d9f2ff"), false);
        terminalOutput.setTypeface(Typeface.MONOSPACE);
        terminalOutput.setBackground(round(Color.parseColor("#091827"), dp(14)));
        terminalOutput.setPadding(dp(14),dp(12),dp(14),dp(12));
        terminalOutput.setTextIsSelectable(true);
        p.addView(terminalOutput, lp(0,8,0,0));
        terminalInput = input("", "contoh: ls -la / pwd / uname -a");
        p.addView(terminalInput, lp(0,8,0,0));
        LinearLayout r1=row(p);
        r1.addView(btn("Run", true, new Runnable(){@Override public void run(){ runTerminalCommand(); }}), rowLp(1f,0));
        r1.addView(btn("Clear", false, new Runnable(){@Override public void run(){ terminalOutput.setText(""); }}), rowLp(1f,8));

        addSection(p, "Quick command");
        final String[] quicks = new String[]{"pwd","ls -la","uname -a","pkg update -y","git --version","python3 --version"};
        for(final String q: quicks){
            p.addView(smallBtn("$ " + q, new Runnable(){@Override public void run(){ terminalInput.setText(q); runTerminalCommand(); }}), lp(0,6,0,0));
        }
    }

    private void runTerminalCommand() {
        final String cmd = terminalInput!=null?terminalInput.getText().toString().trim():"";
        if (cmd.isEmpty()) return;
        terminalOutput.setText(terminalOutput.getText().toString() + "\n$ " + cmd + "\n...");
        final String base = getEngineUrl();
        new Thread(new Runnable(){ @Override public void run(){
            // 1) Try local server terminal API
            try {
                URL url = new URL(base + "/api/terminal");
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(3000); c.setReadTimeout(15000);
                c.setRequestMethod("POST"); c.setRequestProperty("Content-Type","application/json"); c.setDoOutput(true);
                OutputStream os = c.getOutputStream();
                String body = "{\"command\":" + JSONObject.quote(cmd) + "}";
                os.write(body.getBytes("UTF-8")); os.close();
                int code = c.getResponseCode();
                InputStream is = (code>=200&&code<400)?c.getInputStream():c.getErrorStream();
                ByteArrayOutputStream baos = new ByteArrayOutputStream(); byte[] buf=new byte[2048]; int n;
                if(is!=null){ while((n=is.read(buf))>0){ baos.write(buf,0,n); if(baos.size()>20000) break; } is.close(); }
                String resp = baos.toString("UTF-8");
                String out = resp;
                try { JSONObject j=new JSONObject(resp); out = j.optString("output", j.optString("error", resp)); } catch(Exception ignored){}
                final String fout = out;
                runOnUiThread(new Runnable(){ @Override public void run(){ appendTerminalOut(fout); }});
                return;
            } catch (Exception ignored) {}
            // 2) Fallback: run locally inside APK (Android shell)
            try {
                ProcessBuilder pb = new ProcessBuilder("/system/bin/sh", "-c", cmd);
                pb.redirectErrorStream(true);
                pb.directory(getFilesDir());
                Process pr = pb.start();
                ByteArrayOutputStream baos = new ByteArrayOutputStream(); byte[] buf=new byte[2048]; int n;
                InputStream is = pr.getInputStream();
                while((n=is.read(buf))>0){ baos.write(buf,0,n); if(baos.size()>30000) break; }
                pr.waitFor();
                final String out = baos.toString("UTF-8");
                runOnUiThread(new Runnable(){ @Override public void run(){ appendTerminalOut(out); }});
            } catch (final Exception e) {
                runOnUiThread(new Runnable(){ @Override public void run(){ appendTerminalOut("ERROR: " + e.getMessage()); }});
            }
        }}).start();
    }

    private void appendTerminalOut(String out) {
        String cur = terminalOutput.getText().toString();
        if (cur.endsWith("...\n")) cur = cur.substring(0, cur.length()-4);
        if (out==null||out.trim().isEmpty()) out="(no output)";
        terminalOutput.setText(cur + out + "\n");
    }
    private void buildSetupPanel() {
        setupPanel = panel(); ScrollView sv=scroll(setupPanel); final LinearLayout p=inner(sv);
        p.addView(heroCard("Install & Jalankan (Semua di APK)", "Tanpa Termux. Tanpa terminal eksternal. Install model + install engine langsung di dalam APK, lalu Start."));

        addSection(p, "1) Install Model (langsung di APK)");
        addMuted(p, "Model di-download & disimpan di dalam APK. Tidak lewat Termux.");
        p.addView(btn("Buka Model Manager (Install di APK)", true, new Runnable(){@Override public void run(){ showTab("models"); }}), lp(0,10,0,0));

        addSection(p, "2) Install Engine AI (langsung di APK)");
        addMuted(p, "Download engine llama.cpp (arm64) ke dalam APK. Tanpa Termux.");
        LinearLayout er=row(p);
        er.addView(btn("Install Engine", true, new Runnable(){@Override public void run(){ installEngineInApp(); }}), rowLp(1f,0));
        er.addView(btn("Start Engine", false, new Runnable(){@Override public void run(){ startEngineInApp(); }}), rowLp(1f,8));

        addSection(p, "3) Terminal AI (di dalam APK)");
        addMuted(p, "Terminal bawaan APK (local shell). Tidak perlu Termux.");
        p.addView(btn("Buka Terminal", false, new Runnable(){@Override public void run(){ showTab("terminal"); }}), lp(0,8,0,0));


        final String one = oneCmdTermux();
        p.addView(chipText("Opsi A — Termux (Android, stabil)"), lp(0,8,0,0));
        p.addView(codeBox(one), lp(0,8,0,0));
        LinearLayout r2=row(p);
        r2.addView(btn("Copy (Termux)", true, new Runnable(){@Override public void run(){ copyText(one); }}), rowLp(1f,0));
        r2.addView(btn("Open Termux", false, new Runnable(){@Override public void run(){ copyText(one); openTermux(); }}), rowLp(1f,8));

        final String linux = oneCmdLinux();
        p.addView(chipText("Opsi B — Linux / Debian terminal"), lp(0,12,0,0));
        p.addView(codeBox(linux), lp(0,8,0,0));
        p.addView(btn("Copy (Linux)", false, new Runnable(){@Override public void run(){ copyText(linux); }}), lp(0,8,0,0));

        final String deb = "curl -fsSL https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/debian-terminal-setup.sh | bash";
        p.addView(chipText("Opsi C — Debian Terminal (proot di Termux)"), lp(0,12,0,0));
        p.addView(codeBox(deb), lp(0,8,0,0));
        p.addView(btn("Copy (Debian terminal)", false, new Runnable(){@Override public void run(){ copyText(deb); }}), lp(0,8,0,0));

        addSection(p, "Koneksi Server / Engine URL");
        engineInput = input(getEngineUrl(), "http://127.0.0.1:3333"); p.addView(engineInput, lp(0,8,0,0));
        LinearLayout rr=row(p);
        rr.addView(btn("Simpan & Tes", true, new Runnable(){@Override public void run(){ saveEngineUrl(); testConnection(true); }}), rowLp(1f,0));
        rr.addView(btn("Buka Chat", false, new Runnable(){@Override public void run(){ saveEngineUrl(); showTab("chat"); }}), rowLp(1f,8));

        addSection(p, "Tampilan / Theme");
        LinearLayout tr = row(p);
        tr.addView(btn("Liquid Glass", true, new Runnable(){@Override public void run(){ setThemeMode("liquid"); }}), rowLp(1f,0));
        tr.addView(btn("AMOLED", false, new Runnable(){@Override public void run(){ setThemeMode("amoled"); }}), rowLp(1f,8));
        tr.addView(btn("Light", false, new Runnable(){@Override public void run(){ setThemeMode("light"); }}), rowLp(1f,8));

        addSection(p, "Aksi");
        p.addView(btn("Buka Terminal", false, new Runnable(){@Override public void run(){ showTab("terminal"); }}), lp(0,8,0,0));
    }

    private String oneCmdTermux() {
        return "curl -fsSL https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/termux-engine.sh | bash";
    }
    private String oneCmdLinux() {
        return "curl -fsSL https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/linux-engine.sh | bash";
    }

    // ---------------- helpers ----------------
    private void showTab(String tab) {
        currentTab = tab;
        chatPanel.setVisibility(tab.equals("chat")?View.VISIBLE:View.GONE);
        browserView.setVisibility(tab.equals("browser")?View.VISIBLE:View.GONE);
        modelsPanel.setVisibility(tab.equals("models")?View.VISIBLE:View.GONE);
        skillsPanel.setVisibility(tab.equals("skills")?View.VISIBLE:View.GONE);
        terminalPanel.setVisibility(tab.equals("terminal")?View.VISIBLE:View.GONE);
        setupPanel.setVisibility(tab.equals("setup")?View.VISIBLE:View.GONE);
        refreshNav();
        if(tab.equals("chat")) { titleText.setText("Local AI"); if(webView.getUrl()==null) webView.loadUrl(getEngineUrl()); statusText.setText("Tampilan website (sama)"); }
        if(tab.equals("browser")) { titleText.setText("Browser"); if(browserView.getUrl()==null) browserView.loadUrl("https://duckduckgo.com/"); statusText.setText("Browser in-app"); }
        if(tab.equals("models")) { titleText.setText("Models"); statusText.setText("Download model GGUF"); }
        if(tab.equals("skills")) { titleText.setText("Skills"); statusText.setText("Skill tersimpan di app"); }
        if(tab.equals("terminal")) { titleText.setText("Terminal"); statusText.setText("Terminal AI / koneksi"); }
        if(tab.equals("setup")) { titleText.setText("Setup"); statusText.setText("1 command curl/wget"); }
    }

    private void testConnection(final boolean toastResult) {
        final String engine = getEngineUrl();
        new Thread(new Runnable(){ @Override public void run(){
            try {
                URL u = new URL(engine + "/v1/models");
                HttpURLConnection c = (HttpURLConnection) u.openConnection(); c.setConnectTimeout(4000); c.setReadTimeout(4000);
                final int code = c.getResponseCode();
                runOnUiThread(new Runnable(){ @Override public void run(){
                    boolean ok = code>=200 && code<400;
                    statusDot.setTextColor(ok?Color.parseColor("#4ade80"):DANGER);
                    statusText.setText(ok?"Engine terhubung ✓":"Engine belum jalan");
                    if(toastResult) toast(ok?"Engine OK":"Engine belum jalan. Jalankan 1 command di Setup.");
                }});
            } catch (Exception e) {
                runOnUiThread(new Runnable(){ @Override public void run(){ statusDot.setTextColor(DANGER); statusText.setText("Engine offline"); if(toastResult) toast("Engine offline. Jalankan 1 command di Setup."); }});
            }
        }}).start();
    }

    private void downloadModel(final String fileName, final String urlStr) {
        final java.io.File dir = getExternalFilesDir("models");
        if (dir == null) { toast("Storage tidak tersedia"); return; }
        if (!dir.exists()) dir.mkdirs();
        final java.io.File out = new java.io.File(dir, fileName);
        if (out.exists() && out.length() > 1024*1024) {
            new AlertDialog.Builder(this).setTitle("Model sudah ada")
                .setMessage("Model sudah terinstall di app:\n" + out.getAbsolutePath() + "\n\nUkuran: " + (out.length()/1024/1024) + " MB")
                .setPositiveButton("OK", null)
                .setNeutralButton("Hapus", (d,w)->{ out.delete(); toast("Model dihapus"); })
                .show();
            return;
        }
        final android.app.ProgressDialog pd = new android.app.ProgressDialog(this);
        pd.setTitle("Install model di app");
        pd.setMessage("Mengunduh " + fileName + " ...");
        pd.setProgressStyle(android.app.ProgressDialog.STYLE_HORIZONTAL);
        pd.setMax(100); pd.setProgress(0);
        pd.setCancelable(false);
        pd.setButton(AlertDialog.BUTTON_NEGATIVE, "Batal", (d,w)->{ /* cancel handled by flag */ });
        pd.show();
        final boolean[] cancelled = {false};
        pd.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v->{ cancelled[0]=true; pd.dismiss(); toast("Download dibatalkan"); });
        new Thread(new Runnable(){ @Override public void run(){
            HttpURLConnection c = null; InputStream in=null; java.io.FileOutputStream fos=null;
            try {
                URL url = new URL(urlStr); c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(15000); c.setReadTimeout(30000); c.setInstanceFollowRedirects(true);
                long existing = out.exists()?out.length():0;
                if (existing>0) c.setRequestProperty("Range","bytes="+existing+"-");
                int code = c.getResponseCode();
                boolean append = (code==206 && existing>0);
                long total = c.getContentLength(); if (append && total>0) total += existing;
                in = c.getInputStream(); fos = new java.io.FileOutputStream(out, append);
                byte[] buf = new byte[8192]; int n; long done = append?existing:0; long last=System.currentTimeMillis();
                while((n=in.read(buf))>0){ if(cancelled[0]) break; fos.write(buf,0,n); done+=n; long now=System.currentTimeMillis();
                    if(now-last>500){ last=now; final long fd=done, ft=total; runOnUiThread(new Runnable(){@Override public void run(){ if(ft>0){ pd.setProgress((int)(fd*100/ft)); pd.setMessage("Mengunduh " + fileName + "\n" + (fd/1024/1024)+" MB / "+(ft/1024/1024)+" MB"); } else { pd.setIndeterminate(true); pd.setMessage("Mengunduh " + fileName + "\n" + (fd/1024/1024)+" MB"); } }}); }
                }
                fos.close(); fos=null; in.close(); in=null;
                final boolean ok=!cancelled[0] && out.exists() && out.length()>1024*1024;
                runOnUiThread(new Runnable(){@Override public void run(){
                    pd.dismiss();
                    if(ok){ toast("Model terinstall di app ✓"); if(installedModelsBox!=null) renderInstalledModels(installedModelsBox); showInstalledModel(out); }
                    else if(!cancelled[0]) toast("Download gagal / tidak lengkap");
                }});
            } catch (final Exception e) {
                try{ if(fos!=null) fos.close(); }catch(Exception ignored){}
                runOnUiThread(new Runnable(){@Override public void run(){ pd.dismiss(); toast("Gagal: "+e.getMessage()); }});
            } finally { try{ if(in!=null) in.close(); }catch(Exception ignored){} if(c!=null) c.disconnect(); }
        }}).start();
    }

    private void showInstalledModel(final java.io.File out) {
        final String path = out.getAbsolutePath();
        final String cmd = "curl -fsSL https://raw.githubusercontent.com/dhx333666/uncensored-ai-web-ui/main/android-app/termux-engine.sh | bash";
        new AlertDialog.Builder(this).setTitle("Model terinstall ✓")
            .setMessage("Model tersimpan di dalam APK:\n" + path + "\n\nUkuran: " + (out.length()/1024/1024) + " MB\n\nUntuk mulai chat AI, jalankan 1 command (otomatis pakai model ini):")
            .setPositiveButton("Copy 1 command", (d,w)->copyText(cmd))
            .setNeutralButton("OK", null)
            .show();
    }


    private void installEngineInApp() {
        final java.io.File dir = new java.io.File(getFilesDir(), "engine");
        if (!dir.exists()) dir.mkdirs();
        final java.io.File bin = new java.io.File(dir, "llama-server");
        if (bin.exists() && bin.length() > 100000) {
            toast("Engine sudah terinstall di APK");
            startEngineInApp();
            return;
        }
        final String urlStr = "https://github.com/ggml-org/llama.cpp/releases/download/b13852/llama-b13852-bin-android-arm64.tar.gz";
        final android.app.ProgressDialog pd = new android.app.ProgressDialog(this);
        pd.setTitle("Install Engine AI (di APK)");
        pd.setMessage("Mengunduh engine llama.cpp...");
        pd.setProgressStyle(android.app.ProgressDialog.STYLE_HORIZONTAL);
        pd.setMax(100); pd.setProgress(0); pd.setCancelable(false);
        pd.show();
        new Thread(new Runnable(){ @Override public void run(){
            HttpURLConnection c=null; InputStream in=null; java.io.FileOutputStream fos=null;
            java.io.File tgz = new java.io.File(dir, "llama.tar.gz");
            try {
                URL url = new URL(urlStr); c=(HttpURLConnection)url.openConnection();
                c.setConnectTimeout(20000); c.setReadTimeout(60000); c.setInstanceFollowRedirects(true);
                int code=c.getResponseCode(); long total=c.getContentLength();
                in=(code>=200&&code<400)?c.getInputStream():c.getErrorStream();
                fos=new java.io.FileOutputStream(tgz);
                byte[] buf=new byte[8192]; int n; long done=0; long last=System.currentTimeMillis();
                while((n=in.read(buf))>0){ fos.write(buf,0,n); done+=n; long now=System.currentTimeMillis();
                    if(now-last>500){ last=now; final long fd=done,ft=total; runOnUiThread(new Runnable(){@Override public void run(){ if(ft>0){ pd.setProgress((int)(fd*100/ft)); pd.setMessage("Download engine: "+(fd/1024/1024)+" / "+(ft/1024/1024)+" MB"); } else { pd.setIndeterminate(true); pd.setMessage("Download engine: "+(fd/1024/1024)+" MB"); } }}); }
                }
                fos.close(); fos=null; in.close(); in=null; c.disconnect(); c=null;
                runOnUiThread(new Runnable(){@Override public void run(){ pd.setIndeterminate(true); pd.setMessage("Mengekstrak engine..."); }});
                // extract using toybox tar
                ProcessBuilder pb = new ProcessBuilder("tar","-xzf", tgz.getAbsolutePath(), "-C", dir.getAbsolutePath());
                try { pb.start().waitFor(); } catch(Exception ex) { pb = new ProcessBuilder("/system/bin/toybox","tar","-xzf", tgz.getAbsolutePath(), "-C", dir.getAbsolutePath()); }
                pb = new ProcessBuilder("sh","-c","(tar -xzf '"+tgz.getAbsolutePath()+"' -C '"+dir.getAbsolutePath()+"' || /system/bin/toybox tar -xzf '"+tgz.getAbsolutePath()+"' -C '"+dir.getAbsolutePath()+"' || busybox tar -xzf '"+tgz.getAbsolutePath()+"' -C '"+dir.getAbsolutePath()+"') 2>&1");
                pb.redirectErrorStream(true);
                Process pr = pb.start();
                ByteArrayOutputStream baos=new ByteArrayOutputStream(); byte[] b2=new byte[1024]; int nn; InputStream is2=pr.getInputStream(); while((nn=is2.read(b2))>0){ if(baos.size()<4000) baos.write(b2,0,nn); }
                pr.waitFor();
                // find extracted llama-server
                java.io.File found = findFile(dir, "llama-server");
                if (found != null && !found.getAbsolutePath().equals(bin.getAbsolutePath())) {
                    // copy bin and libs to engine dir root
                    java.io.File parent = found.getParentFile();
                    if (parent != null) {
                        java.io.File[] libs = parent.listFiles();
                        if (libs != null) {
                            for (java.io.File f: libs) {
                                if (f.isFile()) {
                                    java.io.File dst = new java.io.File(dir, f.getName());
                                    if (!dst.exists()) copyFile(f,dst);
                                    dst.setExecutable(true,false);
                                }
                            }
                        }
                    }
                }
                if (!bin.exists()) {
                    // maybe still nested
                    java.io.File f2 = findFile(dir, "llama-server");
                    if (f2!=null && !f2.equals(bin)) { copyFile(f2,bin); }
                }
                if (bin.exists()) bin.setExecutable(true,false);
                // chmod all so files
                java.io.File[] all = dir.listFiles();
                if(all!=null) for(java.io.File f: all){ if(f.getName().endsWith(".so")||f.getName().startsWith("llama")) f.setExecutable(true,false); }
                tgz.delete();
                final boolean ok = bin.exists() && bin.length()>1000;
                runOnUiThread(new Runnable(){@Override public void run(){
                    pd.dismiss();
                    if(ok){ toast("Engine terinstall di APK ✓"); startEngineInApp(); }
                    else { toast("Gagal ekstrak engine. Coba opsi Termux."); }
                }});
            } catch (final Exception e) {
                try{ if(fos!=null) fos.close(); }catch(Exception ignored){}
                runOnUiThread(new Runnable(){@Override public void run(){ pd.dismiss(); toast("Gagal install engine: "+e.getMessage()); }});
            } finally { try{ if(in!=null) in.close(); }catch(Exception ignored){} if(c!=null) c.disconnect(); }
        }}).start();
    }

    private java.io.File findFile(java.io.File dir, String name) {
        java.io.File[] files = dir.listFiles();
        if (files==null) return null;
        for (java.io.File f: files) {
            if (f.isDirectory()) { java.io.File r=findFile(f,name); if(r!=null) return r; }
            else if (name.equals(f.getName())) return f;
        }
        return null;
    }
    private void copyFile(java.io.File src, java.io.File dst) throws Exception {
        java.io.FileInputStream fis=new java.io.FileInputStream(src);
        java.io.FileOutputStream fos=new java.io.FileOutputStream(dst);
        byte[] buf=new byte[8192]; int n; while((n=fis.read(buf))>0) fos.write(buf,0,n);
        fos.close(); fis.close();
    }

    private Process engineProcess = null;
    private void startEngineInApp() {
        final java.io.File engineDir = new java.io.File(getFilesDir(), "engine");
        final java.io.File bin = new java.io.File(engineDir, "llama-server");
        if (!bin.exists()) { toast("Engine belum diinstall. Tekan Install Engine dulu."); return; }
        java.io.File modelsDir = getExternalFilesDir("models");
        java.io.File model = null;
        if (modelsDir!=null && modelsDir.exists()) {
            java.io.File[] ggufs = modelsDir.listFiles();
            if (ggufs!=null) for(java.io.File f: ggufs) if(f.getName().endsWith(".gguf") && f.length()>1024*1024){ model=f; break; }
        }
        if (model==null) { toast("Model belum diinstall. Install model dulu (tab Model)."); showTab("models"); return; }
        try {
            if (engineProcess!=null) { engineProcess.destroy(); engineProcess=null; }
        } catch(Exception ignored) {}
        final java.io.File mf = model;
        statusText.setText("Menyalakan engine AI...");
        statusDot.setTextColor(Color.parseColor("#fbbf24"));
        new Thread(new Runnable(){ @Override public void run(){
            try {
                ProcessBuilder pb = new ProcessBuilder(bin.getAbsolutePath(), "-m", mf.getAbsolutePath(), "-c", "2048", "--host", "127.0.0.1", "--port", "8080", "-t", "4", "-cb", "-np", "1");
                pb.directory(engineDir);
                pb.redirectErrorStream(true);
                java.util.Map<String,String> env = pb.environment();
                env.put("LD_LIBRARY_PATH", engineDir.getAbsolutePath());
                engineProcess = pb.start();
                // drain logs
                final InputStream is = engineProcess.getInputStream();
                new Thread(new Runnable(){@Override public void run(){ try{ byte[] buf=new byte[1024]; while(is.read(buf)>0){} }catch(Exception ignored){} }}).start();
                // wait for ready
                boolean ready=false;
                for(int i=0;i<30;i++){
                    Thread.sleep(1000);
                    try { URL u=new URL("http://127.0.0.1:8080/health"); HttpURLConnection c=(HttpURLConnection)u.openConnection(); c.setConnectTimeout(1000); c.setReadTimeout(1000); if(c.getResponseCode()==200){ ready=true; break; } } catch(Exception ignored){}
                }
                final boolean ok=ready;
                runOnUiThread(new Runnable(){@Override public void run(){
                    if(ok){ statusDot.setTextColor(Color.parseColor("#4ade80")); statusText.setText("Engine AI aktif ✓ (di dalam APK)"); toast("Engine AI aktif!"); saveEngineLocalAndOpen(); }
                    else { statusDot.setTextColor(DANGER); statusText.setText("Engine mulai tapi belum siap"); toast("Engine belum siap. Cek model/engine."); }
                }});
            } catch (final Exception e) {
                runOnUiThread(new Runnable(){@Override public void run(){ statusDot.setTextColor(DANGER); statusText.setText("Gagal start engine"); toast("Gagal start engine: "+e.getMessage()); }});
            }
        }}).start();
    }

    private void saveEngineLocalAndOpen() {
        prefs.edit().putString(KEY_ENGINE, "http://127.0.0.1:8080").apply();
        if(engineInput!=null) engineInput.setText("http://127.0.0.1:8080");
        showTab("chat");
        loadLocalChatUI();
    }

    private void loadLocalChatUI() {
        // Load same website UI from assets, but point API to local engine
        try {
            java.io.InputStream is = getAssets().open("ChatGPTUI.html");
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf=new byte[4096]; int n; while((n=is.read(buf))>0) baos.write(buf,0,n); is.close();
            String html = baos.toString("UTF-8");
            // inject shim: route /api/chat to local llama-server OpenAI endpoint
            String shim = "<script>(function(){var ORIG='http://127.0.0.1:8080';window.__LOCAL_ENGINE__=ORIG;var _fetch=window.fetch;window.fetch=function(u,o){try{if(typeof u==='string'){if(u.indexOf('/api/chat')===0){u=ORIG+'/v1/chat/completions';o=o||{};try{var b=JSON.parse(o.body||'{}');if(b.messages){var nb={model:'local-model',messages:b.messages,stream:!!b.stream,temperature:b.temperature||0.7};o.body=JSON.stringify(nb);}o.headers=Object.assign({'Content-Type':'application/json'},o.headers||{});}catch(e){}} else if(u.indexOf('/api/health')===0){u=ORIG+'/health';} else if(u.indexOf('/api/models')===0||u.indexOf('/ollama/api/tags')===0){u=ORIG+'/v1/models';} else if(u.charAt(0)==='/'){u=ORIG+u;} } }catch(e){} return _fetch.call(this,u,o);};})();</script>";
            html = html.replace("<head>", "<head>"+shim);
            webView.loadDataWithBaseURL("http://127.0.0.1:8080/", html, "text/html", "UTF-8", null);
        } catch (Exception e) {
            if(webView!=null) webView.loadUrl("http://127.0.0.1:8080");
        }
    }
    private void showConnectError(String msg){ statusDot.setTextColor(DANGER); statusText.setText(msg); toast("Server belum jalan. Buka tab Setup lalu jalankan 1 command."); }
    private void openDownloads(){ try{ startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)); } catch(Exception e){ toast("Buka folder Download manual"); } }
    private void openTermux(){ try{ Intent i=getPackageManager().getLaunchIntentForPackage("com.termux"); if(i!=null){ startActivity(i); return; } } catch(Exception ignored){} try{ startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://f-droid.org/en/packages/com.termux/"))); } catch(Exception e){ toast("Install Termux dari F-Droid"); } }
    private void copyText(String text){ try{ ClipboardManager cm=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE); cm.setPrimaryClip(ClipData.newPlainText("LocalAI",text)); toast("Disalin"); }catch(Exception e){ toast("Gagal copy"); } }
    private void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }
    private String getEngineUrl(){ return prefs.getString(KEY_ENGINE, DEFAULT_ENGINE); }
    private void saveEngineUrl(){ if(engineInput==null) return; String u=engineInput.getText().toString().trim(); if(u.isEmpty()) u=DEFAULT_ENGINE; if(!u.startsWith("http://")&&!u.startsWith("https://")) u="http://"+u; while(u.endsWith("/")) u=u.substring(0,u.length()-1); prefs.edit().putString(KEY_ENGINE,u).apply(); engineInput.setText(u); }
    private void loadChat(){ try{ chatMessages=new JSONArray(prefs.getString(KEY_CHATS,"[]")); }catch(Exception e){ chatMessages=new JSONArray(); } }
    private void saveChat(){ prefs.edit().putString(KEY_CHATS, chatMessages.toString()).apply(); }
    private void clearChat(){ chatMessages=new JSONArray(); saveChat(); renderChat(); toast("Chat dibersihkan"); }

    private String allWgetCmd(){ StringBuilder sb=new StringBuilder("mkdir -p ~/local-ai/models && cd ~/local-ai/models\n"); for(String[] m:MODELS) sb.append("# ").append(m[0]).append("\n").append(wgetCmd(m[1],m[3])).append("\n\n"); return sb.toString(); }
    private String wgetCmd(String file,String url){ return "wget -c --show-progress -O "+file+" \""+url+"\""; }

    // UI primitives
    private LinearLayout panel(){ LinearLayout p=new LinearLayout(this); p.setOrientation(LinearLayout.VERTICAL); p.setBackgroundColor(BG); p.setVisibility(View.GONE); p.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)); content.addView(p); return p; }
    private ScrollView scroll(LinearLayout panel){ ScrollView sv=new ScrollView(this); sv.setFillViewport(true); LinearLayout inner=new LinearLayout(this); inner.setOrientation(LinearLayout.VERTICAL); inner.setPadding(dp(16),dp(14),dp(16),dp(24)); sv.addView(inner); panel.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)); return sv; }
    private LinearLayout inner(ScrollView sv){ return (LinearLayout) sv.getChildAt(0); }
    private LinearLayout card(){ LinearLayout c=new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); GradientDrawable d=round(CARD, dp(20)); d.setStroke(dp(1), STROKE); c.setBackground(d); c.setPadding(dp(16),dp(14),dp(16),dp(14)); return c; }
    private View heroCard(String title,String body){ LinearLayout c=card(); GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.parseColor("#16365a"), Color.parseColor("#10233d"), Color.parseColor("#1a2a4f")}); g.setCornerRadius(dp(24)); g.setStroke(dp(1), STROKE); c.setBackground(g); c.setPadding(dp(20),dp(20),dp(20),dp(20)); c.addView(tv(title,24,TEXT,true)); TextView b=tv(body,13,MUTED,false); b.setLineSpacing(0,1.35f); b.setPadding(0,dp(10),0,0); c.addView(b); TextView badge=tv("● all-in-one • local AI",12,ACCENT,true); badge.setPadding(0,dp(12),0,0); c.addView(badge); return c; }
    private GradientDrawable round(int color,int radius){ GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); d.setStroke(dp(1), STROKE); return d; }
    private TextView tv(String text,int size,int color,boolean bold){ TextView v=new TextView(this); v.setText(text); v.setTextSize(size); v.setTextColor(color); if(bold) v.setTypeface(Typeface.DEFAULT_BOLD); return v; }
    private EditText input(String val,String hint){ EditText e=new EditText(this); e.setText(val); e.setHint(hint); e.setTextColor(TEXT); e.setHintTextColor(Color.parseColor("#7890a8")); e.setBackground(round(CARD2, dp(14))); e.setPadding(dp(14),dp(12),dp(14),dp(12)); e.setSingleLine(true); return e; }
    private View codeBox(String code){ TextView v=tv(code,12,Color.parseColor("#d9f2ff"),false); v.setTypeface(Typeface.MONOSPACE); v.setBackground(round(Color.parseColor("#091827"), dp(14))); v.setPadding(dp(14),dp(12),dp(14),dp(12)); v.setTextIsSelectable(true); return v; }
    private void addSection(LinearLayout p,String t){ TextView v=tv(t,16,TEXT,true); v.setPadding(0,dp(16),0,dp(4)); p.addView(v); }
    private void addMuted(LinearLayout p,String t){ p.addView(tv(t,13,MUTED,false)); }
    private View chipText(String t){ TextView v=tv(t,13,TEXT,false); v.setBackground(round(CARD2, dp(12))); v.setPadding(dp(12),dp(10),dp(12),dp(10)); return v; }
    private View smallBtn(String text, final Runnable action){ TextView b=tv(text,12,MUTED,false); b.setBackground(round(CARD2,dp(10))); b.setPadding(dp(10),dp(8),dp(10),dp(8)); b.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){ action.run(); }}); return b; }
    private View btn(String text, boolean primary, final Runnable action){ TextView b=tv(text,13, primary?Color.parseColor("#042a27"):TEXT, true); b.setGravity(Gravity.CENTER); GradientDrawable g=primary?new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{ACCENT, ACCENT2}):round(CARD2, dp(16)); if(primary){ g.setCornerRadius(dp(16)); g.setStroke(dp(1), Color.parseColor("#8ff0e2")); } b.setBackground(g); b.setPadding(dp(14),dp(13),dp(14),dp(13)); b.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){ action.run(); }}); return b; }
    private LinearLayout row(LinearLayout p){ LinearLayout r=new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); p.addView(r, lp(0,10,0,0)); return r; }
    private LinearLayout.LayoutParams lp(int l,int t,int r,int b){ LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.setMargins(dp(l),dp(t),dp(r),dp(b)); return lp; }
    private LinearLayout.LayoutParams rowLp(float w,int left){ LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w); lp.leftMargin=dp(left); return lp; }
    private int dp(int v){ return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override public void onBackPressed() {
        if ("chat".equals(currentTab)) { super.onBackPressed(); return; }
        if ("browser".equals(currentTab) && browserView!=null && browserView.canGoBack()) { browserView.goBack(); return; }
        showTab("chat");
    }
}
