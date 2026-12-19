package dev.android.dynamicisland.island.profiling;

import android.content.Context;
import android.os.SystemClock;
import android.provider.Settings;

/** Static switch and holders for the refresh and frame profilers. */
public final class IslandProfiler {
    public static final String SETTING = "dynamicisland_profiler";
    private static final long RECHECK_MS = 2000L;

    private static Context context;
    private static long lastCheck = Long.MIN_VALUE;
    private static boolean enabled;
    private static Profiler refresh = InactiveProfiler.INSTANCE;
    private static Profiler frame = InactiveProfiler.INSTANCE;

    private IslandProfiler() {
    }

    public static synchronized void init(Context ctx) {
        context = ctx == null ? null
                : (ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx);
        lastCheck = Long.MIN_VALUE;
        enabled = false;
        refresh = InactiveProfiler.INSTANCE;
        frame = InactiveProfiler.INSTANCE;
    }

    private static void checkEnabled() {
        if (context == null) return;
        long now = SystemClock.uptimeMillis();
        if (lastCheck != Long.MIN_VALUE && now - lastCheck < RECHECK_MS && now >= lastCheck) return;
        lastCheck = now;
        boolean on;
        try {
            on = Settings.Global.getInt(context.getContentResolver(), SETTING, 0) == 1;
        } catch (Throwable t) {
            on = false;
        }
        if (on == enabled) return;
        enabled = on;
        if (on) {
            refresh = new ActiveProfiler("refresh", System::nanoTime);
            frame = new ActiveProfiler("frame", System::nanoTime);
        } else {
            refresh = InactiveProfiler.INSTANCE;
            frame = InactiveProfiler.INSTANCE;
        }
    }

    public static synchronized Profiler refresh() {
        checkEnabled();
        return refresh;
    }

    public static synchronized Profiler frame() {
        checkEnabled();
        return frame;
    }

    public static synchronized String report(String root) {
        if (!enabled) return "off";
        ProfileResults results = null;
        if ("refresh".equals(root)) {
            if (refresh instanceof ActiveProfiler) results = ((ActiveProfiler) refresh).results();
        } else if ("frame".equals(root)) {
            if (frame instanceof ActiveProfiler) results = ((ActiveProfiler) frame).results();
        }
        return results == null ? "off" : results.render(3, 1.0, 3000);
    }
}
