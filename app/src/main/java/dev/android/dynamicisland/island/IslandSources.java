package dev.android.dynamicisland.island;

import android.content.Context;
import android.os.Handler;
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
import dev.android.dynamicisland.island.source.system.PlacementPreviewSource;
import dev.android.dynamicisland.island.source.system.PrivacySource;
import dev.android.dynamicisland.island.source.system.TorchSource;
import dev.android.dynamicisland.island.source.system.UnlockSource;
import dev.android.dynamicisland.island.source.system.charging.ChargingSource;
import dev.android.dynamicisland.settings.ModuleSettings;
import dev.android.dynamicisland.xposed.hooks.HideDuplicated;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

    private static final class SourceOutput {
        final List<IslandItem> items = new ArrayList<>();
        final Set<String> hiddenByForeground = new HashSet<>();
        final Set<String> packages = new LinkedHashSet<>();
    }

    /** Sources that inspect the shared output list and must run on every gather pass. */
    private static final Set<Class<? extends IslandSource>> ALWAYS_COLLECT = Set.of(
            CallSource.class, RecorderNotificationSource.class, RuleSource.class,
            PromotedSource.class, ProgressSource.class);

    private interface Stage {
        String name();
        IslandSource source();
        void run(Gathered out);
    }

    private interface StageBody {
        void run(Gathered out);
    }

    private static Stage stage(String name, StageBody body) {
        return new Stage() {
            @Override public String name() { return name; }
            @Override public IslandSource source() { return null; }
            @Override public void run(Gathered out) { body.run(out); }
        };
    }

    private final Context ctx;
    private final Handler main;
    private final SourceContext sourceContext;
    private final IslandSourceRegistry registry = new IslandSourceRegistry();
    private final DirtySet dirty = new DirtySet();
    private final ForegroundApp foregroundApp;
    private final List<Stage> stages = new ArrayList<>();
    private final Map<IslandSource, SourceOutput> cache = new HashMap<>();
    private ForegroundApp.State lastForeground;
    final ProgressSource progress;
    final PromotedSource promoted;
    final PeekSource peeks;

    IslandSources(Context ctx, ClassLoader classLoader, Handler main, Runnable onChange) {
        this(ctx, classLoader, main, new IslandRefreshScheduler(main, onChange));
    }

    IslandSources(Context ctx, ClassLoader classLoader, Handler main, IslandRefreshScheduler scheduler) {
        this.ctx = ctx;
        this.main = main;
        sourceContext = new SourceContext(ctx);
        WhatsAppCallClock callClock = new WhatsAppCallClock();
        Context appContext = sourceContext.applicationContext();
        SourceContext appSourceContext = sourceContext.applicationScope();

        registry.register(new MediaSource(appContext, main));
        registry.register(new CastSource(appContext));
        OaSource ongoing = registry.register(new OaSource(appSourceContext, classLoader, callClock));
        progress = registry.register(new ProgressSource(appSourceContext, main));
        promoted = registry.register(new PromotedSource(appSourceContext, main));
        registry.register(new RecorderNotificationSource(appSourceContext));
        registry.register(new RuleSource(appSourceContext, main));
        peeks = registry.register(new PeekSource(appSourceContext, main));
        registry.register(new EventSource(appContext, main));
        registry.register(new ChargingSource(appContext, main));
        registry.register(new HeadsetSource(appContext, main));
        registry.register(new HotspotSource(appContext, main));
        registry.register(new UnlockSource(appContext, main));
        registry.register(new TorchSource(appContext, main));
        registry.register(new PlacementPreviewSource(appContext, main));
        registry.register(new PrivacySource(appContext, main));
        registry.register(new IncomingCallSource(appContext));
        registry.register(new CallSource(appContext, main, callClock));
        registry.addListener(new IslandUpdateDispatcher(dirty, scheduler));

        SourceLinks.wire(registry, main);
        foregroundApp = new ForegroundApp(appContext, ongoing::foregroundPackage);

        stages.add(stageOf(OaSource.class));
        stages.add(stage("drop transfers", out -> GatherPolicies.dropTransfersWhenDisabled(out.items)));
        stages.add(stageOf(MediaSource.class));
        stages.add(stage("music glow", out -> collectGlow(out)));
        stages.add(stageOf(CastSource.class));
        stages.add(stageOf(RecorderNotificationSource.class));
        stages.add(stageOf(EventSource.class));
        stages.add(stageOf(ChargingSource.class));
        stages.add(stageOf(HeadsetSource.class));
        stages.add(stageOf(HotspotSource.class));
        stages.add(stageOf(UnlockSource.class));
        stages.add(stage("drop stock charging", out ->
                GatherPolicies.dropStockCharging(out.items, source(ChargingSource.class))));
        stages.add(stageOf(TorchSource.class));
        stages.add(stageOf(PlacementPreviewSource.class));
        stages.add(stageOf(PrivacySource.class));
        stages.add(stageOf(PromotedSource.class));
        stages.add(stageOf(ProgressSource.class));
        stages.add(stageOf(RuleSource.class));
        stages.add(stageOf(CallSource.class));
        stages.add(stageOf(IncomingCallSource.class));
        stages.add(stageOf(PeekSource.class));
        stages.add(stage("drop stock torch", out ->
                GatherPolicies.dropStockTorch(out.items, source(TorchSource.class))));
    }

    private void collectGlow(Gathered out) {
        if (ModuleSettings.ambientGlow()) {
            out.glowSession = SourceGuard.value("music glow", () -> source(MediaSource.class).glowSession());
        }
    }

    private Stage stageOf(Class<? extends IslandSource> type) {
        IslandSource source = registry.get(type);
        return new Stage() {
            @Override public String name() { return source.id(); }
            @Override public IslandSource source() { return source; }
            @Override public void run(Gathered out) { }
        };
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

    Gathered gather(DirtySet.Drained drained) {
        Gathered out = new Gathered();
        boolean needForeground = lastForeground == null || drained.all;
        if (!needForeground) {
            for (IslandSource source : drained.sources) {
                if (source.dependsOnForeground()) {
                    needForeground = true;
                    break;
                }
            }
        }
        boolean foregroundChanged = false;
        if (needForeground) {
            IslandProfiler.refresh().push("foreground");
            ForegroundApp.State next = foregroundApp.read();
            IslandProfiler.refresh().pop();
            foregroundChanged = lastForeground == null
                    || !Objects.equals(lastForeground.packageName, next.packageName)
                    || lastForeground.confirmed != next.confirmed;
            lastForeground = next;
        }
        for (Stage stage : stages) {
            IslandSource source = stage.source();
            if (source != null) {
                collectSource(source, out, drained, foregroundChanged);
            } else {
                stage.run(out);
            }
        }

        IslandProfiler.refresh().push("merge");
        GatherPolicies.applyAccent(ctx, out.items);
        SwitchGate.apply(out.items);
        ItemDedupe.apply(out.items, HideDuplicated::copyKeysOf);
        IslandProfiler.refresh().pop();
        return out;
    }

    private void collectSource(IslandSource source, Gathered out, DirtySet.Drained drained, boolean foregroundChanged) {
        if (ALWAYS_COLLECT.contains(source.getClass())) {
            // These sources inspect the items earlier sources produced, so they run on the merged list every pass.
            SourceFrame frame = new SourceFrame(lastForeground.packageName, lastForeground.confirmed,
                    out.hiddenByForeground, out.packages);
            SourceGuard.guarded(source.id(), () -> source.collect(frame, out.items));
            return;
        }
        SourceOutput output = cache.get(source);
        boolean recollect = output == null
                || drained.all
                || drained.sources.contains(source)
                || (source.dependsOnForeground() && foregroundChanged);
        if (recollect) {
            SourceOutput fresh = new SourceOutput();
            SourceFrame frame = new SourceFrame(lastForeground.packageName, lastForeground.confirmed,
                    fresh.hiddenByForeground, fresh.packages);
            SourceGuard.guarded(source.id(), () -> source.collect(frame, fresh.items));
            output = fresh;
            cache.put(source, output);
        } else {
            IslandProfiler.refresh().push("cached/" + source.id());
            IslandProfiler.refresh().pop();
        }
        out.items.addAll(output.items);
        out.hiddenByForeground.addAll(output.hiddenByForeground);
        out.packages.addAll(output.packages);
    }

    <T extends dev.android.dynamicisland.island.source.IslandSource> T source(Class<T> type) {
        return registry.get(type);
    }

    IslandSourceRegistry registry() {
        return registry;
    }

    DirtySet dirty() {
        return dirty;
    }

}
