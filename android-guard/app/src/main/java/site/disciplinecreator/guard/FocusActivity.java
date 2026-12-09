package site.disciplinecreator.guard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

/** The screen you see while your tree grows. */
public class FocusActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView icon, title, time, sub;
    private ProgressBar bar;
    private Button phone, messages, giveUp, openSite;

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private TextView text(int sp, int color) {
        TextView t = new TextView(this);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private Button button(String label, String fill, String ink) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        b.setTextColor(Color.parseColor(ink));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(fill));
        bg.setCornerRadius(dp(26));
        b.setBackground(bg);
        b.setPadding(dp(22), dp(12), dp(22), dp(12));
        return b;
    }

    private LinearLayout.LayoutParams wide(int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(top);
        return lp;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#1F4D3A"));
        root.setPadding(dp(28), dp(28), dp(28), dp(28));

        icon = text(88, Color.WHITE);
        title = text(24, Color.WHITE);
        time = text(54, Color.WHITE);
        sub = text(16, Color.parseColor("#DDEEE4"));
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);

        phone = button("Phone", "#FFFFFF", "#14213D");
        messages = button("Messages", "#FFFFFF", "#14213D");
        giveUp = button("Give up", "#2C6B4F", "#FFFFFF");
        openSite = button("Open Discipline Creator", "#FFC145", "#14213D");

        root.addView(icon);
        root.addView(title);
        root.addView(time);
        root.addView(bar, wide(8));
        root.addView(sub, wide(10));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        half.setMargins(dp(6), 0, dp(6), 0);
        row.addView(phone, half);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        half2.setMargins(dp(6), 0, dp(6), 0);
        row.addView(messages, half2);
        root.addView(row, wide(24));
        root.addView(openSite, wide(16));
        root.addView(giveUp, wide(16));
        setContentView(root);

        phone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                safeStart(Guard.dialer());
            }
        });
        messages.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                safeStart(Guard.messages(FocusActivity.this));
            }
        });
        openSite.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Guard.prefs(FocusActivity.this).edit().putBoolean("grew", false).apply();
                safeStart(Guard.site("focus"));
                finish();
            }
        });
        giveUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(FocusActivity.this)
                        .setTitle("Give up?")
                        .setMessage("Your tree will wither and all your apps will open again.")
                        .setPositiveButton("Keep going", null)
                        .setNegativeButton("Give up", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                Guard.stop(FocusActivity.this);
                                safeStart(Guard.site("focus-giveup"));
                                finish();
                            }
                        })
                        .show();
            }
        });
    }

    private void safeStart(android.content.Intent i) {
        try {
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Could not open that app", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        super.onPause();
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            update();
            handler.postDelayed(this, 1000L);
        }
    };

    private void update() {
        SharedPreferences p = Guard.prefs(this);
        long end = p.getLong("end", 0L), start = p.getLong("start", 0L), now = System.currentTimeMillis();
        String tree = p.getString("tree", "tree");
        if (end > now) {
            float prog = end > start && start > 0 ? (float) (now - start) / (float) (end - start) : 0f;
            icon.setText(prog < 0.34f ? "🌱" : prog < 0.67f ? "🌿" : "🌳");
            title.setText("Growing your " + tree);
            time.setText(Guard.left(end - now));
            bar.setProgress(Math.round(Math.min(1f, prog) * 1000f));
            bar.setVisibility(View.VISIBLE);
            sub.setText("Stay with your tree. Other apps are blocked until " + Guard.clock(this, end)
                    + ". Phone calls and messages still work.");
            phone.setVisibility(View.VISIBLE);
            messages.setVisibility(View.VISIBLE);
            giveUp.setVisibility(View.VISIBLE);
            openSite.setVisibility(View.GONE);
        } else {
            boolean grew = p.getBoolean("grew", false);
            icon.setText(grew ? "🌳" : "🌱");
            title.setText(grew ? "Your " + tree + " grew!" : "No tree is growing");
            time.setText("");
            bar.setVisibility(View.GONE);
            sub.setText(grew ? "All your apps are open again. Open Discipline Creator to see it in your garden."
                    : "Plant a tree in Discipline Creator to start.");
            phone.setVisibility(View.GONE);
            messages.setVisibility(View.GONE);
            giveUp.setVisibility(View.GONE);
            openSite.setVisibility(View.VISIBLE);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (Guard.active(this)) {
            Toast.makeText(this, "Your tree is still growing", Toast.LENGTH_SHORT).show();
        } else {
            super.onBackPressed();
        }
    }
}
