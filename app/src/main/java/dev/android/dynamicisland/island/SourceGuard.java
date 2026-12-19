package dev.android.dynamicisland.island;

import dev.android.dynamicisland.xposed.XLog;
import java.util.function.Supplier;

/** Keeps one source's collection failure from interrupting other source groups. */
final class SourceGuard {
    private SourceGuard() { }

    static void guarded(String source, Runnable collect) {
        try {
            collect.run();
        } catch (Throwable t) {
            XLog.once("collect " + source, t);
        }
    }

    static <T> T value(String source, Supplier<T> collect) {
        try {
            return collect.get();
        } catch (Throwable t) {
            XLog.once("collect " + source, t);
            return null;
        }
    }
}
