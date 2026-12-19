package dev.android.dynamicisland.island;

import android.content.Context;
import android.os.Handler;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.source.calls.WhatsAppCallClock;
import dev.android.dynamicisland.island.source.SourceContext;
import dev.android.dynamicisland.island.source.media.CastSource;
import dev.android.dynamicisland.island.source.notifications.PeekSource;
import dev.android.dynamicisland.island.source.notifications.ProgressSource;
import dev.android.dynamicisland.island.source.notifications.PromotedSource;
import dev.android.dynamicisland.island.source.notifications.RecorderNotificationSource;
import dev.android.dynamicisland.island.source.notifications.RuleSource;
import dev.android.dynamicisland.island.source.notifications.ongoing.OaSource;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/** Owns notification-backed sources and their notification-specific lifecycle. */
final class NotificationSourceGroup {
    final OaSource ongoing;
    final ProgressSource progress;
    final PromotedSource promoted;
    final RecorderNotificationSource recorder;
    final RuleSource rules;
    final PeekSource peeks;

    NotificationSourceGroup(SourceContext sourceContext, ClassLoader classLoader, Handler main, Runnable onChange,
                            WhatsAppCallClock callClock, CastSource cast) {
        Context context = sourceContext.applicationContext();
        ongoing = new OaSource(context, classLoader, callClock);
        progress = new ProgressSource(context, main, onChange);
        promoted = new PromotedSource(context, main, onChange);
        recorder = new RecorderNotificationSource(context, onChange);
        recorder.setLifecycleSession(cast::recorderLifecycle);
        recorder.setOnShownChanged(() -> main.post(dev.android.dynamicisland.xposed.hooks.HideDuplicated::rebuild));
        promoted.setOnShownChanged(() -> main.post(dev.android.dynamicisland.xposed.hooks.HideDuplicated::rebuild));
        rules = new RuleSource(context, main, onChange);
        progress.setOnShownChanged(() -> main.post(dev.android.dynamicisland.xposed.hooks.HideDuplicated::rebuild));
        rules.setOnShownChanged(() -> main.post(dev.android.dynamicisland.xposed.hooks.HideDuplicated::rebuild));
        peeks = new PeekSource(context, main, onChange);
    }

    void collectOngoing(List<IslandItem> items, Set<String> hiddenByForeground, Collection<String> packages,
                        String foreground, boolean confirmedForeground) {
        SourceGuard.guarded("live notifications", () -> ongoing.collect(
                items, hiddenByForeground, packages, foreground, confirmedForeground));
    }

    void collectRecorder(List<IslandItem> items) {
        SourceGuard.guarded("recorder notification", () -> recorder.collect(items));
    }

    void collectLiveNotifications(List<IslandItem> items, String foreground) {
        SourceGuard.guarded("live notifications", () -> promoted.collect(items, foreground));
        SourceGuard.guarded("progress", () -> progress.collect(items, foreground));
        SourceGuard.guarded("rules", () -> rules.collect(items, foreground));
    }

    void collectPeeks(List<IslandItem> items) {
        SourceGuard.guarded("peeks", () -> peeks.collect(items));
    }
}
