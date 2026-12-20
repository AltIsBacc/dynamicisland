package dev.android.dynamicisland.island.profiling;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.atomic.AtomicLong;
import org.junit.Test;

public class ActiveProfilerTest {
    private static final long MS = 1_000_000L;

    private final AtomicLong clock = new AtomicLong();

    private ActiveProfiler profiler() {
        return new ActiveProfiler("root", clock::get);
    }

    @Test
    public void nestedSectionsReportPercentOfParentAndTotal() {
        ActiveProfiler p = profiler();
        for (int i = 0; i < 100; i++) {
            p.startTick();
            p.push("a");
            p.push("b");
            clock.addAndGet(10 * MS);
            p.pop();
            clock.addAndGet(5 * MS);
            p.pop();
            clock.addAndGet(1 * MS);
            p.endTick();
        }
        ProfileResults results = p.results();
        assertNotNull(results);
        String text = results.render(3, 0.0, 10000);
        assertTrue(text, text.contains("a   93.8% of parent  93.8% total"));
        assertTrue(text, text.contains("b   66.7% of parent  62.5% total"));
    }

    @Test
    public void popPushClosesTheOldSectionAndOpensTheNewOne() {
        ActiveProfiler p = profiler();
        for (int i = 0; i < 100; i++) {
            p.startTick();
            p.push("x");
            clock.addAndGet(4 * MS);
            p.popPush("y");
            clock.addAndGet(6 * MS);
            p.pop();
            clock.addAndGet(0 * MS);
            p.endTick();
        }
        String text = p.results().render(3, 0.0, 10000);
        assertTrue(text, text.contains("x   40.0% of parent  40.0% total"));
        assertTrue(text, text.contains("y   60.0% of parent  60.0% total"));
    }

    @Test
    public void windowFreezesAfterHundredTicks() {
        ActiveProfiler p = profiler();
        for (int i = 0; i < 99; i++) {
            p.startTick();
            p.endTick();
        }
        assertNull(p.results());
        p.startTick();
        p.endTick();
        assertNotNull(p.results());
    }

    @Test
    public void unbalancedEndTickDropsTheTickAndResets() {
        ActiveProfiler p = profiler();
        for (int i = 0; i < 50; i++) {
            p.startTick();
            p.push("a");
            clock.addAndGet(MS);
            p.endTick();
        }
        for (int i = 0; i < 99; i++) {
            p.startTick();
            p.endTick();
        }
        assertNull(p.results());
        p.startTick();
        p.endTick();
        assertNotNull(p.results());
    }

    @Test
    public void callsFromAnotherThreadAreIgnored() throws Exception {
        ActiveProfiler p = profiler();
        for (int i = 0; i < 100; i++) {
            p.startTick();
            p.push("main");
            clock.addAndGet(5 * MS);
            Thread other = new Thread(() -> {
                p.push("other");
                p.pop();
                p.startTick();
                p.endTick();
            });
            other.start();
            other.join();
            clock.addAndGet(5 * MS);
            p.pop();
            p.endTick();
        }
        String text = p.results().render(3, 0.0, 10000);
        assertTrue(text, text.contains("main"));
        assertFalse(text, text.contains("other"));
        assertTrue(text, text.contains("main   100.0% of parent  100.0% total"));
    }
}
