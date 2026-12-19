package dev.android.dynamicisland.island;

import dev.android.dynamicisland.island.profiling.IslandProfiler;
import dev.android.dynamicisland.island.profiling.Profiler;
import dev.android.dynamicisland.island.source.notifications.PeekSource;
import dev.android.dynamicisland.settings.ModuleSettings;

/** Gathers source items and arranges them into the island shape for one refresh. */
final class IslandRenderer {
    static final class Rendered {
        final IslandSources.Gathered gathered;
        final ItemLedger.Arrangement shape;

        Rendered(IslandSources.Gathered gathered, ItemLedger.Arrangement shape) {
            this.gathered = gathered;
            this.shape = shape;
        }
    }

    private final IslandSources sources;
    private final ItemLedger ledger;

    IslandRenderer(IslandSources sources, ItemLedger ledger) {
        this.sources = sources;
        this.ledger = ledger;
    }

    Rendered render(DirtySet.Drained dirty, long now) {
        Profiler p = IslandProfiler.refresh();
        p.push("gather");
        IslandSources.Gathered gathered = sources.gather(dirty);
        if (ModuleSettings.systemPopupStyle()) {
            // Native popup rows take precedence. Samsung's app-owned call mini-window has no heads-up row
            // on some builds; only that case needs the dedicated incoming-call fallback.
            gathered.items.removeIf(item -> item.incomingCall && item.sourceKey != null
                    && dev.android.dynamicisland.xposed.hooks.HeadsUpHooks.nativePopupPending(item.sourceKey));
            sources.source(PeekSource.class).dismiss(sources.source(PeekSource.class).showing());
            gathered.items.removeIf(item -> item.key.startsWith("peek:"));
        }
        p.pop();
        p.push("arrange");
        ItemLedger.Arrangement shape = ledger.arrange(gathered.items, gathered.hiddenByForeground, now);
        p.pop();
        return new Rendered(gathered, shape);
    }
}
