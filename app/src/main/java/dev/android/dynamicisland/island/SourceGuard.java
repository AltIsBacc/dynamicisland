package dev.android.dynamicisland.island;

import dev.android.dynamicisland.island.profiling.IslandProfiler;
import dev.android.dynamicisland.xposed.XLog;
import java.util.function.Supplier;

/** Keeps one source's collection failure from interrupting other source groups. */
final class SourceGuard {
    private SourceGuard() { }

    static void guarded(String source, Runnable collect) {
        IslandProfiler.refresh().push(source);
        try {
            collect.run();
        } catch (Throwable t) {
            XLog.once("collect " + source, t);
        } finally {
            IslandProfiler.refresh().pop();
        }
    }

    static <T> T value(String source, Supplier<T> collect) {
        IslandProfiler.refresh().push(source);
        try {
            return collect.get();
        } catch (Throwable t) {
            XLog.once("collect " + source, t);
            return null;
        } finally {
            IslandProfiler.refresh().pop();
        }
    }
}
