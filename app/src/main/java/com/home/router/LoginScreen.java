package com.home.router;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.text.InputType;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** شاشة دخول التطبيق. البيانات تُحفظ مشفرة على الهاتف ولا تُرسل إلا للراوتر. */
class LoginScreen extends LinearLayout {
    interface Listener {
        void login(String user, String password);
        void showRouterPage();
    }

    private final EditText user;
    private final EditText password;
    private final CheckBox remember;
    private final TextView message;
    private final Button button;
    private final SharedPreferences prefs;

    LoginScreen(Context c, Listener listener) {
        super(c);
        prefs = c.getSharedPreferences("login", Context.MODE_PRIVATE);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        setPadding(dp(28), dp(28), dp(28), dp(28));
        setBackgroundColor(Color.parseColor("#0B1220"));
        setClickable(true);

        TextView title = text("راوتري", 30, "#EEF3FF");
        addView(title);
        addView(text("تسجيل الدخول إلى الراوتر", 15, "#93A3C4"));

        user = field("اسم المستخدم", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        password = field("كلمة السر", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        remember = new CheckBox(c);
        remember.setText("تذكرني على هذا الهاتف");
        remember.setTextColor(Color.parseColor("#EEF3FF"));
        addView(remember, row(12));

        button = new Button(c);
        button.setText("دخول");
        button.setTextColor(Color.parseColor("#08111F"));
        button.setTextSize(17);
        button.setBackground(box("#5AA9FF"));
        button.setOnClickListener(v -> {
            String u = user.getText().toString().trim();
            String p = password.getText().toString();
            if (u.isEmpty() || p.isEmpty()) {
                fail("اكتب اسم المستخدم وكلمة السر");
                return;
            }
            busy();
            listener.login(u, p);
        });
        addView(button, row(16));

        message = text("", 14, "#F87171");
        addView(message, row(12));

        TextView page = text("عرض صفحة الراوتر", 13, "#93A3C4");
        page.setPadding(dp(8), dp(14), dp(8), dp(14));
        page.setOnClickListener(v -> listener.showRouterPage());
        addView(page);

        String saved = load();
        if (saved != null) {
            int cut = saved.indexOf('\n');
            user.setText(saved.substring(0, cut));
            password.setText(saved.substring(cut + 1));
            remember.setChecked(true);
        }
    }

    boolean hasSaved() {
        return prefs.contains("data");
    }

    void submit() {
        button.performClick();
    }

    void busy() {
        button.setEnabled(false);
        message.setText("جار تسجيل الدخول...");
    }

    void fail(String why) {
        button.setEnabled(true);
        message.setText(why);
    }

    void succeeded() {
        if (remember.isChecked()) save(user.getText().toString().trim() + "\n" + password.getText());
        else prefs.edit().clear().apply();
        button.setEnabled(true);
        message.setText("");
        setVisibility(View.GONE);
    }

    private SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (!store.containsAlias("router")) {
            KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
            g.init(new KeyGenParameterSpec.Builder("router",
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build());
            g.generateKey();
        }
        return (SecretKey) store.getKey("router", null);
    }

    private void save(String value) {
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key());
            byte[] out = c.doFinal(value.getBytes(StandardCharsets.UTF_8));
            prefs.edit()
                    .putString("iv", Base64.encodeToString(c.getIV(), Base64.NO_WRAP))
                    .putString("data", Base64.encodeToString(out, Base64.NO_WRAP))
                    .apply();
        } catch (Exception e) {
            prefs.edit().clear().apply();
        }
    }

    private String load() {
        if (!prefs.contains("data")) return null;
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key(),
                    new GCMParameterSpec(128, Base64.decode(prefs.getString("iv", ""), Base64.NO_WRAP)));
            return new String(c.doFinal(Base64.decode(prefs.getString("data", ""), Base64.NO_WRAP)),
                    StandardCharsets.UTF_8);
        } catch (Exception e) {
            prefs.edit().clear().apply();
            return null;
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable box(String color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor(color));
        d.setCornerRadius(dp(14));
        return d;
    }

    private LayoutParams row(int top) {
        LayoutParams p = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(top);
        return p;
    }

    private TextView text(String value, int size, String color) {
        TextView t = new TextView(getContext());
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.parseColor(color));
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private EditText field(String hint, int type) {
        EditText e = new EditText(getContext());
        e.setHint(hint);
        e.setInputType(type);
        e.setTextColor(Color.parseColor("#EEF3FF"));
        e.setHintTextColor(Color.parseColor("#93A3C4"));
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        e.setBackground(box("#141E33"));
        addView(e, row(16));
        return e;
    }
}
