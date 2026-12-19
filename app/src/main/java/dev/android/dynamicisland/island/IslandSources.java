package dev.android.dynamicisland.island;

import android.content.Context;
import android.os.Handler;
import android.os.SystemClock;
import dev.android.dynamicisland.island.graphics.GlyphIcon;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.source.calls.WhatsAppCallClock;
import dev.android.dynamicisland.island.source.SourceContext;
import dev.android.dynamicisland.settings.ModuleSettings;
import dev.android.dynamicisland.xposed.hooks.HideDuplicated;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Coordinates source groups and preserves their cross-category gathering order.
 * Each group owns construction and collection for one source responsibility.
 */
final class IslandSources {
    /** What one gathering pass produced. */
    static final class Gathered {
        final List<IslandItem> items = new ArrayList<>();
        IslandItem glowSession;
        /** Keys of items a source left out because their app is in the foreground. */
        final Set<String> hiddenByForeground = new HashSet<>();
        /** Packages whose chips the launcher should animate into the island. */
        final Set<String> packages = new LinkedHashSet<>();
    }

    private static final long PREVIEW_RECHECK_MS = 2500;
    private final Context ctx;
    private final Handler main;
    private final Runnable onChange;
    private final SourceContext sourceContext;
    final NotificationSourceGroup notifications;
    final MediaSourceGroup media;
    final SystemSourceGroup system;
    final CallSourceGroup calls;
    private final ForegroundApp foregroundApp;

    IslandSources(Context ctx, ClassLoader classLoader, Handler main, Runnable onChange) {
        this.ctx = ctx;
        this.main = main;
        this.onChange = onChange;
        sourceContext = new SourceContext(ctx);
        WhatsAppCallClock callClock = new WhatsAppCallClock();
        media = new MediaSourceGroup(sourceContext, main, onChange);
        notifications = new NotificationSourceGroup(sourceContext, classLoader, main, onChange, callClock, media.cast);
        media.setRecordingFilter(notifications.ongoing::isVoiceRecording);
        foregroundApp = new ForegroundApp(sourceContext.applicationContext(), notifications.ongoing::foregroundPackage);
        system = new SystemSourceGroup(sourceContext, main, onChange);
        calls = new CallSourceGroup(sourceContext, main, onChange, callClock);
    }

    /** Starts listeners; failures remain isolated to the same groups as before. */
    void start(Runnable onChange) {
        media.start();
        system.syncOptionalSources();
        system.start();
        notifications.ongoing.onChanged = onChange;
    }

    void syncOptionalSources() {
        system.syncOptionalSources();
    }

    /** Cheap vendor-cache query for ordinary banner scans; gather resolves the actual task once per pass. */
    String foregroundPackage() {
        return notifications.ongoing.foregroundPackage();
    }

    Gathered gather() {
        Gathered out = new Gathered();
        ForegroundApp.State state = foregroundApp.read();
        String foreground = state.packageName;

        notifications.collectOngoing(out.items, out.hiddenByForeground, out.packages, foreground, state.confirmed);
        if (!ModuleSettings.progressNotifications()) {
            out.items.removeIf(item -> item.transfer);
        }
        media.collectMedia(out.items, foreground, state.confirmed, out.hiddenByForeground, out.packages);
        if (ModuleSettings.ambientGlow()) out.glowSession = media.collectGlow();
        media.collectCast(out.items);
        notifications.collectRecorder(out.items);
        system.collectDeviceEvents(out.items);
        system.removeChargingPopupWhenStockAnimationIsEnabled(out.items);
        system.collectTorch(out.items);
        if (ModuleSettings.placementPreviewActive()) {
            out.items.add(placementSample());
            main.removeCallbacks(onChange);
            main.postDelayed(onChange, PREVIEW_RECHECK_MS); // hide the sample when the page stops requesting it
        }
        system.collectPrivacy(out.items, foreground);
        notifications.collectLiveNotifications(out.items, foreground);
        calls.collect(out.items, foreground);
        notifications.collectPeeks(out.items);
        system.removeStockTorchNotification(out.items);

        if (ModuleSettings.accentSystem()) ModuleSettings.refreshSystemAccent(ctx);
        int accent = ModuleSettings.accentOverride();
        for (IslandItem item : out.items) {
            item.customAccent = accent != 0 && !item.isMedia
                    ? dev.android.dynamicisland.island.graphics.Colors.readableOnBlack(accent) : 0;
        }
        SwitchGate.apply(out.items);
        ItemDedupe.apply(out.items, HideDuplicated::copyKeysOf);
        return out;
    }

    /** What the island shows while the position page of the settings app is open, so there is something to move. */
    private IslandItem placementSample() {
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
