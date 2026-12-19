package dev.android.dynamicisland.island;

import android.content.Context;
import android.os.Handler;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.source.SourceContext;
import dev.android.dynamicisland.island.source.media.CastSource;
import dev.android.dynamicisland.island.source.media.MediaSource;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;

/** Owns media playback and cast sources. */
final class MediaSourceGroup {
    final MediaSource playback;
    final CastSource cast;

    MediaSourceGroup(SourceContext sourceContext, Handler main, Runnable onChange) {
        Context context = sourceContext.applicationContext();
        playback = new MediaSource(context, main, onChange);
        cast = new CastSource(context);
    }

    void setRecordingFilter(BiPredicate<String, Integer> filter) {
        playback.setRecordingFilter(filter);
    }

    void start() {
        playback.start();
    }

    void collectMedia(List<IslandItem> items, String foreground, boolean confirmedForeground,
                      Set<String> hiddenByForeground, Collection<String> packages) {
        SourceGuard.guarded("media", () -> playback.collect(
                items, foreground, confirmedForeground, hiddenByForeground, packages));
    }

    IslandItem collectGlow() {
        return SourceGuard.value("music glow", playback::glowSession);
    }

    void collectCast(List<IslandItem> items) {
        SourceGuard.guarded("cast", () -> cast.collect(items));
    }
}
