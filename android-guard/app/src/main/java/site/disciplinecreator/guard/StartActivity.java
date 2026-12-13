package site.disciplinecreator.guard;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

/**
 * Invisible screen opened by the website inside the app:
 * dcguard://start?end=MILLIS&amp;tree=NAME, dcguard://stop or dcguard://setup.
 * It closes at once, so the website stays in front.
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
        } else if ("start".equals(what)) {
            long end = 0L;
            try {
                end = Long.parseLong(u.getQueryParameter("end"));
            } catch (Exception ignored) {
            }
            long now = System.currentTimeMillis();
            if (end > now + 20_000L && end < now + 4L * 3600_000L) {
                String tree = u.getQueryParameter("tree");
                if (Guard.ready(this)) {
                    Guard.start(this, end, tree);
                } else {
                    // Blocking is not set up yet: remember this tree, and start blocking as soon as setup is done.
                    Guard.prefs(this).edit()
                            .putLong("pendingEnd", end)
                            .putString("pendingTree", tree == null ? "tree" : tree)
                            .apply();
                    setup(true);
                }
            }
        } else {
            setup(false);
        }
        finish();
    }

    private void setup(boolean forTree) {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (forTree) i.putExtra("needsAccess", true);
        startActivity(i);
    }
}
