package dev.android.dynamicisland.island;

import android.content.Context;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.source.system.TorchSource;
import dev.android.dynamicisland.island.source.system.charging.ChargingSource;
import dev.android.dynamicisland.settings.ModuleSettings;
import java.util.List;

/** Gather policies that filter or adjust items after the source stages ran. */
final class GatherPolicies {
    private GatherPolicies() { }

    static void dropTransfersWhenDisabled(List<IslandItem> items) {
        if (!ModuleSettings.progressNotifications()) {
            items.removeIf(item -> item.transfer);
        }
    }

    static void dropStockCharging(List<IslandItem> items, ChargingSource charging) {
        if (charging.isOffering() && ModuleSettings.stockChargingAnimation()) {
            items.removeIf(item -> "event:charging".equals(item.key));
        }
    }

    static void dropStockTorch(List<IslandItem> items, TorchSource torch) {
        if (torch.replacesStockNotification()) {
            items.removeIf(TorchSource::isStockItem);
        }
    }

    static void applyAccent(Context ctx, List<IslandItem> items) {
        if (ModuleSettings.accentSystem()) ModuleSettings.refreshSystemAccent(ctx);
        int accent = ModuleSettings.accentOverride();
        for (IslandItem item : items) {
            item.customAccent = accent != 0 && !item.isMedia
                    ? dev.android.dynamicisland.island.graphics.Colors.readableOnBlack(accent) : 0;
        }
    }
}
