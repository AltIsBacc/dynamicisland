package dev.android.dynamicisland.island;

import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class GatherOrderTest {
    @Test
    public void gatherStagesRunInDocumentedOrder() {
        Context app = RuntimeEnvironment.getApplication();
        IslandSources sources = new IslandSources(app, getClass().getClassLoader(),
                new Handler(Looper.getMainLooper()), () -> { });

        assertEquals(List.of(
                "OaSource",
                "drop transfers",
                "MediaSource",
                "music glow",
                "CastSource",
                "RecorderNotificationSource",
                "EventSource",
                "ChargingSource",
                "HeadsetSource",
                "HotspotSource",
                "UnlockSource",
                "drop stock charging",
                "TorchSource",
                "PlacementPreviewSource",
                "PrivacySource",
                "PromotedSource",
                "ProgressSource",
                "RuleSource",
                "CallSource",
                "IncomingCallSource",
                "PeekSource",
                "drop stock torch"
        ), sources.stageNames());
    }
}
