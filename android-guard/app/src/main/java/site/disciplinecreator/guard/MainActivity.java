package site.disciplinecreator.guard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Set up blocking: asks for the access it needs, one step at a time. */
public class MainActivity extends Activity {
    private LinearLayout list;

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private Button button(String label, boolean main) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        b.setTextColor(Color.parseColor(main ? "#14213D" : "#1F4D3A"));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(main ? "#FFC145" : "#FFFFFF"));
        bg.setStroke(dp(2), Color.parseColor(main ? "#E0A92E" : "#D9D4C4"));
        bg.setCornerRadius(dp(22));
        b.setBackground(bg);
        b.setPadding(dp(18), dp(8), dp(18), dp(8));
        return b;
    }

    private LinearLayout.LayoutParams gap(int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(top);
        return lp;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#F4F1E8"));
        // Keep the text clear of the status bar and the gesture bar (Android 15 and newer draw edge to edge).
        scroll.setFitsSystemWindows(true);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(20), dp(24), dp(20), dp(32));
        scroll.addView(list);
        setContentView(scroll);
        if (getIntent() != null && getIntent().getBooleanExtra("needsAccess", false)) {
            Toast.makeText(this, "Allow the steps below. Then other apps are blocked while your tree grows.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        startWaitingTree();
        draw();
    }

    /** A tree was planted before blocking was set up: start blocking for it once everything is allowed. */
    private void startWaitingTree() {
        long end = Guard.prefs(this).getLong("pendingEnd", 0L);
        if (end <= 0L) return;
        long now = System.currentTimeMillis();
        if (end <= now + 20_000L) {
            Guard.prefs(this).edit().remove("pendingEnd").apply();
        } else if (Guard.ready(this)) {
            String tree = Guard.prefs(this).getString("pendingTree", "tree");
            Guard.prefs(this).edit().remove("pendingEnd").apply();
            Guard.start(this, end, tree);
            Toast.makeText(this, "Done. Other apps are blocked until your tree has grown.", Toast.LENGTH_LONG).show();
        }
    }

    private void backToApp() {
        go(Guard.app(this, null));
        finish();
    }

    private void step(String name, String why, boolean done, boolean optional, View.OnClickListener ask) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setStroke(dp(2), Color.parseColor(done ? "#B9DCAE" : "#E5E0D2"));
        bg.setCornerRadius(dp(18));
        card.setBackground(bg);
        card.setPadding(dp(16), dp(12), dp(16), dp(14));
        card.addView(text((done ? "✔ " : "") + name + (optional ? " (optional)" : ""), 17,
                Color.parseColor(done ? "#2F7D42" : "#14213D"), true));
        card.addView(text(why, 14, Color.parseColor("#5F6D63"), false));
        if (!done) {
            Button b = button("Allow", true);
            b.setOnClickListener(ask);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            card.addView(b, lp);
        }
        list.addView(card, gap(12));
    }

    private void go(Intent i) {
        try {
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
            }
        }
    }

    private void draw() {
        list.removeAllViews();
        list.addView(text("Block other apps", 28, Color.parseColor("#1F4D3A"), true));
        list.addView(text("While your tree grows in Discipline Creator, other apps on this phone are blocked."
                + " Phone calls and messages still work.", 16, Color.parseColor("#3B4A40"), false));

        boolean usage = Guard.hasUsage(this), over = Guard.hasOverlay(this);
        step("1. Usage access",
                "Lets Discipline Creator see which app is open. Find Discipline Creator in the list and switch it on.",
                usage, false, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        go(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
                    }
                });
        step("2. Display over other apps",
                "Lets Discipline Creator cover other apps while your tree grows.",
                over, false, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        go(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
                    }
                });
        if (Build.VERSION.SDK_INT >= 33) {
            step("3. Notifications",
                    "Shows how much time is left, and tells you when your tree has grown.",
                    Guard.hasNotifications(this), false, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
                        }
                    });
        }
        step("Keep running", "Stops your phone from closing the blocking to save battery while a tree grows.",
                Guard.hasBattery(this), true, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        go(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
                    }
                });

        if (!usage || !over) {
            LinearLayout help = new LinearLayout(this);
            help.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.parseColor("#FFF6DD"));
            bg.setCornerRadius(dp(18));
            help.setBackground(bg);
            help.setPadding(dp(16), dp(12), dp(16), dp(14));
            help.addView(text("Says “Restricted setting” or “App was denied access”?", 16,
                    Color.parseColor("#14213D"), true));
            help.addView(text("Android does this for apps that are not from the Play Store. Tap App info below,"
                    + " then the ⋮ menu at the top right, then “Allow restricted settings”."
                    + " Then come back here and tap Allow again.", 14, Color.parseColor("#5F6D63"), false));
            Button info = button("App info", false);
            info.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    go(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            help.addView(info, lp);
            list.addView(help, gap(14));
        }

        Set<String> extra = Guard.prefs(this).getStringSet("extra", new HashSet<String>());
        list.addView(text("Always allowed: phone calls, contacts and your messages app."
                + (extra.isEmpty() ? "" : " Also allowed: " + extra.size() + (extra.size() == 1 ? " app you chose." : " apps you chose.")),
                14, Color.parseColor("#5F6D63"), false), gap(16));
        Button choose = button("Choose other apps to allow", false);
        choose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseApps();
            }
        });
        list.addView(choose, gap(6));

        if (Guard.active(this)) {
            list.addView(text("A tree is growing until " + Guard.clock(this, Guard.end(this)) + ".", 16,
                    Color.parseColor("#2F7D42"), true), gap(20));
            Button show = button("Back to Discipline Creator", true);
            show.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    backToApp();
                }
            });
            list.addView(show, gap(8));
        } else if (Guard.ready(this)) {
            list.addView(text("✔ All set!", 20, Color.parseColor("#2F7D42"), true), gap(20));
            list.addView(text("Go back, tick “Block other apps when I plant” on the Focus page, and plant a tree."
                    + " You can also try blocking for one minute now.", 14, Color.parseColor("#5F6D63"), false));
            Button open = button("Back to Discipline Creator", true);
            open.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    backToApp();
                }
            });
            list.addView(open, gap(8));
            Button test = button("Try it for 1 minute", false);
            test.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Guard.start(MainActivity.this, System.currentTimeMillis() + 60_000L, "test tree");
                    Toast.makeText(MainActivity.this, "Blocking is on for 1 minute. Try opening another app.", Toast.LENGTH_LONG).show();
                    draw();
                }
            });
            list.addView(test, gap(8));
        }
        list.addView(text("Blocking runs only on this phone. Discipline Creator does not read your messages"
                + " and does not send the apps you open anywhere. Powered by NTK.", 12, Color.parseColor("#8A938C"), false), gap(24));
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        draw();
    }

    @SuppressWarnings("deprecation")
    private void chooseApps() {
        PackageManager pm = getPackageManager();
        Intent launcher = new Intent(Intent.ACTION_MAIN);
        launcher.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found = pm.queryIntentActivities(launcher, 0);
        final List<String[]> apps = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo r : found) {
            String p = r.activityInfo.packageName;
            if (p.equals(getPackageName()) || !seen.add(p)) continue;
            apps.add(new String[]{String.valueOf(r.loadLabel(pm)), p});
        }
        Collections.sort(apps, new Comparator<String[]>() {
            @Override
            public int compare(String[] a, String[] b) {
                return a[0].compareToIgnoreCase(b[0]);
            }
        });
        final Set<String> chosen = new HashSet<>(Guard.prefs(this).getStringSet("extra", new HashSet<String>()));
        String[] labels = new String[apps.size()];
        boolean[] checked = new boolean[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            labels[i] = apps.get(i)[0];
            checked[i] = chosen.contains(apps.get(i)[1]);
        }
        new AlertDialog.Builder(this)
                .setTitle("Allow these apps while a tree grows")
                .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which, boolean on) {
                        if (on) chosen.add(apps.get(which)[1]);
                        else chosen.remove(apps.get(which)[1]);
                    }
                })
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Guard.prefs(MainActivity.this).edit().putStringSet("extra", new HashSet<>(chosen)).apply();
                        draw();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
