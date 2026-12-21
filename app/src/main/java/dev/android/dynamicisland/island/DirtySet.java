package dev.android.dynamicisland.island;

import dev.android.dynamicisland.island.source.IslandSource;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/** Tracks which sources changed since the last refresh. */
final class DirtySet {
    static final class Drained {
        final boolean all;
        final Set<IslandSource> sources;

        Drained(boolean all, Set<IslandSource> sources) {
            this.all = all;
            this.sources = sources;
        }
    }

    private final Set<IslandSource> sources = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean all = new AtomicBoolean(true);

    void add(IslandSource source) {
        sources.add(source);
    }

    void markAll() {
        all.set(true);
    }

    Drained drain() {
        boolean wasAll = all.getAndSet(false);
        Set<IslandSource> drained = ConcurrentHashMap.newKeySet();
        for (IslandSource source : sources) {
            if (sources.remove(source)) {
                drained.add(source);
            }
        }
        return new Drained(wasAll, drained);
    }
}
