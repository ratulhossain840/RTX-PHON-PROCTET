package com.ratul.appguard;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

/** হ্যাক সন্দেহ হলে কী করবেন */
public class RecoveryActivity extends Activity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 64);
        scroll.addView(root);
        setContentView(scroll);

        root.addView(Ui.text(this, "[ RECOVERY ASSISTANT ]", 22, Ui.GREEN));
        String[] steps = {
            "১. Wi-Fi ও মোবাইল ডেটা বন্ধ করুন, সিম খুলে রাখুন।",
            "২. অন্য নিরাপদ ফোন থেকে Gmail, Facebook ও ব্যাংকের পাসওয়ার্ড বদলান।",
            "৩. বিকাশ (16247) ও নগদ (16167)-এ ফোন করুন।",
            "৪. পাওয়ার বাটন চেপে, Power off লেখা চেপে ধরে Safe mode চালু করুন।",
            "৫. Device Admin ও Accessibility বন্ধ করে অচেনা অ্যাপ Uninstall করুন।",
            "৬. না পারলে Gmail ও পাসওয়ার্ড নিশ্চিত হয়ে ফোন বন্ধ করুন, "
                    + "Power + Volume Up চেপে Recovery থেকে Factory reset দিন। "
                    + "সব ডেটা মুছে যাবে।",
            "৭. হুমকি পেলে টাকা দেবেন না। প্রমাণ রেখে থানায় GD করুন, জরুরি হলে 999।"
        };
        for (String step : steps) root.addView(Ui.text(this, step, 16, Ui.GREEN));

        root.addView(Ui.button(this, "Settings খুলুন", v -> {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (ActivityNotFoundException | SecurityException e) {
                Toast.makeText(this, "Settings খোলা গেল না", Toast.LENGTH_LONG).show();
            }
        }));
    }
}
