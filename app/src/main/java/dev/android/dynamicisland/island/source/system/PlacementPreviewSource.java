package dev.android.dynamicisland.island.source.system;

import android.content.Context;
import android.os.Handler;
import android.os.SystemClock;
import dev.android.dynamicisland.island.IslandText;
import dev.android.dynamicisland.island.graphics.GlyphIcon;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.source.IslandSource;
import dev.android.dynamicisland.island.source.SourceFrame;
import dev.android.dynamicisland.settings.ModuleSettings;
import java.util.List;

/** Shows a sample card while the position page of the settings app is open. */
public final class PlacementPreviewSource extends IslandSource {
    private static final long PREVIEW_RECHECK_MS = 2500;
    private final Handler main;
    private final Runnable recheck = this::notifyUpdated;

    public PlacementPreviewSource(Context ctx, Handler main) {
        super(ctx);
        this.main = main;
    }

    @Override
    public void collect(SourceFrame frame, List<IslandItem> out) {
        if (ModuleSettings.placementPreviewActive()) {
            out.add(sample());
            main.removeCallbacks(recheck);
            main.postDelayed(recheck, PREVIEW_RECHECK_MS);
        }
    }

    /** What the island shows while the position page of the settings app is open, so there is something to move. */
    private IslandItem sample() {
        IslandItem it = new IslandItem("preview:position");
        it.kind = IslandItem.Kind.EVENT;
        it.iconIsImage = false;
        it.title = IslandText.get(ctx, "island_island_position");
        it.subtitle = IslandText.get(ctx, "island_move_it_with_the_sliders");
        it.icon = GlyphIcon.of(GlyphIcon.Kind.HOTSPOT);
        it.accent = 0xFF3E91FF;
        it.trailing = IslandItem.Trailing.TEXT;
        it.trailingText = ModuleSettings.previewSampleLong()
                ? IslandText.get(ctx, "island_preview_a_long_text_stretches_the_pill_this_far")
                : IslandText.get(ctx, "island_preview");
        it.postTime = SystemClock.uptimeMillis();
        return it;
    }
}
