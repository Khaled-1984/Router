package com.home.router;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** شاشة الواي فاي: اسم الشبكة وكلمة السر. */
class WifiScreen extends ScrollView {
    interface Listener {
        void save(String ssid, String password);
        void retry();
    }

    private final TextView title;
    private final TextView message;
    private final EditText ssid;
    private final EditText password;
    private final Button save;
    private final Button retry;

    WifiScreen(Context c, Listener listener) {
        super(c);
        setBackgroundColor(Color.parseColor("#0B1220"));
        setFillViewport(true);
        setClickable(true);
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(24), dp(24), dp(24));
        addView(box);

        title = text("", 24, "#EEF3FF");
        box.addView(title);
        box.addView(text("اسم الشبكة", 14, "#93A3C4"), row(20));
        ssid = field(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        box.addView(ssid, row(6));
        box.addView(text("كلمة سر جديدة (اتركها فارغة للإبقاء على الحالية)", 14, "#93A3C4"), row(16));
        password = field(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        box.addView(password, row(6));

        CheckBox show = new CheckBox(c);
        show.setText("إظهار كلمة السر");
        show.setTextColor(Color.parseColor("#EEF3FF"));
        show.setOnCheckedChangeListener((v, on) -> password.setInputType(InputType.TYPE_CLASS_TEXT
                | (on ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD : InputType.TYPE_TEXT_VARIATION_PASSWORD)));
        box.addView(show, row(8));

        save = button("حفظ", "#5AA9FF");
        save.setOnClickListener(v -> {
            String name = ssid.getText().toString();
            String key = password.getText().toString();
            if (name.trim().isEmpty() || name.length() > 32) {
                status("اسم الشبكة من 1 إلى 32 حرفا", false);
            } else if (!key.isEmpty() && !key.matches("[\\x20-\\x7E]{8,63}")) {
                status("كلمة السر من 8 إلى 63 حرفا أو رقما إنجليزيا", false);
            } else {
                new AlertDialog.Builder(c)
                        .setTitle("حفظ إعدادات " + title.getText() + "؟")
                        .setMessage("قد ينقطع الواي فاي، وستحتاج للاتصال بالاسم وكلمة السر الجديدين.")
                        .setPositiveButton("حفظ", (d, w) -> listener.save(name, key))
                        .setNegativeButton("إلغاء", null)
                        .show();
            }
        });
        box.addView(save, row(20));
        retry = button("إعادة المحاولة", "#93A3C4");
        retry.setOnClickListener(v -> listener.retry());
        box.addView(retry, row(10));
        message = text("", 14, "#93A3C4");
        box.addView(message, row(14));
    }

    void loading(String band) {
        setVisibility(View.VISIBLE);
        title.setText(band);
        ssid.setText("");
        password.setText("");
        ssid.setEnabled(false);
        password.setEnabled(false);
        save.setEnabled(false);
        retry.setVisibility(View.GONE);
        status("جار قراءة إعدادات الراوتر...", true);
    }

    void show(String name, boolean hasPassword) {
        ssid.setText(name);
        ssid.setEnabled(true);
        password.setEnabled(hasPassword);
        save.setEnabled(true);
        status("", true);
    }

    void sent() {
        save.setEnabled(false);
        retry.setVisibility(View.VISIBLE);
        status("تم إرسال الإعدادات للراوتر. أعد الاتصال بالشبكة ثم اضغط إعادة المحاولة للتأكد.", true);
    }

    void fail(String why) {
        save.setEnabled(false);
        retry.setVisibility(View.VISIBLE);
        status(why, false);
    }

    private void status(String value, boolean ok) {
        message.setTextColor(Color.parseColor(ok ? "#93A3C4" : "#F87171"));
        message.setText(value);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams row(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(top);
        return p;
    }

    private GradientDrawable shape(String color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor(color));
        d.setCornerRadius(dp(14));
        return d;
    }

    private TextView text(String value, int size, String color) {
        TextView t = new TextView(getContext());
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.parseColor(color));
        t.setGravity(Gravity.START);
        return t;
    }

    private EditText field(int type) {
        EditText e = new EditText(getContext());
        e.setInputType(type);
        e.setTextColor(Color.parseColor("#EEF3FF"));
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        e.setBackground(shape("#141E33"));
        return e;
    }

    private Button button(String label, String color) {
        Button b = new Button(getContext());
        b.setText(label);
        b.setTextSize(16);
        b.setTextColor(Color.parseColor("#08111F"));
        b.setBackground(shape(color));
        return b;
    }
}
