package dev.android.dynamicisland.island.source.media;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import android.app.Application;
import android.bluetooth.BluetoothDevice;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import dev.android.dynamicisland.island.graphics.GlyphIcon;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.view.IslandView;
import java.io.File;
import java.util.LinkedHashSet;
import java.util.List;
import org.junit.Test;
import org.junit.experimental.categories.Category;
import dev.android.dynamicisland.testutil.RenderCapture;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35)
public class MediaOutputTest {
    static {
        // icons play as animations; draw their finished frame so renders do not depend on the clock
        dev.android.dynamicisland.island.graphics.GlyphIcon.setPlaybackFrozen(true);
    }

    private final Application app = RuntimeEnvironment.getApplication();

    @Test
    public void matchingBluetoothAddressesBeatDuplicateNamesAndAmbiguityHasNoBatteryGuess() {
        var adapter = android.bluetooth.BluetoothAdapter.getDefaultAdapter();
        BluetoothDevice other = adapter.getRemoteDevice("00:11:22:33:44:55");
        BluetoothDevice active = adapter.getRemoteDevice("00:11:22:33:44:66");
        org.robolectric.Shadows.shadowOf(other).setName("Same name");
        org.robolectric.Shadows.shadowOf(active).setName("Same name");
        org.robolectric.Shadows.shadowOf(other).setConnected(true);
        org.robolectric.Shadows.shadowOf(active).setConnected(true);
        var devices = new LinkedHashSet<>(List.of(other, active));
        assertSame(active, OutputSource.selectBluetooth(devices, "Same name", active.getAddress()));
        assertNull(OutputSource.selectBluetooth(devices, "Same name", null));
        assertNull(OutputSource.selectBluetooth(devices, "Same name", "00:00:00:00:00:00"));
        org.robolectric.Shadows.shadowOf(other).setConnected(false);
        assertSame(active, OutputSource.selectBluetooth(devices, "Same name", null));
    }

    @Category(RenderCapture.class) @Test
    public void renderMusicCardWithOutputDevice() throws Exception {
        IslandItem it = new IslandItem("media");
        it.isMedia = true;
        it.kind = IslandItem.Kind.MEDIA;
        it.playing = true;
        it.trailing = IslandItem.Trailing.WAVEFORM;
        it.title = "Midnight City";
        it.subtitle = "M83";
        it.accent = 0xFFFF6B6B;
        Bitmap b = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888);
        new Canvas(b).drawColor(0xFF6A1B9A);
        Drawable art = new BitmapDrawable(app.getResources(), b);
        it.art = b;
        it.icon = art;
        it.cardImage = art;
        it.mediaDuration = 243_000;
        it.mediaPosition = 90_000;
        it.mediaPositionUpdateTime = SystemClock.elapsedRealtime();
        it.mediaOutput = "Galaxy Buds3 Pro";
        it.mediaOutputIcon = GlyphIcon.of(GlyphIcon.Kind.HEADPHONES);
        it.mediaOutputBattery = 82;
        IslandView view = new IslandView(app, null);
        float w = 360f * app.getResources().getDisplayMetrics().density;
        float h = view.shadeCardHeight(it, w);
        Bitmap out = Bitmap.createBitmap(Math.round(w), Math.round(h), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(0xFF1B1B1F);
        view.drawShadeCard(c, it, w);
        File dir = new File("build/render");
        dir.mkdirs();
        RenderCapture.write(out, new File(dir, "media_output.png"));
        assertNotNull(out);
    }
}
