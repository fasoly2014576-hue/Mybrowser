package com.example.mybrowser;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.*;
import java.util.ArrayList;

public class MainActivity extends Activity {
    private final ArrayList<WebView> tabs = new ArrayList<>();
    private WebView web;
    private FrameLayout container;
    private EditText address;
    private TextView tabsButton;
    private ProgressBar progress;

    private static final String HOME = "https://home.local/";
    private static final String HOME_HTML =
        "<meta name='viewport' content='width=device-width,initial-scale=1'>" +
        "<style>body{margin:0;font-family:sans-serif;text-align:center;padding:14vh 18px;" +
        "background:linear-gradient(#e8f0fe,#fff 55%);min-height:70vh}" +
        "h1{color:#1a73e8;font-size:40px}input{width:100%;box-sizing:border-box;padding:16px 22px;" +
        "font-size:16px;border:0;border-radius:30px;box-shadow:0 4px 16px #0002}" +
        "a{display:inline-block;margin:28px 10px;text-decoration:none;color:#333;font-size:13px}" +
        "b{display:block;width:54px;height:54px;line-height:54px;margin:0 auto 6px;border-radius:18px;" +
        "background:#fff;box-shadow:0 2px 8px #0002;color:#1a73e8;font-size:22px}</style>" +
        "<body dir='rtl'><h1>متصفحي</h1><form action='https://www.google.com/search'>" +
        "<input name='q' placeholder='ابحث في Google'></form>" +
        "<a href='https://www.google.com'><b>G</b>جوجل</a>" +
        "<a href='https://m.youtube.com'><b>▶</b>يوتيوب</a>" +
        "<a href='https://m.facebook.com'><b>f</b>فيسبوك</a>" +
        "<a href='https://ar.wikipedia.org'><b>W</b>ويكيبيديا</a></body>";

    private static final String[] ADS = {
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
        "google-analytics.com", "adnxs.com", "adsrvr.org", "criteo.com", "criteo.net",
        "taboola.com", "outbrain.com", "popads.net", "popcash.net", "propellerads.com",
        "adsterra.com", "exoclick.com", "mgid.com", "amazon-adsystem.com", "pubmatic.com",
        "rubiconproject.com", "openx.net", "scorecardresearch.com", "unityads.unity3d.com"
    };

    private static boolean isAd(String host) {
        if (host == null) return false;
        for (String ad : ADS)
            if (host.equals(ad) || host.endsWith("." + ad)) return true;
        return false;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (getActionBar() != null) getActionBar().hide();
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        root.setFitsSystemWindows(true);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(4), dp(6), dp(4), dp(6));

        TextView home = button("⌂");
        home.setTextColor(0xFF1A73E8);
        home.setOnClickListener(v -> goHome());

        address = new EditText(this);
        address.setSingleLine(true);
        address.setTextSize(15);
        address.setHint("ابحث أو اكتب عنوان URL");
        address.setSelectAllOnFocus(true);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setInputType(EditorInfo.TYPE_CLASS_TEXT | EditorInfo.TYPE_TEXT_VARIATION_URI);
        address.setPadding(dp(16), 0, dp(16), 0);
        address.setBackground(rounded(0xFFE8F0FE, 24));
        address.setOnEditorActionListener((v, action, event) -> {
            open(address.getText().toString().trim());
            return true;
        });

        tabsButton = button("1");
        tabsButton.setTextSize(13);
        GradientDrawable box = rounded(Color.WHITE, 5);
        box.setStroke(dp(2), 0xFF444444);
        tabsButton.setBackground(box);
        tabsButton.setOnClickListener(v -> showTabs());

        TextView menu = button("⋮");
        menu.setOnClickListener(this::showMenu);

        bar.addView(home, new LinearLayout.LayoutParams(dp(42), dp(44)));
        bar.addView(address, new LinearLayout.LayoutParams(0, dp(44), 1));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(dp(24), dp(24));
        tp.setMargins(dp(10), 0, dp(4), 0);
        bar.addView(tabsButton, tp);
        bar.addView(menu, new LinearLayout.LayoutParams(dp(40), dp(44)));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        container = new FrameLayout(this);

        root.addView(bar);
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(3)));
        root.addView(container, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        newTab();
    }

    private void newTab() {
        WebView w = new WebView(this);
        w.getSettings().setJavaScriptEnabled(true);
        w.getSettings().setDomStorageEnabled(true);
        w.getSettings().setBuiltInZoomControls(true);
        w.getSettings().setDisplayZoomControls(false);
        w.getSettings().setAllowFileAccess(false);
        w.getSettings().setAllowContentAccess(false);
        w.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (android.os.Build.VERSION.SDK_INT >= 26) w.getSettings().setSafeBrowsingEnabled(true);
        w.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                if (!r.isForMainFrame() && isAd(r.getUrl().getHost()))
                    return new WebResourceResponse("text/plain", "UTF-8",
                        new java.io.ByteArrayInputStream(new byte[0]));
                return null;
            }
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String scheme = r.getUrl().getScheme();
                boolean web = "http".equals(scheme) || "https".equals(scheme);
                return !web || isAd(r.getUrl().getHost());
            }
            @Override
            public void onPageStarted(WebView v, String url, Bitmap icon) {
                if (v == web) showUrl(url);
            }
            @Override
            public void doUpdateVisitedHistory(WebView v, String url, boolean reload) {
                if (v == web) showUrl(url);
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                if (v != web) return;
                progress.setProgress(p);
                progress.setVisibility(p < 100 ? View.VISIBLE : View.INVISIBLE);
            }
        });
        tabs.add(w);
        switchTo(w);
        goHome();
    }

    private void switchTo(WebView w) {
        web = w;
        container.removeAllViews();
        container.addView(w);
        tabsButton.setText(String.valueOf(tabs.size()));
        progress.setVisibility(View.INVISIBLE);
        showUrl(w.getUrl());
    }

    private void showUrl(String url) {
        address.setText(url == null || url.startsWith(HOME) ? "" : url);
    }

    private void goHome() {
        web.loadDataWithBaseURL(HOME, HOME_HTML, "text/html", "UTF-8", HOME);
    }

    private void open(String text) {
        if (text.isEmpty()) return;
        String url;
        if (text.startsWith("http://")) url = "https://" + text.substring(7);
        else if (text.startsWith("https://")) url = text;
        else if (text.contains(".") && !text.contains(" ")) url = "https://" + text;
        else url = "https://www.google.com/search?q=" + Uri.encode(text);
        web.loadUrl(url);
        address.clearFocus();
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
            .hideSoftInputFromWindow(address.getWindowToken(), 0);
    }

    private void showTabs() {
        String[] names = new String[tabs.size()];
        for (int i = 0; i < names.length; i++) {
            String t = tabs.get(i).getTitle();
            names[i] = t == null || t.isEmpty() || t.startsWith(HOME) ? "علامة تبويب جديدة" : t;
        }
        new AlertDialog.Builder(this)
            .setTitle("علامات التبويب")
            .setItems(names, (d, i) -> switchTo(tabs.get(i)))
            .setPositiveButton("+ تبويب جديد", (d, i) -> newTab())
            .setNegativeButton("إغلاق الحالي", (d, i) -> closeTab())
            .show();
    }

    private void closeTab() {
        WebView old = web;
        tabs.remove(old);
        container.removeAllViews();
        old.destroy();
        if (tabs.isEmpty()) newTab();
        else switchTo(tabs.get(tabs.size() - 1));
    }

    private void showMenu(View anchor) {
        PopupMenu m = new PopupMenu(this, anchor);
        String[] items = {"تبويب جديد", "تحديث", "للأمام"};
        for (int i = 0; i < items.length; i++) m.getMenu().add(0, i, i, items[i]);
        m.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 0) newTab();
            else if (item.getItemId() == 1) web.reload();
            else if (web.canGoForward()) web.goForward();
            return true;
        });
        m.show();
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else if (tabs.size() > 1) closeTab();
        else super.onBackPressed();
    }

    private TextView button(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(22);
        t.setTextColor(0xFF444444);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
