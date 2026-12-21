package dev.android.dynamicisland.island.source;

/** Receives update notifications from island sources. */
public interface UpdateSink {
    void onSourceUpdated(IslandSource source);
}
