package com.ratul.appguard;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class DetailActivity extends Activity {

    private LinearLayout root;
    private String packageName;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        packageName = getIntent().getStringExtra("package");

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
        new Thread(() -> {
            AppScanner.AppInfo found = null;
            for (AppScanner.AppInfo app : AppScanner.scan(getApplicationContext())) {
                if (app.packageName.equals(packageName)) found = app;
            }
            AppScanner.AppInfo result = found;
            runOnUiThread(() -> show(result));
        }).start();
    }

    private void show(AppScanner.AppInfo app) {
        root.removeAllViews();
        if (app == null) {
            text("অ্যাপটি আর ইনস্টল নেই।", 20);
            return;
        }
        text(app.name, 22);
        text(app.packageName + "\n" + app.level(), 14);

        if (!app.reasons.isEmpty()) {
            text("\nযা লক্ষ্য করার মতো", 18);
            for (String reason : app.reasons) text("• " + reason, 16);
        }

        text("\nধাপে ধাপে বাটন চাপুন", 18);
        if (app.accessibilityOn) {
            button("Accessibility বন্ধ করুন", v ->
                    open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        }
        if (app.deviceAdmin) {
            button("Device Admin বন্ধ করুন", v -> MainActivity.openDeviceAdmin(this));
        }
        Uri uri = Uri.parse("package:" + packageName);
        button("পারমিশন / Force stop", v ->
                open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)));
        button("অন্য অ্যাপের উপরে দেখানো বন্ধ করুন", v ->
                open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, uri)));
        if (!app.system) {
            button("Uninstall", v -> open(new Intent(Intent.ACTION_DELETE, uri)));
        } else {
            text("এটি সিস্টেম অ্যাপ, তাই Uninstall বাটন রাখা হয়নি।", 14);
        }

        text("\nদেওয়া পারমিশন (" + app.granted.size() + ")", 18);
        for (String permission : app.granted) {
            text("• " + permission.substring(permission.lastIndexOf('.') + 1), 14);
        }
    }

    private void text(String value, int size) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        root.addView(view);
    }

    private void button(String value, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(value);
        b.setAllCaps(false);
        b.setOnClickListener(listener);
        root.addView(b);
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, "স্ক্রিনটি খোলা গেল না। Settings থেকে নিজে যান।",
                    Toast.LENGTH_LONG).show();
        }
    }
}
