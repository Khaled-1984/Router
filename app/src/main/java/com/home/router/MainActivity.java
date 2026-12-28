package com.home.router;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class MainActivity extends AppCompatActivity {
    private static final String HOST = "192.168.100.1";
    private static final String HOME = "http://" + HOST + "/";
    private static final String START = "file:///android_asset/start.html";
    private static final String OFFLINE = "file:///android_asset/offline.html";
    private WebView web;
    private WebView dashboard;
    private String[] pending;
    private LoginScreen login;
    private boolean signingIn;
    private boolean autoTried;
    private WifiScreen wifi;
    private String[] wifiShortcut;
    private int wifiRequest;

    // مفتاح الصفحة، اسم الزر، ثم معرّفات عناصر القائمة في صفحة الراوتر
    private static final String[][] SHORTCUTS = {
            {"home", "الرئيسية"},
            {"wifi24", "واي فاي 2.4", "addconfig", "wlanconfig", "wlan2basic"},
            {"wifi5", "واي فاي 5", "addconfig", "wlanconfig", "wlan5basic"},
            {"block", "حظر جهاز", "addconfig", "securityconfig", "wlanmacfilter"},
            {"parental", "رقابة أبوية", "addconfig", "securityconfig", "parentalctrl"},
            {"manage", "إدارة الجهاز", "addconfig", "maintaininfo", "fireware"},
            {"info", "معلومات", "Systeminfo", "deviceinfo"},
            {"line", "الخط", "Systeminfo", "waninfo"},
            {"devices", "الأجهزة", "MainPage"},
            {"dns", "DNS", "addconfig", "application", "dnsconfiguration"},
            {"login", "دخول"},
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        // يمنع تداخل النص عند تكبير خط الهاتف
        s.setTextZoom(100);
        // يعرض رسائل التأكيد التي تظهرها صفحة الراوتر
        final ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int progress) {
                bar.setProgress(progress);
                bar.setVisibility(progress < 100 ? View.VISIBLE : View.GONE);
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                // لا يخرج التطبيق عن صفحة الراوتر
                return !HOST.equals(r.getUrl().getHost());
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                if (signingIn && url.contains("/index.asp")) {
                    signingIn = false;
                    login.succeeded();
                } else if (!autoTried && login.hasSaved() && url.startsWith(HOME)) {
                    // محاولة تلقائية واحدة فقط حتى لا يقفل الراوتر الدخول
                    autoTried = true;
                    v.postDelayed(() -> login.submit(), 800);
                }
                // بعد تسجيل الدخول نفتح الصفحة التي طلبها المستخدم
                if (pending != null && url.contains("/index.asp")) {
                    final String[] wanted = pending;
                    pending = null;
                    v.postDelayed(() -> openPage(wanted), 1500);
                }
            }

            @Override
            public void onReceivedSslError(WebView v, SslErrorHandler handler, SslError error) {
                // شهادة الراوتر غالبا ذاتية التوقيع: نسأل المستخدم، ولعنوان الراوتر فقط
                if (!HOST.equals(Uri.parse(error.getUrl()).getHost())) {
                    handler.cancel();
                    return;
                }
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage("شهادة أمان الراوتر غير موثوقة. تأكد أنك على شبكة منزلك. هل تريد المتابعة؟")
                        .setPositiveButton("متابعة", (d, w) -> handler.proceed())
                        .setNegativeButton("إلغاء", (d, w) -> handler.cancel())
                        .setOnCancelListener(d -> handler.cancel())
                        .show();
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) v.loadUrl(OFFLINE);
            }
        });
        FrameLayout root = new FrameLayout(this);
        root.addView(web);
        root.addView(bar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        wifi = new WifiScreen(this, new WifiScreen.Listener() {
            @Override
            public void save(String ssid, String password) {
                saveWifi(ssid, password);
            }

            @Override
            public void retry() {
                openWifi(wifiShortcut);
            }
        });
        wifi.setVisibility(View.GONE);
        root.addView(wifi);
        BottomNavigationView nav = new BottomNavigationView(this);
        // مفتاح الصفحة في SHORTCUTS لكل عنصر في الشريط السفلي
        final String[] keys = {"home", "wifi24", "wifi5", "block", "info"};
        final String[] titles = {"الرئيسية", "واي فاي 2.4", "واي فاي 5", "حظر", "معلومات"};
        final int[] icons = {R.drawable.ic_home, R.drawable.ic_wifi, R.drawable.ic_wifi5,
                R.drawable.ic_block, R.drawable.ic_info};
        for (int i = 0; i < keys.length; i++) nav.getMenu().add(0, i, i, titles[i]).setIcon(icons[i]);
        nav.setLabelVisibilityMode(NavigationBarView.LABEL_VISIBILITY_LABELED);
        nav.setOnItemSelectedListener(item -> {
            for (String[] shortcut : SHORTCUTS)
                if (shortcut[0].equals(keys[item.getItemId()])) openPage(shortcut);
            return true;
        });
        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.addView(root, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        screen.addView(nav);
        dashboard = new WebView(this);
        dashboard.getSettings().setTextZoom(100);
        // للملف المحلي فقط: لعرض الأرقام المقروءة من الراوتر
        dashboard.getSettings().setJavaScriptEnabled(true);
        dashboard.getSettings().setDomStorageEnabled(true);
        dashboard.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String key = r.getUrl().getLastPathSegment();
                for (String[] shortcut : SHORTCUTS)
                    if (shortcut[0].equals(key)) openPage(shortcut);
                return true;
            }
        });
        dashboard.loadUrl(START);
        FrameLayout frame = new FrameLayout(this);
        frame.addView(screen);
        frame.addView(dashboard);
        login = new LoginScreen(this, new LoginScreen.Listener() {
            @Override
            public void login(String user, String password) {
                signIn(user, password);
            }

            @Override
            public void showRouterPage() {
                signingIn = false;
                autoTried = true;
                login.setVisibility(View.GONE);
                dashboard.setVisibility(View.GONE);
            }
        });
        frame.addView(login);
        setContentView(frame);
        web.loadUrl(HOME);
        dashboard.post(refreshStats);
    }

    private void signIn(String user, String password) {
        String url = web.getUrl();
        if (url != null && url.contains("/index.asp")) {
            login.succeeded();
            return;
        }
        if (url == null || !HOST.equals(Uri.parse(url).getHost())) {
            login.fail("لا يوجد اتصال بالراوتر. اتصل بشبكته ثم حاول مرة أخرى");
            web.loadUrl(HOME);
            return;
        }
        signingIn = true;
        String js = readAsset("login.js").trim()
                + "(" + JSONObject.quote(user) + "," + JSONObject.quote(password) + ")";
        web.evaluateJavascript(js, result -> {
            if (!"true".equals(result)) {
                signingIn = false;
                login.fail("لم أجد خانات الدخول. افتح صفحة الراوتر من الأسفل");
            }
        });
        web.postDelayed(() -> {
            if (signingIn) {
                signingIn = false;
                login.fail("لم يتم الدخول. راجع اسم المستخدم وكلمة السر");
            }
        }, 8000);
    }

    private void copyFields() {
        web.evaluateJavascript(readAsset("fields.js"), result -> {
            try {
                String list = new JSONArray("[" + result + "]").getString(0);
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                        .setPrimaryClip(ClipData.newPlainText("router", list));
                Toast.makeText(this, "تم النسخ. الصقها في المحادثة", Toast.LENGTH_LONG).show();
            } catch (JSONException e) {
                Toast.makeText(this, "افتح صفحة إعدادات أولا", Toast.LENGTH_LONG).show();
            }
        });
    }

    private final Runnable refreshStats = new Runnable() {
        @Override
        public void run() {
            String url = web.getUrl();
            if (dashboard.getVisibility() == View.VISIBLE && url != null
                    && HOST.equals(Uri.parse(url).getHost())) {
                String js = readAsset("stats.js");
                if (js != null) web.evaluateJavascript(js, result -> {
                    if (result.startsWith("{")) dashboard.evaluateJavascript("setStats(" + result + ")", null);
                });
            }
            dashboard.postDelayed(this, 3000);
        }
    };

    @Override
    protected void onDestroy() {
        dashboard.removeCallbacks(refreshStats);
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "الرئيسية");
        menu.add(0, 2, 1, "تحديث");
        menu.add(0, 4, 2, "إعدادات الواي فاي");
        menu.add(0, 5, 3, "نسخ أسماء خانات الصفحة");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) dashboard.setVisibility(View.VISIBLE);
        else if (item.getItemId() == 2) web.reload();
        else if (item.getItemId() == 5) copyFields();
        else open(new Intent(Settings.ACTION_WIFI_SETTINGS));
        return true;
    }

    private String wifiCall(String op, String arg) {
        return readAsset("wifi.js").trim() + "(" + JSONObject.quote(op) + "," + arg + ")";
    }

    private void openWifi(String[] shortcut) {
        wifiShortcut = shortcut;
        final int request = ++wifiRequest;
        dashboard.setVisibility(View.GONE);
        wifi.loading(shortcut[1]);
        String url = web.getUrl();
        if (url == null || !url.contains("/index.asp")) {
            wifi.fail("سجل الدخول أولا");
            login.setVisibility(View.VISIBLE);
            return;
        }
        JSONArray ids = new JSONArray();
        for (int i = 2; i < shortcut.length; i++) ids.put(shortcut[i]);
        // نعلّم الصفحة القديمة حتى لا نقرأ شبكة التردد الآخر
        web.evaluateJavascript(wifiCall("mark", "null"), ignored ->
                web.evaluateJavascript(readAsset("nav.js").trim() + "(" + ids + ")", result -> {
                    if (!"true".equals(result)) wifi.fail("لم أجد قائمة الواي فاي في الراوتر");
                    else web.postDelayed(() -> readWifi(request, 0), 3500);
                }));
    }

    private void readWifi(int request, int attempt) {
        if (request != wifiRequest) return;
        web.evaluateJavascript(wifiCall("read", String.valueOf(request)), result -> {
            if (request != wifiRequest) return;
            try {
                JSONObject page = new JSONObject(result);
                wifi.show(page.getString("ssid"), page.getBoolean("password"));
            } catch (JSONException e) {
                if (attempt < 10) web.postDelayed(() -> readWifi(request, attempt + 1), 800);
                else wifi.fail("تعذرت قراءة صفحة الواي فاي");
            }
        });
    }

    private void saveWifi(String ssid, String password) {
        try {
            JSONObject data = new JSONObject()
                    .put("token", wifiRequest).put("ssid", ssid).put("password", password);
            web.evaluateJavascript(wifiCall("save", data.toString()), result -> {
                if ("true".equals(result)) wifi.sent();
                else wifi.fail("لم يتم الحفظ. أعد المحاولة");
            });
        } catch (JSONException e) {
            wifi.fail("لم يتم الحفظ");
        }
    }

    private void openPage(String[] shortcut) {
        wifi.setVisibility(View.GONE);
        wifiRequest++;
        if (shortcut[0].startsWith("wifi")) {
            openWifi(shortcut);
            return;
        }
        if (shortcut[0].equals("home")) {
            dashboard.setVisibility(View.VISIBLE);
            return;
        }
        String url = web.getUrl();
        if (shortcut[0].equals("login")) {
            if (url != null && url.contains("/index.asp")) {
                // مسجل بالفعل: نعود للصفحة الرئيسية للراوتر
                dashboard.setVisibility(View.GONE);
                web.evaluateJavascript(readAsset("nav.js").trim() + "([\"MainPage\"])", null);
            } else {
                dashboard.setVisibility(View.GONE);
                web.loadUrl(HOME);
            }
            return;
        }
        dashboard.setVisibility(View.GONE);
        if (url == null || !HOST.equals(Uri.parse(url).getHost())) {
            pending = shortcut;
            web.loadUrl(HOME);
            return;
        }
        JSONArray ids = new JSONArray();
        for (int i = 2; i < shortcut.length; i++) ids.put(shortcut[i]);
        String js = readAsset("nav.js");
        if (js == null) return;
        web.evaluateJavascript(js.trim() + "(" + ids + ")", result -> {
            if (!"true".equals(result)) {
                pending = shortcut;
                Toast.makeText(this, "سجل الدخول وسنفتح الصفحة", Toast.LENGTH_LONG).show();
            }
        });
    }

    private String readAsset(String name) {
        try (InputStream in = getAssets().open(name)) {
            return new Scanner(in, StandardCharsets.UTF_8.name()).useDelimiter("\\A").next();
        } catch (Exception e) {
            return null;
        }
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException ignored) {
            // لا يوجد تطبيق يستطيع فتح هذا الطلب
        }
    }

    @Override
    public void onBackPressed() {
        if (dashboard.getVisibility() == View.VISIBLE) super.onBackPressed();
        else if (wifi.getVisibility() == View.VISIBLE) {
            wifi.setVisibility(View.GONE);
            wifiRequest++;
            dashboard.setVisibility(View.VISIBLE);
        }
        else dashboard.setVisibility(View.VISIBLE);
    }
}
