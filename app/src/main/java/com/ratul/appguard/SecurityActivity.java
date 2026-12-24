package com.ratul.appguard;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

/** ফোনের নিরাপত্তা চেকলিস্ট */
public class SecurityActivity extends Activity {

    private LinearLayout root;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 64);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        root.removeAllViews();
        root.addView(Ui.text(this, "[ নিরাপত্তা চেকলিস্ট ]", 22, Ui.GREEN));

        KeyguardManager keyguard = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        check(keyguard.isDeviceSecure(), "স্ক্রিন লক চালু আছে", "স্ক্রিন লক নেই",
                Settings.ACTION_SECURITY_SETTINGS);
        check(!isOn(Settings.Global.ADB_ENABLED),
                "USB debugging বন্ধ", "USB debugging চালু আছে",
                Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
        check(!isOn(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED),
                "Developer options বন্ধ", "Developer options চালু আছে",
                Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);

        root.addView(Ui.text(this,
                "\nকোন অ্যাপ অজানা অ্যাপ ইনস্টল করতে পারে তা নিজে দেখে বন্ধ করুন।",
                15, Ui.DIM));
        String action = Build.VERSION.SDK_INT >= 26
                ? Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES
                : Settings.ACTION_SECURITY_SETTINGS;
        root.addView(Ui.button(this, "অজানা উৎসের সেটিং", v -> open(action)));
    }

    private boolean isOn(String key) {
        return Settings.Global.getInt(getContentResolver(), key, 0) == 1;
    }

    private void check(boolean safe, String good, String bad, String action) {
        root.addView(Ui.text(this, safe ? "[OK] " + good : "[!!] " + bad,
                17, safe ? Ui.GREEN : Ui.RED));
        if (!safe) root.addView(Ui.button(this, "ঠিক করুন", v -> open(action)));
    }

    private void open(String action) {
        try {
            startActivity(new Intent(action));
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, "স্ক্রিনটি খোলা গেল না", Toast.LENGTH_LONG).show();
        }
    }
}
