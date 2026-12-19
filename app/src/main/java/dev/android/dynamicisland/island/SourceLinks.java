package dev.android.dynamicisland.island;

import android.os.Handler;
import dev.android.dynamicisland.island.source.media.CastSource;
import dev.android.dynamicisland.island.source.media.MediaSource;
import dev.android.dynamicisland.island.source.notifications.PromotedSource;
import dev.android.dynamicisland.island.source.notifications.ProgressSource;
import dev.android.dynamicisland.island.source.notifications.RecorderNotificationSource;
import dev.android.dynamicisland.island.source.notifications.RuleSource;
import dev.android.dynamicisland.island.source.notifications.ongoing.OaSource;
import dev.android.dynamicisland.island.source.system.TorchSource;
import dev.android.dynamicisland.xposed.hooks.HideDuplicated;

/** Cross-source wiring done after registration. */
final class SourceLinks {
    private SourceLinks() { }

    static void wire(IslandSourceRegistry registry, Handler main) {
        MediaSource media = registry.get(MediaSource.class);
        CastSource cast = registry.get(CastSource.class);
        OaSource ongoing = registry.get(OaSource.class);
        ProgressSource progress = registry.get(ProgressSource.class);
        PromotedSource promoted = registry.get(PromotedSource.class);
        RecorderNotificationSource recorder = registry.get(RecorderNotificationSource.class);
        RuleSource rules = registry.get(RuleSource.class);
        TorchSource torch = registry.get(TorchSource.class);

        media.setRecordingFilter(ongoing::isVoiceRecording);
        recorder.setLifecycleSession(cast::recorderLifecycle);
        Runnable rebuildShade = () -> main.post(HideDuplicated::rebuild);
        recorder.setOnShownChanged(rebuildShade);
        promoted.setOnShownChanged(rebuildShade);
        progress.setOnShownChanged(rebuildShade);
        rules.setOnShownChanged(rebuildShade);
        torch.onShownChanged = rebuildShade;
    }
}
