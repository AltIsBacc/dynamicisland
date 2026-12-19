package dev.android.dynamicisland.island;

import android.content.Context;
import android.os.Handler;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.source.SourceContext;
import dev.android.dynamicisland.island.source.media.HeadsetSource;
import dev.android.dynamicisland.island.source.system.EventSource;
import dev.android.dynamicisland.island.source.system.HotspotSource;
import dev.android.dynamicisland.island.source.system.PrivacySource;
import dev.android.dynamicisland.island.source.system.TorchSource;
import dev.android.dynamicisland.island.source.system.UnlockSource;
import dev.android.dynamicisland.island.source.system.charging.ChargingSource;
import dev.android.dynamicisland.settings.ModuleSettings;
import java.util.List;

/** Owns device and system-state sources. */
final class SystemSourceGroup {
    final EventSource events;
    final ChargingSource charging;
    final HeadsetSource headset;
    final HotspotSource hotspot;
    final UnlockSource unlock;
    final TorchSource torch;
    final PrivacySource privacy;

    SystemSourceGroup(SourceContext sourceContext, Handler main, Runnable onChange) {
        Context context = sourceContext.applicationContext();
        events = new EventSource(context, main, onChange);
        charging = new ChargingSource(context, main, onChange);
        headset = new HeadsetSource(context, main, onChange);
        hotspot = new HotspotSource(context, main, onChange);
        unlock = new UnlockSource(context, main, onChange);
        torch = new TorchSource(context, main, onChange);
        privacy = new PrivacySource(context, main, onChange);
        torch.onShownChanged = () -> main.post(dev.android.dynamicisland.xposed.hooks.HideDuplicated::rebuild);
    }

    void start() {
        try {
            events.start();
            torch.start();
            privacy.start();
        } catch (Throwable t) {
            dev.android.dynamicisland.xposed.XLog.e("event islands failed to start", t);
        }
    }

    void syncOptionalSources() {
        SourceGuard.guarded("charging settings", charging::syncSettings);
        SourceGuard.guarded("headset settings", headset::syncSettings);
        SourceGuard.guarded("hotspot settings", hotspot::syncSettings);
    }

    void collectDeviceEvents(List<IslandItem> items) {
        SourceGuard.guarded("events", () -> events.collect(items));
        SourceGuard.guarded("charging info", () -> charging.collect(items));
        SourceGuard.guarded("headset", () -> headset.collect(items));
        SourceGuard.guarded("hotspot", () -> hotspot.collect(items));
        SourceGuard.guarded("unlock notice", () -> unlock.collect(items));
    }

    void removeChargingPopupWhenStockAnimationIsEnabled(List<IslandItem> items) {
        // The wide charging popup comes first even with the details card on, and the card follows it.
        // With Samsung's own effect shown the card replaces the popup, as before.
        if (charging.isOffering() && ModuleSettings.stockChargingAnimation()) {
            items.removeIf(item -> "event:charging".equals(item.key));
        }
    }

    void collectTorch(List<IslandItem> items) {
        SourceGuard.guarded("torch", () -> torch.collect(items));
    }

    void collectPrivacy(List<IslandItem> items, String foreground) {
        SourceGuard.guarded("privacy", () -> privacy.collect(items, foreground));
    }

    void removeStockTorchNotification(List<IslandItem> items) {
        if (torch.replacesStockNotification()) {
            // System UI's own flashlight notification would show next to the brightness card.
            items.removeIf(TorchSource::isStockItem);
        }
    }
}
