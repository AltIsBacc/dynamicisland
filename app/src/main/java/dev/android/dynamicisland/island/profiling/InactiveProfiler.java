package dev.android.dynamicisland.island.profiling;

import java.util.function.Supplier;

/** A profiler that does nothing and allocates nothing. */
public enum InactiveProfiler implements Profiler {
    INSTANCE;

    @Override public void startTick() { }
    @Override public void endTick() { }
    @Override public void push(String name) { }
    @Override public void push(Supplier<String> name) { }
    @Override public void pop() { }
    @Override public void popPush(String name) { }
}
