package dev.android.dynamicisland.island;

import static org.junit.Assert.assertEquals;

import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class IslandRefreshSchedulerTest {
    @Test
    public void coalescesPendingRequestsButKeepsARequestMadeDuringRefresh() {
        AtomicInteger refreshes = new AtomicInteger();
        AtomicReference<IslandRefreshScheduler> scheduler = new AtomicReference<>();
        scheduler.set(new IslandRefreshScheduler(new Handler(Looper.getMainLooper()), () -> {
            if (refreshes.incrementAndGet() == 1) {
                scheduler.get().request();
            }
        }));

        scheduler.get().request();
        scheduler.get().request();
        Shadows.shadowOf(Looper.getMainLooper()).idle();

        assertEquals(2, refreshes.get());
    }
}
