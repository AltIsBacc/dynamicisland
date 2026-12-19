package dev.android.dynamicisland.island;

import android.os.Handler;
import android.os.Looper;

/** Coalesces island refresh requests onto the main thread without losing requests during a refresh. */
final class IslandRefreshScheduler {
    private final Handler main;
    private final Runnable refresh;
    private boolean posted;

    IslandRefreshScheduler(Handler main, Runnable refresh) {
        this.main = main;
        this.refresh = refresh;
    }

    void request() {
        if (Looper.myLooper() != main.getLooper()) {
            main.post(this::request);
            return;
        }
        if (posted) {
            return;
        }
        posted = true;
        main.post(() -> {
            posted = false;
            refresh.run();
        });
    }
}
