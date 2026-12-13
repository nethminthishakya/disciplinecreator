package site.disciplinecreator.guard;

import android.Manifest;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.os.Process;
import android.provider.Settings;
import android.provider.Telephony;
import android.telecom.TelecomManager;
import android.text.format.DateFormat;

import com.google.androidbrowserhelper.trusted.LauncherActivity;
import com.google.androidbrowserhelper.trusted.TwaProviderPicker;

import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Shared helpers: saved session, permission checks and the apps that stay allowed. */
final class Guard {
    static final String SITE = "https://disciplinecreator.site/";
    private static final String PREFS = "guard";

    /** Apps that always stay open: phone calls, contacts, messages and system screens. */
    private static final String[] ALWAYS = {
            "android",
            "com.android.systemui",
            "com.android.server.telecom",
            "com.android.incallui",
            "com.android.dialer",
            "com.android.phone",
            "com.android.emergency",
            "com.android.contacts",
            "com.android.mms",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.google.android.dialer",
            "com.google.android.contacts",
            "com.google.android.apps.messaging",
            "com.samsung.android.incallui",
            "com.samsung.android.dialer",
            "com.samsung.android.app.contacts",
            "com.samsung.android.messaging"
    };

    private Guard() {
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static long end(Context c) {
        return prefs(c).getLong("end", 0L);
    }

    static boolean active(Context c) {
        return end(c) > System.currentTimeMillis();
    }

    static boolean hasUsage(Context c) {
        AppOpsManager ops = (AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
        if (ops == null) return false;
        int mode;
        if (Build.VERSION.SDK_INT >= 29) {
            mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName());
        } else {
            mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName());
        }
        if (mode == AppOpsManager.MODE_DEFAULT) {
            return c.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED;
        }
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    static boolean hasOverlay(Context c) {
        return Settings.canDrawOverlays(c);
    }

    static boolean hasNotifications(Context c) {
        return Build.VERSION.SDK_INT < 33
                || c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
    }

    static boolean hasBattery(Context c) {
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
    }

    /** The two things the guard cannot work without. */
    static boolean ready(Context c) {
        return hasUsage(c) && hasOverlay(c);
    }

    static Set<String> allowed(Context c) {
        Set<String> s = new HashSet<>();
        s.add(c.getPackageName());
        for (String p : ALWAYS) s.add(p);
        try {
            TelecomManager tm = (TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            if (tm != null) {
                String d = tm.getDefaultDialerPackage();
                if (d != null) s.add(d);
                if (Build.VERSION.SDK_INT >= 29) {
                    String sd = tm.getSystemDialerPackage();
                    if (sd != null) s.add(sd);
                }
            }
        } catch (Exception ignored) {
        }
        String sms = smsPackage(c);
        if (sms != null) s.add(sms);
        s.addAll(prefs(c).getStringSet("extra", new HashSet<String>()));
        return s;
    }

    /** Phone, contacts and permission screens differ between phone makers, so also match them by name. */
    static boolean isAllowed(Set<String> allowed, String pkg) {
        if (pkg == null || allowed.contains(pkg)) return true;
        return pkg.contains("incallui") || pkg.contains("dialer") || pkg.endsWith(".telecom")
                || pkg.contains("contacts") || pkg.contains("permissioncontroller");
    }

    /**
     * Like {@link #isAllowed(Set, String)}, and also keeps this app's own pages open.
     * The browser engine (Chrome on most phones) shows them in a "custom tab" screen,
     * so that screen stays open while the normal browser stays blocked.
     */
    static boolean isAllowed(Set<String> allowed, String pkg, String screen, String pageApp) {
        if (pkg != null && pkg.equals(pageApp)) {
            if (screen == null) return true;
            if (screen.toLowerCase(Locale.US).contains("customtab")) return true;
        }
        return isAllowed(allowed, pkg);
    }

    /** The browser that shows this app's pages, or null if there is none. */
    static String pageApp(Context c) {
        try {
            TwaProviderPicker.Action a = TwaProviderPicker.pickProvider(c.getPackageManager());
            return a.provider;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Opens this app: the website. With a hash (like "focus"), that page opens. */
    static Intent app(Context c, String hash) {
        Intent i = null;
        if (hash == null) i = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (i == null) {
            i = new Intent(c, LauncherActivity.class);
            if (hash != null) {
                i.setAction(Intent.ACTION_VIEW);
                i.setData(Uri.parse(SITE + "?app=android#" + hash));
            }
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }

    static String smsPackage(Context c) {
        try {
            return Telephony.Sms.getDefaultSmsPackage(c);
        } catch (Exception e) {
            return null;
        }
    }

    static Intent site(String hash) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(SITE + "#" + hash));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }

    static Intent dialer() {
        Intent i = new Intent(Intent.ACTION_DIAL);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }

    static Intent messages(Context c) {
        String p = smsPackage(c);
        Intent i = p != null ? c.getPackageManager().getLaunchIntentForPackage(p) : null;
        if (i == null) {
            i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_APP_MESSAGING);
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }

    static String clock(Context c, long t) {
        return DateFormat.getTimeFormat(c).format(new Date(t));
    }

    static String left(long ms) {
        long s = Math.max(0L, (ms + 999L) / 1000L);
        long h = s / 3600L, m = (s % 3600L) / 60L, sec = s % 60L;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, sec);
        return String.format(Locale.US, "%02d:%02d", m, sec);
    }

    /** Starts a session that ends at {@code end}. */
    static void start(Context c, long end, String tree) {
        long now = System.currentTimeMillis();
        prefs(c).edit()
                .putLong("end", end)
                .putLong("start", now)
                .putString("tree", tree == null || tree.isEmpty() ? "tree" : tree)
                .putBoolean("grew", false)
                .apply();
        c.startForegroundService(new Intent(c, GuardService.class));
    }

    static void stop(Context c) {
        prefs(c).edit().putLong("end", 0L).apply();
        Intent s = new Intent(c, GuardService.class);
        s.setAction(GuardService.ACTION_STOP);
        try {
            c.startService(s);
        } catch (Exception ignored) {
        }
    }
}
