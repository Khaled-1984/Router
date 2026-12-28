package com.myrouter.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.view.View;
import android.webkit.*;
import android.widget.*;

/** Shows the router's own admin page, so every setting your account allows is available. */
public class MainActivity extends Activity {
    private static final String DEFAULT_IP = "192.168.100.1";
    private WebView web;

    private String ip() {
        return getPreferences(MODE_PRIVATE).getString("ip", DEFAULT_IP);
    }

    private void home() {
        web.loadUrl("http://" + ip() + "/");
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);

        LinearLayout bar = new LinearLayout(this);
        bar.setBackgroundColor(Color.rgb(15, 94, 99));
        addButton(bar, "الرئيسية", v -> home());
        addButton(bar, "تحديث", v -> web.reload());
        addButton(bar, "العنوان", v -> askAddress());
        root.addView(bar);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        web.setWebChromeClient(new WebChromeClient()); // router confirm/alert dialogs
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) {
                setTitle(url);
                Toast.makeText(MainActivity.this, "جار الفتح: " + url, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) {
                    showMessage("تعذر الوصول للراوتر", r.getUrl() + "\n" + e.getDescription());
                }
            }

            // Routers use self-signed certificates: ask, and only for the router's own address.
            @Override
            public void onReceivedSslError(WebView v, SslErrorHandler handler, SslError error) {
                if (!ip().equals(Uri.parse(error.getUrl()).getHost())) {
                    handler.cancel();
                    return;
                }
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("شهادة الراوتر غير موثقة")
                        .setMessage("تابع فقط إذا كنت متصلا بشبكة الراوتر الخاصة بك.")
                        .setPositiveButton("متابعة", (d, w) -> handler.proceed())
                        .setNegativeButton("إلغاء", (d, w) -> handler.cancel())
                        .setOnCancelListener(d -> handler.cancel())
                        .show();
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        home();
    }

    private void showMessage(String title, String body) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(body)
                .setPositiveButton("حسنا", null).show();
    }

    private void addButton(LinearLayout bar, String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setOnClickListener(l);
        bar.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void askAddress() {
        EditText input = new EditText(this);
        input.setText(ip());
        new AlertDialog.Builder(this)
                .setTitle("عنوان الراوتر")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    String value = input.getText().toString().trim();
                    if (value.matches("(192\\.168|10)(\\.\\d{1,3}){2,3}")) {
                        getPreferences(MODE_PRIVATE).edit().putString("ip", value).apply();
                        home();
                    } else {
                        Toast.makeText(this, "اكتب عنوانًا محليًا مثل " + DEFAULT_IP,
                                Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}
