package site.disciplinecreator.guard;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

/**
 * Invisible screen opened by the Discipline Creator website:
 * dcguard://start?end=MILLIS&amp;tree=NAME, dcguard://stop or dcguard://setup.
 */
public class StartActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Intent in = getIntent();
        Uri u = in != null ? in.getData() : null;
        String what = u != null ? u.getHost() : null;

        if ("stop".equals(what)) {
            Guard.stop(this);
        } else if ("start".equals(what) && Guard.ready(this)) {
            long end = 0L;
            try {
                end = Long.parseLong(u.getQueryParameter("end"));
            } catch (Exception ignored) {
            }
            long now = System.currentTimeMillis();
            if (end > now + 20_000L && end < now + 4L * 3600_000L) {
                Guard.start(this, end, u.getQueryParameter("tree"));
                open(FocusActivity.class, false);
            } else {
                open(MainActivity.class, false);
            }
        } else {
            open(MainActivity.class, "start".equals(what));
        }
        finish();
    }

    private void open(Class<?> screen, boolean needsAccess) {
        Intent i = new Intent(this, screen);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (needsAccess) i.putExtra("needsAccess", true);
        startActivity(i);
    }
}
