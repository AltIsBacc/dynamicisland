package dev.android.dynamicisland.island;

import dev.android.dynamicisland.island.source.IslandSource;
import dev.android.dynamicisland.island.source.UpdateSink;

/** Marks the changed source dirty and asks for a refresh. */
final class IslandUpdateDispatcher implements UpdateSink {
    private final DirtySet dirty;
    private final IslandRefreshScheduler scheduler;

    IslandUpdateDispatcher(DirtySet dirty, IslandRefreshScheduler scheduler) {
        this.dirty = dirty;
        this.scheduler = scheduler;
    }

    @Override
    public void onSourceUpdated(IslandSource source) {
        dirty.add(source);
        scheduler.request();
    }
}
