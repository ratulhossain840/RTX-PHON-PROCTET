package com.ratul.appguard;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.AppOpsManager;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** ইনস্টল করা অ্যাপ স্ক্যান করে ঝুঁকি হিসাব করে। কিছু পরিবর্তন করে না। */
public class AppScanner {

    public static class AppInfo {
        public String name;
        public String packageName;
        public boolean system;
        public boolean accessibilityOn;
        public boolean deviceAdmin;
        public boolean overlayRequested;
        public boolean overlayOn;
        public int score;
        public long installTime;
        public final List<String> reasons = new ArrayList<>();
        public final List<String> granted = new ArrayList<>();

        /** শেষ ৭ দিনে ইনস্টল হয়েছে কি না */
        public boolean isNew() {
            return !system && System.currentTimeMillis() - installTime
                    < 7L * 24 * 60 * 60 * 1000;
        }

        public String level() {
            if (score >= 6) return "বেশি ঝুঁকি";
            if (score >= 3) return "সন্দেহজনক";
            return "স্বাভাবিক";
        }
    }

    public static List<AppInfo> scan(Context context) {
        PackageManager pm = context.getPackageManager();
        Set<String> accessibility = accessibilityApps(context);
        Set<String> admins = adminApps(context);
        String listeners = Settings.Secure.getString(
                context.getContentResolver(), "enabled_notification_listeners");

        List<AppInfo> result = new ArrayList<>();
        for (PackageInfo p : pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)) {
            if (p.packageName.equals(context.getPackageName())) continue;
            ApplicationInfo a = p.applicationInfo;
            if (a == null) continue;

            AppInfo info = new AppInfo();
            info.packageName = p.packageName;
            info.installTime = p.firstInstallTime;
            info.name = a.loadLabel(pm).toString();
            info.system = (a.flags & (ApplicationInfo.FLAG_SYSTEM
                    | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;

            if (p.requestedPermissions != null) {
                for (int i = 0; i < p.requestedPermissions.length; i++) {
                    if ((p.requestedPermissionsFlags[i]
                            & PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0) {
                        info.granted.add(p.requestedPermissions[i]);
                    }
                }
            }

            if (p.requestedPermissions != null) {
                for (String permission : p.requestedPermissions) {
                    if ("android.permission.SYSTEM_ALERT_WINDOW".equals(permission)) {
                        info.overlayRequested = true;
                    }
                }
            }
            if (info.overlayRequested) {
                info.overlayOn = overlayAllowed(context, a.uid, p.packageName,
                        info.granted.contains("android.permission.SYSTEM_ALERT_WINDOW"));
                if (info.overlayOn) add(info, 3, "অন্য অ্যাপের উপরে দেখাতে পারে");
            }

            info.accessibilityOn = accessibility.contains(p.packageName);
            info.deviceAdmin = admins.contains(p.packageName);
            if (info.accessibilityOn) add(info, 5, "Accessibility চালু আছে");
            if (info.deviceAdmin) add(info, 4, "Device Admin ক্ষমতা আছে");
            if (listeners != null && listeners.contains(p.packageName + "/")) {
                add(info, 3, "আপনার নোটিফিকেশন পড়তে পারে");
            }
            if (hasAny(info, "SMS")) add(info, 3, "SMS পড়তে বা পাঠাতে পারে");
            if (hasAny(info, "RECORD_AUDIO")) add(info, 1, "মাইক ব্যবহার করতে পারে");
            if (hasAny(info, "CAMERA")) add(info, 1, "ক্যামেরা ব্যবহার করতে পারে");
            if (hasAny(info, "ACCESS_FINE_LOCATION")) add(info, 1, "লোকেশন দেখতে পারে");
            if (!info.system && !fromKnownStore(pm, p.packageName)) {
                add(info, 2, "পরিচিত অ্যাপ স্টোরের বাইরে থেকে ইনস্টল");
            }
            // সিস্টেম অ্যাপের ক্ষমতা সাধারণত স্বাভাবিক, তাই আলাদা রাখা হয়
            if (info.system) info.score = 0;
            result.add(info);
        }

        Collections.sort(result, (x, y) -> x.score != y.score
                ? y.score - x.score
                : x.name.compareToIgnoreCase(y.name));
        return result;
    }

    @SuppressWarnings("deprecation")
    private static boolean overlayAllowed(Context context, int uid, String packageName,
                                          boolean granted) {
        try {
            AppOpsManager ops =
                    (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
            int mode = ops.checkOpNoThrow(
                    AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, uid, packageName);
            if (mode == AppOpsManager.MODE_ALLOWED) return true;
            return mode == AppOpsManager.MODE_DEFAULT && granted;
        } catch (SecurityException e) {
            return granted;
        }
    }

    private static void add(AppInfo info, int points, String reason) {
        info.score += points;
        info.reasons.add(reason);
    }

    private static boolean hasAny(AppInfo info, String key) {
        for (String permission : info.granted) {
            if (permission.startsWith("android.permission.") && permission.contains(key)) {
                return true;
            }
        }
        return false;
    }

    private static Set<String> accessibilityApps(Context context) {
        Set<String> set = new HashSet<>();
        AccessibilityManager manager =
                (AccessibilityManager) context.getSystemService(Context.ACCESSIBILITY_SERVICE);
        for (AccessibilityServiceInfo s : manager.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            set.add(s.getResolveInfo().serviceInfo.packageName);
        }
        return set;
    }

    private static Set<String> adminApps(Context context) {
        Set<String> set = new HashSet<>();
        DevicePolicyManager manager =
                (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
        List<ComponentName> active = manager.getActiveAdmins();
        if (active != null) {
            for (ComponentName c : active) set.add(c.getPackageName());
        }
        return set;
    }

    @SuppressWarnings("deprecation")
    private static boolean fromKnownStore(PackageManager pm, String packageName) {
        String installer = null;
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                installer = pm.getInstallSourceInfo(packageName).getInstallingPackageName();
            } else {
                installer = pm.getInstallerPackageName(packageName);
            }
        } catch (Exception ignored) {
            // তথ্য না পেলে অজানা উৎস ধরা হয়
        }
        return installer != null && (installer.equals("com.android.vending")
                || installer.equals("com.sec.android.app.samsungapps")
                || installer.equals("com.xiaomi.mipicks"));
    }
}
