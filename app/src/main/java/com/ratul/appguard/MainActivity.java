package com.ratul.appguard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private final List<AppScanner.AppInfo> all = new ArrayList<>();
    private final List<AppScanner.AppInfo> shown = new ArrayList<>();
    private ArrayAdapter<AppScanner.AppInfo> adapter;
    private TextView status;
    private CheckBox showSystem;
    private CheckBox onlyNew;
    private Button filterButton;
    private int mode;
    private static final String[] MODES = {
        "সব অ্যাপ", "Accessibility চালু", "Device Admin চালু",
        "সন্দেহজনক অ্যাপ", "পারমিশন নেওয়া অ্যাপ",
        "অন্য অ্যাপের উপরে দেখানো (Overlay)"
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        root.addView(Ui.text(this, "> RTX PHON_", 28, Ui.GREEN));
        root.addView(button("নিরাপত্তা চেকলিস্ট", v ->
                open(new Intent(this, SecurityActivity.class))));
        root.addView(button("Accessibility সেটিং", v ->
                open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        root.addView(button("Device Admin সেটিং", v -> openDeviceAdmin(this)));
        root.addView(button("Notification Access সেটিং", v ->
                open(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))));

        root.addView(button("Recovery Assistant", v ->
                open(new Intent(this, RecoveryActivity.class))));
        filterButton = button("দেখাচ্ছে: " + MODES[0], v -> new AlertDialog.Builder(this)
                .setTitle("কোন তালিকা দেখবেন?")
                .setItems(MODES, (dialog, which) -> {
                    mode = which;
                    filterButton.setText("> দেখাচ্ছে: " + MODES[which]);
                    filter();
                })
                .show());
        root.addView(filterButton);

        showSystem = new CheckBox(this);
        showSystem.setText("সিস্টেম অ্যাপও দেখাও");
        showSystem.setOnCheckedChangeListener((b, checked) -> filter());
        root.addView(showSystem);

        onlyNew = new CheckBox(this);
        onlyNew.setText("শুধু শেষ ৭ দিনের নতুন অ্যাপ");
        onlyNew.setOnCheckedChangeListener((b, checked) -> filter());
        root.addView(onlyNew);

        status = Ui.text(this, "", 15, Ui.GREEN);
        root.addView(status);

        adapter = new ArrayAdapter<AppScanner.AppInfo>(
                this, android.R.layout.simple_list_item_2, android.R.id.text1, shown) {
            @Override
            public View getView(int position, View convert, ViewGroup parent) {
                View view = super.getView(position, convert, parent);
                AppScanner.AppInfo app = getItem(position);
                TextView title = view.findViewById(android.R.id.text1);
                TextView sub = view.findViewById(android.R.id.text2);
                title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                title.setTextColor(Ui.GREEN);
                sub.setTypeface(Typeface.MONOSPACE);
                title.setText(app.name + (app.isNew() ? "  [NEW]" : ""));
                String overlay = mode != 5 ? ""
                        : app.overlayOn ? "\nOverlay: চালু • চাপ দিয়ে বন্ধ করুন"
                        : "\nOverlay: অনুমতি চেয়েছে • সেটিংয়ে যাচাই করুন";
                sub.setText(app.level() + (app.system ? " • সিস্টেম অ্যাপ" : "")
                        + "\n" + app.packageName + overlay);
                sub.setTextColor(app.score >= 6 ? Ui.RED
                        : app.score >= 3 ? Ui.AMBER : Ui.DIM);
                return view;
            }
        };

        ListView list = new ListView(this);
        list.setPadding(24, 24, 24, 24);
        list.addHeaderView(root, null, false);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            Intent intent = new Intent(this, DetailActivity.class);
            AppScanner.AppInfo app = (AppScanner.AppInfo) parent.getItemAtPosition(position);
            if (app == null) return;
            if (mode == 5) {
                // Android 11+ এ পুরো তালিকা খোলে, সেখান থেকে অ্যাপটি বেছে নিতে হয়
                Toast.makeText(this, app.name + " খুঁজে বন্ধ করুন", Toast.LENGTH_LONG).show();
                open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + app.packageName)));
                return;
            }
            intent.putExtra("package", app.packageName);
            startActivity(intent);
        });
        setContentView(list);
    }

    /** সেটিং থেকে ফিরে এলে আবার স্ক্যান হয় */
    @Override
    protected void onResume() {
        super.onResume();
        status.setText("স্ক্যান হচ্ছে...");
        new Thread(() -> {
            List<AppScanner.AppInfo> result = AppScanner.scan(getApplicationContext());
            runOnUiThread(() -> {
                all.clear();
                all.addAll(result);
                filter();
            });
        }).start();
    }

    private void filter() {
        shown.clear();
        int risky = 0;
        for (AppScanner.AppInfo app : all) {
            // সিস্টেম অ্যাপের ছদ্মবেশে Accessibility/Admin থাকলে সেটিও দেখানো হয়
            if (app.system && !showSystem.isChecked()
                    && !app.accessibilityOn && !app.deviceAdmin) continue;
            if (mode == 1 && !app.accessibilityOn) continue;
            if (mode == 2 && !app.deviceAdmin) continue;
            if (mode == 3 && app.score < 3) continue;
            if (mode == 4 && app.granted.isEmpty()) continue;
            if (mode == 5 && !app.overlayRequested) continue;
            if (onlyNew.isChecked() && !app.isNew()) continue;
            shown.add(app);
            if (app.score >= 3) risky++;
        }
        status.setText("মোট " + shown.size() + "টি অ্যাপ, সন্দেহজনক " + risky + "টি");
        adapter.notifyDataSetChanged();
    }

    private Button button(String text, View.OnClickListener listener) {
        return Ui.button(this, text, listener);
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, "এই ফোনে স্ক্রিনটি খোলা গেল না", Toast.LENGTH_LONG).show();
        }
    }

    static void openDeviceAdmin(Activity activity) {
        try {
            activity.startActivity(new Intent().setComponent(new ComponentName(
                    "com.android.settings", "com.android.settings.DeviceAdminSettings")));
        } catch (ActivityNotFoundException | SecurityException e) {
            try {
                activity.startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
            } catch (ActivityNotFoundException | SecurityException ignored) {
                Toast.makeText(activity, "Settings-এ Device admin লিখে সার্চ করুন",
                        Toast.LENGTH_LONG).show();
            }
        }
    }
}
