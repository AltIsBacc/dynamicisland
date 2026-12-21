package dev.android.dynamicisland.island.profiling;

import java.util.function.Supplier;

/** Records nested timing sections of one kind of work. */
public interface Profiler {
    void startTick();
    void endTick();
    void push(String name);
    void push(Supplier<String> name);
    void pop();
    void popPush(String name);
}
