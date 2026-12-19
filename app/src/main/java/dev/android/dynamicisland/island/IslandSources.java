package dev.android.dynamicisland.island;

import android.content.Context;
import android.os.Handler;
import android.os.SystemClock;
import dev.android.dynamicisland.island.graphics.GlyphIcon;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.profiling.IslandProfiler;
import dev.android.dynamicisland.island.source.IslandSource;
import dev.android.dynamicisland.island.source.SourceContext;
import dev.android.dynamicisland.island.source.SourceFrame;
import dev.android.dynamicisland.island.source.calls.CallSource;
import dev.android.dynamicisland.island.source.calls.IncomingCallSource;
import dev.android.dynamicisland.island.source.calls.WhatsAppCallClock;
import dev.android.dynamicisland.island.source.media.CastSource;
import dev.android.dynamicisland.island.source.media.HeadsetSource;
import dev.android.dynamicisland.island.source.media.MediaSource;
import dev.android.dynamicisland.island.source.notifications.PeekSource;
import dev.android.dynamicisland.island.source.notifications.ProgressSource;
import dev.android.dynamicisland.island.source.notifications.PromotedSource;
import dev.android.dynamicisland.island.source.notifications.RecorderNotificationSource;
import dev.android.dynamicisland.island.source.notifications.RuleSource;
import dev.android.dynamicisland.island.source.notifications.ongoing.OaSource;
import dev.android.dynamicisland.island.source.system.EventSource;
import dev.android.dynamicisland.island.source.system.HotspotSource;
import dev.android.dynamicisland.island.source.system.PrivacySource;
import dev.android.dynamicisland.island.source.system.TorchSource;
import dev.android.dynamicisland.island.source.system.UnlockSource;
import dev.android.dynamicisland.island.source.system.charging.ChargingSource;
import dev.android.dynamicisland.settings.ModuleSettings;
import dev.android.dynamicisland.xposed.hooks.HideDuplicated;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Owns island sources and preserves their cross-category gathering order.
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

    private interface Stage {
        String name();
        void run(Gathered out, SourceFrame frame, ForegroundApp.State state);
    }

    private interface StageBody {
        void run(Gathered out, SourceFrame frame, ForegroundApp.State state);
    }

    private static Stage stage(String name, StageBody body) {
        return new Stage() {
            @Override public String name() { return name; }
            @Override public void run(Gathered out, SourceFrame frame, ForegroundApp.State state) {
                body.run(out, frame, state);
            }
        };
    }

    private static final long PREVIEW_RECHECK_MS = 2500;
    private final Context ctx;
    private final Handler main;
    private final Runnable onChange;
    private final SourceContext sourceContext;
    private final IslandSourceRegistry registry = new IslandSourceRegistry();
    private final ForegroundApp foregroundApp;
    private final List<Stage> stages = new ArrayList<>();
    final ProgressSource progress;
    final PromotedSource promoted;
    final PeekSource peeks;

    IslandSources(Context ctx, ClassLoader classLoader, Handler main, Runnable onChange) {
        this.ctx = ctx;
        this.main = main;
        this.onChange = onChange;
        sourceContext = new SourceContext(ctx);
        WhatsAppCallClock callClock = new WhatsAppCallClock();
        Context appContext = sourceContext.applicationContext();
        SourceContext appSourceContext = sourceContext.applicationScope();

        MediaSource media = registry.register(new MediaSource(appContext, main));
        CastSource cast = registry.register(new CastSource(appContext));
        OaSource ongoing = registry.register(new OaSource(appSourceContext, classLoader, callClock));
        progress = registry.register(new ProgressSource(appSourceContext, main));
        promoted = registry.register(new PromotedSource(appSourceContext, main));
        RecorderNotificationSource recorder = registry.register(new RecorderNotificationSource(appSourceContext));
        RuleSource rules = registry.register(new RuleSource(appSourceContext, main));
        peeks = registry.register(new PeekSource(appSourceContext, main));
        registry.register(new EventSource(appContext, main));
        registry.register(new ChargingSource(appContext, main));
        registry.register(new HeadsetSource(appContext, main));
        registry.register(new HotspotSource(appContext, main));
        registry.register(new UnlockSource(appContext, main));
        TorchSource torch = registry.register(new TorchSource(appContext, main));
        registry.register(new PrivacySource(appContext, main));
        registry.register(new IncomingCallSource(appContext));
        registry.register(new CallSource(appContext, main, callClock));
        registry.addListener(s -> onChange.run());

        media.setRecordingFilter(ongoing::isVoiceRecording);
        recorder.setLifecycleSession(cast::recorderLifecycle);
        Runnable rebuildShade = () -> main.post(HideDuplicated::rebuild);
        recorder.setOnShownChanged(rebuildShade);
        promoted.setOnShownChanged(rebuildShade);
        progress.setOnShownChanged(rebuildShade);
        rules.setOnShownChanged(rebuildShade);
        torch.onShownChanged = rebuildShade;
        foregroundApp = new ForegroundApp(appContext, ongoing::foregroundPackage);

        stages.add(stageOf(OaSource.class));
        stages.add(stage("drop transfers", (out, frame, state) -> {
            if (!ModuleSettings.progressNotifications()) {
                out.items.removeIf(item -> item.transfer);
            }
        }));
        stages.add(stageOf(MediaSource.class));
        stages.add(stage("music glow", (out, frame, state) -> {
            if (ModuleSettings.ambientGlow()) {
                out.glowSession = SourceGuard.value("music glow", () -> source(MediaSource.class).glowSession());
            }
        }));
        stages.add(stageOf(CastSource.class));
        stages.add(stageOf(RecorderNotificationSource.class));
        stages.add(stageOf(EventSource.class));
        stages.add(stageOf(ChargingSource.class));
        stages.add(stageOf(HeadsetSource.class));
        stages.add(stageOf(HotspotSource.class));
        stages.add(stageOf(UnlockSource.class));
        stages.add(stage("drop stock charging", (out, frame, state) -> {
            ChargingSource charging = source(ChargingSource.class);
            if (charging.isOffering() && ModuleSettings.stockChargingAnimation()) {
                out.items.removeIf(item -> "event:charging".equals(item.key));
            }
        }));
        stages.add(stageOf(TorchSource.class));
        stages.add(stage("placement preview", (out, frame, state) -> {
            if (ModuleSettings.placementPreviewActive()) {
                out.items.add(placementSample());
                main.removeCallbacks(onChange);
                main.postDelayed(onChange, PREVIEW_RECHECK_MS); // hide the sample when the page stops requesting it
            }
        }));
        stages.add(stageOf(PrivacySource.class));
        stages.add(stageOf(PromotedSource.class));
        stages.add(stageOf(ProgressSource.class));
        stages.add(stageOf(RuleSource.class));
        stages.add(stageOf(CallSource.class));
        stages.add(stageOf(IncomingCallSource.class));
        stages.add(stageOf(PeekSource.class));
        stages.add(stage("drop stock torch", (out, frame, state) -> {
            if (source(TorchSource.class).replacesStockNotification()) {
                out.items.removeIf(TorchSource::isStockItem);
            }
        }));
    }

    private Stage stageOf(Class<? extends IslandSource> type) {
        IslandSource source = registry.get(type);
        String name = source.id();
        return stage(name, (out, frame, state) ->
                SourceGuard.guarded(name, () -> source.collect(frame, out.items)));
    }

    List<String> stageNames() {
        List<String> names = new ArrayList<>();
        for (Stage stage : stages) names.add(stage.name());
        return names;
    }

    /** Starts listeners; failures remain isolated to the same groups as before. */
    void start(Runnable onChange) {
        source(MediaSource.class).start();
        syncOptionalSources();
        try {
            source(EventSource.class).start();
            source(TorchSource.class).start();
            source(PrivacySource.class).start();
        } catch (Throwable t) {
            dev.android.dynamicisland.xposed.XLog.e("event islands failed to start", t);
        }
    }

    void syncOptionalSources() {
        SourceGuard.guarded("charging settings", () -> source(ChargingSource.class).syncSettings());
        SourceGuard.guarded("headset settings", () -> source(HeadsetSource.class).syncSettings());
        SourceGuard.guarded("hotspot settings", () -> source(HotspotSource.class).syncSettings());
    }

    /** Cheap vendor-cache query for ordinary banner scans; gather resolves the actual task once per pass. */
    String foregroundPackage() {
        return source(OaSource.class).foregroundPackage();
    }

    Gathered gather() {
        Gathered out = new Gathered();
        IslandProfiler.refresh().push("foreground");
        ForegroundApp.State state = foregroundApp.read();
        IslandProfiler.refresh().pop();
        SourceFrame frame = new SourceFrame(state.packageName, state.confirmed, out.hiddenByForeground, out.packages);
        for (Stage stage : stages) {
            stage.run(out, frame, state);
        }

        IslandProfiler.refresh().push("merge");
        if (ModuleSettings.accentSystem()) ModuleSettings.refreshSystemAccent(ctx);
        int accent = ModuleSettings.accentOverride();
        for (IslandItem item : out.items) {
            item.customAccent = accent != 0 && !item.isMedia
                    ? dev.android.dynamicisland.island.graphics.Colors.readableOnBlack(accent) : 0;
        }
        SwitchGate.apply(out.items);
        ItemDedupe.apply(out.items, HideDuplicated::copyKeysOf);
        IslandProfiler.refresh().pop();
        return out;
    }

    <T extends dev.android.dynamicisland.island.source.IslandSource> T source(Class<T> type) {
        return registry.get(type);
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
