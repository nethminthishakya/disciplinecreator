package site.disciplinecreator.guard;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Set;

/**
 * Runs while a tree is growing. Every 0.4 s it checks which app is in front
 * (Usage access) and covers any app that is not allowed (Display over other apps).
 */
public class GuardService extends Service {
    static final String ACTION_STOP = "site.disciplinecreator.guard.STOP";
    private static final String CHANNEL = "guard";
    private static final String CHANNEL_DONE = "done";
    private static final int NOTE_ID = 7;

    private Handler handler;
    private UsageStatsManager usage;
    private WindowManager windows;
    private View overlay;
    private TextView overlayTime;
    private Set<String> allowed;
    private String front;
    private long lastQuery;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        usage = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        windows = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            finishAll(false);
            return START_NOT_STICKY;
        }
        long end = Guard.end(this);
        goForeground(end);
        if (end <= System.currentTimeMillis()) {
            finishAll(false);
            return START_NOT_STICKY;
        }
        allowed = Guard.allowed(this);
        lastQuery = System.currentTimeMillis() - 60L * 60L * 1000L;
        handler.removeCallbacks(tick);
        handler.post(tick);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(tick);
        hideOverlay();
        super.onDestroy();
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long now = System.currentTimeMillis();
            long end = Guard.end(GuardService.this);
            if (end <= now) {
                grown();
                return;
            }
            String p = frontApp(now);
            if (p != null) front = p;
            if (front != null && !Guard.isAllowed(allowed, front)) showOverlay();
            else hideOverlay();
            if (overlayTime != null) overlayTime.setText(Guard.left(end - now));
            handler.postDelayed(this, 400L);
        }
    };

    /** The app that most recently came to the front, or null if nothing changed. */
    @SuppressWarnings("deprecation")
    private String frontApp(long now) {
        if (usage == null) return null;
        String last = null;
        try {
            UsageEvents events = usage.queryEvents(lastQuery, now);
            UsageEvents.Event e = new UsageEvents.Event();
            while (events.hasNextEvent()) {
                events.getNextEvent(e);
                if (e.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) last = e.getPackageName();
            }
        } catch (Exception ignored) {
        }
        lastQuery = now - 1500L;
        return last;
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(6), 0, dp(6));
        return t;
    }

    private void showOverlay() {
        if (overlay != null || windows == null || !Guard.hasOverlay(this)) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.parseColor("#F51F4D3A"));
        box.setPadding(dp(28), dp(28), dp(28), dp(28));
        box.addView(text("🌱", 64, Color.WHITE));
        box.addView(text("Your tree is still growing", 24, Color.WHITE));
        overlayTime = text("", 40, Color.WHITE);
        box.addView(overlayTime);
        box.addView(text("Other apps are blocked until " + Guard.clock(this, Guard.end(this))
                + ". Phone calls and messages still work.", 16, Color.parseColor("#DDEEE4")));
        Button back = new Button(this);
        back.setText("Back to my tree");
        back.setAllCaps(false);
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        back.setTextColor(Color.parseColor("#14213D"));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#FFC145"));
        bg.setCornerRadius(dp(28));
        back.setBackground(bg);
        back.setPadding(dp(28), dp(14), dp(28), dp(14));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(GuardService.this, FocusActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                try {
                    startActivity(i);
                } catch (Exception ignored) {
                }
            }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(24);
        blp.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(back, blp);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        try {
            windows.addView(box, lp);
            overlay = box;
        } catch (Exception e) {
            overlay = null;
            overlayTime = null;
        }
    }

    private void hideOverlay() {
        if (overlay == null) return;
        try {
            windows.removeView(overlay);
        } catch (Exception ignored) {
        }
        overlay = null;
        overlayTime = null;
    }

    private void channels(NotificationManager nm) {
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Tree growing", NotificationManager.IMPORTANCE_LOW));
        }
        if (nm.getNotificationChannel(CHANNEL_DONE) == null) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL_DONE, "Tree finished", NotificationManager.IMPORTANCE_DEFAULT));
        }
    }

    private void goForeground(long end) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        channels(nm);
        Intent open = new Intent(this, FocusActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(this, 1, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Your tree is growing")
                .setContentText(end > System.currentTimeMillis()
                        ? "Other apps are blocked until " + Guard.clock(this, end)
                        : "Focus Guard")
                .setOngoing(true)
                .setContentIntent(pi);
        if (end > System.currentTimeMillis()) {
            b.setWhen(end).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true);
        }
        Notification n = b.build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTE_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTE_ID, n);
        }
    }

    /** Time is up: the tree grew. */
    private void grown() {
        Guard.prefs(this).edit().putLong("end", 0L).putBoolean("grew", true).apply();
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        try {
            channels(nm);
            Intent open = new Intent(this, FocusActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(this, 2, open,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n = new Notification.Builder(this, CHANNEL_DONE)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle("Your tree grew!")
                    .setContentText("All your apps are open again. Tap to see your tree.")
                    .setAutoCancel(true)
                    .setContentIntent(pi)
                    .build();
            nm.notify(8, n);
        } catch (Exception ignored) {
        }
        finishAll(true);
    }

    @SuppressWarnings("deprecation")
    private void finishAll(boolean keepGrew) {
        if (!keepGrew) Guard.prefs(this).edit().putLong("end", 0L).apply();
        handler.removeCallbacks(tick);
        hideOverlay();
        stopForeground(true);
        stopSelf();
    }
}
