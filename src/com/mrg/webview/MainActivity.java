package com.mrg.webview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.ValueCallback;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/**
 * WebView sederhana: bilah alamat + tombol kembali/muat ulang + WebView.
 * Ganti HOME_URL di bawah kalau mau halaman awal lain.
 */
public class MainActivity extends Activity {

    private static final String HOME_URL = "https://www.google.com";

    private static final String[] UA_LABELS = {
            "Bawaan HP (Android)",
            "Desktop (Chrome Windows)",
            "iPhone (Safari)",
            "Kustom\u2026"
    };
    private static final String UA_DESKTOP =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    private static final String UA_IPHONE =
            "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) "
                    + "AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 "
                    + "Mobile/15E148 Safari/604.1";

    private WebView webView;
    private EditText urlBar;
    private ProgressBar progress;
    private Button backBtn;
    private boolean clearHistoryOnFinish;
    private ValueCallback<Uri[]> filePathCallback;
    private static final int FILE_CHOOSER_REQUEST = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        // --- Bilah atas: [‹] [alamat........] [⟳] ---
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Color.parseColor("#1565C0"));
        int pad = dp(8);
        bar.setPadding(pad, pad, pad, pad);

        backBtn = navButton("‹");
        backBtn.setOnClickListener(v -> {
            if (webView.canGoBack()) webView.goBack();
        });

        Button homeBtn = navButton("\u2302");
        homeBtn.setContentDescription("Halaman awal");
        homeBtn.setOnClickListener(v -> webView.loadUrl(homeUrl()));
        homeBtn.setOnLongClickListener(v -> {
            String current = webView.getUrl();
            if (current != null && (current.startsWith("http://") || current.startsWith("https://"))) {
                getSharedPreferences("webview", MODE_PRIVATE).edit()
                        .putString("home_url", current).apply();
                Toast.makeText(this, "Halaman ini jadi halaman awal", Toast.LENGTH_SHORT).show();
            }
            return true;
        });

        urlBar = new EditText(this);
        urlBar.setSingleLine(true);
        urlBar.setTextSize(15);
        urlBar.setTextColor(Color.parseColor("#212121"));
        urlBar.setHint("Ketik alamat atau kata pencarian");
        urlBar.setImeOptions(EditorInfo.IME_ACTION_GO);
        urlBar.setSelectAllOnFocus(true);
        urlBar.setBackgroundColor(Color.WHITE);
        urlBar.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams urlLp =
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        urlLp.setMargins(dp(6), 0, dp(6), 0);
        urlBar.setLayoutParams(urlLp);
        urlBar.setOnEditorActionListener((v, actionId, event) -> {
            boolean enter = event != null
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_GO || enter) {
                loadFromBar();
                return true;
            }
            return false;
        });

        Button reloadBtn = navButton("⟳");
        reloadBtn.setOnClickListener(v -> webView.reload());

        ImageButton clearBtn = new ImageButton(this);
        clearBtn.setImageResource(R.drawable.ic_trash);
        clearBtn.setBackgroundColor(Color.TRANSPARENT);
        clearBtn.setContentDescription("Hapus data website");
        clearBtn.setPadding(dp(10), dp(10), dp(10), dp(10));
        clearBtn.setOnClickListener(v -> confirmClearData());

        Button uaBtn = navButton("\u22ee");
        uaBtn.setContentDescription("User Agent");
        uaBtn.setOnClickListener(v -> showUserAgentDialog());

        bar.addView(backBtn);
        bar.addView(homeBtn);
        bar.addView(urlBar);
        bar.addView(reloadBtn);
        bar.addView(clearBtn);
        bar.addView(uaBtn);
        root.addView(bar);

        // --- Garis progres ---
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(View.GONE);
        root.addView(progress, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(3)));

        // --- WebView ---
        webView = new WebView(this);
        root.addView(webView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        applyUserAgent();
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    return false; // buka di dalam WebView
                }
                // Skema lain (tel:, mailto:, whatsapp:, intent:, dll) -> aplikasi luar
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this,
                            "Tidak ada aplikasi untuk membuka tautan ini",
                            Toast.LENGTH_SHORT).show();
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (!urlBar.hasFocus()) urlBar.setText(url);
                if (clearHistoryOnFinish) {
                    clearHistoryOnFinish = false;
                    view.clearHistory();
                }
                updateBackBtn();
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request,
                                        WebResourceError error) {
                if (request.isForMainFrame()) {
                    Toast.makeText(MainActivity.this,
                            "Gagal memuat halaman. Periksa koneksi internet.",
                            Toast.LENGTH_LONG).show();
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progress.setProgress(newProgress);
                progress.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
            }

            @Override
            public boolean onShowFileChooser(WebView view,
                    ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (filePathCallback != null) filePathCallback.onReceiveValue(null);
                filePathCallback = callback;
                try {
                    startActivityForResult(params.createIntent(), FILE_CHOOSER_REQUEST);
                } catch (Exception e) {
                    filePathCallback = null;
                    return false;
                }
                return true;
            }
        });

        // Unduhan diteruskan ke browser bawaan
        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception ignored) {
            }
        });

        setContentView(root);

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            urlBar.setText(homeUrl());
            webView.loadUrl(homeUrl());
        }
        updateBackBtn();
    }

    private Button navButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(22);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setMinWidth(dp(44));
        b.setMinimumWidth(dp(44));
        b.setPadding(0, 0, 0, 0);
        return b;
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("webview", MODE_PRIVATE);
    }

    private void applyUserAgent() {
        int mode = prefs().getInt("ua_mode", 0);
        String ua;
        switch (mode) {
            case 1:
                ua = UA_DESKTOP;
                break;
            case 2:
                ua = UA_IPHONE;
                break;
            case 3:
                ua = prefs().getString("ua_custom", "");
                if (ua == null || ua.trim().isEmpty()) ua = null;
                break;
            default:
                ua = null; // null = user agent bawaan HP
        }
        webView.getSettings().setUserAgentString(ua);
    }

    private void showUserAgentDialog() {
        int current = prefs().getInt("ua_mode", 0);
        new AlertDialog.Builder(this)
                .setTitle("User Agent")
                .setSingleChoiceItems(UA_LABELS, current, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == 3) {
                        showCustomUserAgentDialog();
                    } else {
                        setUserAgentMode(which);
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void showCustomUserAgentDialog() {
        EditText input = new EditText(this);
        input.setHint("Tempel user agent di sini");
        String saved = prefs().getString("ua_custom", "");
        input.setText(saved == null || saved.isEmpty()
                ? webView.getSettings().getUserAgentString() : saved);
        input.setSelectAllOnFocus(true);
        int pad = dp(16);
        input.setPadding(pad, dp(12), pad, dp(12));
        new AlertDialog.Builder(this)
                .setTitle("User Agent Kustom")
                .setView(input)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Pakai", (dialog, which) -> {
                    String ua = input.getText().toString().trim();
                    if (ua.isEmpty()) {
                        Toast.makeText(this, "User agent kosong, tidak diubah",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    prefs().edit().putString("ua_custom", ua).apply();
                    setUserAgentMode(3);
                })
                .show();
    }

    private void setUserAgentMode(int mode) {
        prefs().edit().putInt("ua_mode", mode).apply();
        applyUserAgent();
        Toast.makeText(this, "User agent: " + UA_LABELS[mode].replace("\u2026", ""),
                Toast.LENGTH_SHORT).show();
        if (webView.getUrl() != null) webView.reload();
    }

    private void confirmClearData() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus data website?")
                .setMessage("Cache, cookie, penyimpanan lokal, dan riwayat akan dihapus. "
                        + "Kamu akan keluar (logout) dari semua website yang sedang login.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus", (dialog, which) -> clearWebsiteData())
                .show();
    }

    private void clearWebsiteData() {
        webView.stopLoading();
        webView.clearCache(true);
        webView.clearHistory();
        webView.clearFormData();
        webView.clearSslPreferences();
        WebStorage.getInstance().deleteAllData();
        CookieManager cookies = CookieManager.getInstance();
        cookies.removeAllCookies(value -> {
            cookies.flush();
            runOnUiThread(() -> {
                clearHistoryOnFinish = true;
                urlBar.setText(homeUrl());
                webView.loadUrl(homeUrl());
                updateBackBtn();
                Toast.makeText(this, "Data website sudah dibersihkan",
                        Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void loadFromBar() {
        String input = urlBar.getText().toString().trim();
        if (input.isEmpty()) return;
        String url;
        if (input.startsWith("http://") || input.startsWith("https://")) {
            url = input;
        } else if (!input.contains(" ") && input.contains(".")) {
            url = "https://" + input;
        } else {
            try {
                url = "https://www.google.com/search?q="
                        + URLEncoder.encode(input, "UTF-8");
            } catch (UnsupportedEncodingException e) {
                url = homeUrl();
            }
        }
        hideKeyboard();
        webView.requestFocus();
        webView.loadUrl(url);
    }

    private void hideKeyboard() {
        InputMethodManager imm =
                (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(urlBar.getWindowToken(), 0);
    }

    private void updateBackBtn() {
        backBtn.setAlpha(webView.canGoBack() ? 1f : 0.4f);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private String homeUrl() {
        return getSharedPreferences("webview", MODE_PRIVATE)
                .getString("home_url", HOME_URL);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQUEST && filePathCallback != null) {
            filePathCallback.onReceiveValue(
                    WebChromeClient.FileChooserParams.parseResult(resultCode, data));
            filePathCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    protected void onDestroy() {
        if (webView != null) webView.destroy();
        super.onDestroy();
    }
}
