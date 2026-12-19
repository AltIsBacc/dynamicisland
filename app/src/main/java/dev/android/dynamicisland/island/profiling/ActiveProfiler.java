package dev.android.dynamicisland.island.profiling;

import dev.android.dynamicisland.xposed.XLog;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/** Collects section timings on the thread that started the tick. */
public final class ActiveProfiler implements Profiler {
    private static final int WINDOW_TICKS = 100;

    private static final class Frame {
        final String path;
        final long started;

        Frame(String path, long started) {
            this.path = path;
            this.started = started;
        }
    }

    private static final class TickStat {
        long nanos;
        int calls;
    }

    private static final class WindowStat {
        long nanos;
        long calls;
        long maxTickNanos;
    }

    private final String rootName;
    private final LongSupplier nanoClock;
    private volatile Thread owner;
    private final ArrayDeque<Frame> stack = new ArrayDeque<>();
    private final Map<String, TickStat> tick = new HashMap<>();
    private final Map<String, WindowStat> window = new LinkedHashMap<>();
    private int windowTicks;
    private long tickStart;
    private boolean ticking;
    private boolean unbalanced;
    private volatile ProfileResults results;

    public ActiveProfiler(String rootName, LongSupplier nanoClock) {
        this.rootName = rootName;
        this.nanoClock = nanoClock;
    }

    private boolean active() {
        return ticking && owner == Thread.currentThread();
    }

    @Override
    public void startTick() {
        if (owner == null) {
            synchronized (this) {
                if (owner == null) owner = Thread.currentThread();
            }
        }
        if (owner != Thread.currentThread()) return;
        stack.clear();
        tick.clear();
        unbalanced = false;
        tickStart = nanoClock.getAsLong();
        stack.push(new Frame(rootName, tickStart));
        ticking = true;
    }

    @Override
    public void endTick() {
        if (owner != Thread.currentThread() || !ticking) return;
        ticking = false;
        if (unbalanced || stack.size() != 1) {
            stack.clear();
            tick.clear();
            unbalanced = false;
            XLog.once("profiler unbalanced", new IllegalStateException("unbalanced profiler sections in " + rootName));
            return;
        }
        long now = nanoClock.getAsLong();
        Frame root = stack.pop();
        long rootNanos = Math.max(0, now - root.started);
        TickStat rootStat = tick.get(rootName);
        if (rootStat == null) {
            rootStat = new TickStat();
            tick.put(rootName, rootStat);
        }
        rootStat.nanos += rootNanos;
        rootStat.calls++;
        fold();
        stack.clear();
        tick.clear();
    }

    private void fold() {
        for (Map.Entry<String, TickStat> entry : tick.entrySet()) {
            WindowStat stat = window.get(entry.getKey());
            if (stat == null) {
                stat = new WindowStat();
                window.put(entry.getKey(), stat);
            }
            TickStat tickStat = entry.getValue();
            stat.nanos += tickStat.nanos;
            stat.calls += tickStat.calls;
            if (tickStat.nanos > stat.maxTickNanos) stat.maxTickNanos = tickStat.nanos;
        }
        windowTicks++;
        if (windowTicks >= WINDOW_TICKS) {
            Map<String, ProfileResults.Data> copy = new HashMap<>();
            for (Map.Entry<String, WindowStat> entry : window.entrySet()) {
                WindowStat stat = entry.getValue();
                copy.put(entry.getKey(), new ProfileResults.Data(stat.nanos, stat.calls, stat.maxTickNanos));
            }
            results = new ProfileResults(rootName, copy);
            window.clear();
            windowTicks = 0;
        }
    }

    @Override
    public void push(String name) {
        if (!active()) return;
        Frame parent = stack.peek();
        if (parent == null) {
            unbalanced = true;
            return;
        }
        stack.push(new Frame(parent.path + "/" + name, nanoClock.getAsLong()));
    }

    @Override
    public void push(Supplier<String> name) {
        if (!active()) return;
        push(name.get());
    }

    @Override
    public void pop() {
        if (!active()) return;
        if (stack.size() <= 1) {
            unbalanced = true;
            return;
        }
        Frame frame = stack.pop();
        long elapsed = Math.max(0, nanoClock.getAsLong() - frame.started);
        TickStat stat = tick.get(frame.path);
        if (stat == null) {
            stat = new TickStat();
            tick.put(frame.path, stat);
        }
        stat.nanos += elapsed;
        stat.calls++;
    }

    @Override
    public void popPush(String name) {
        if (!active()) return;
        pop();
        push(name);
    }

    /** The last frozen window, or null before 100 ticks. */
    public ProfileResults results() {
        return results;
    }
}
