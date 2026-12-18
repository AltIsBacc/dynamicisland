package dev.android.dynamicisland.island;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import dev.android.dynamicisland.island.feedback.AudioLevels;
import dev.android.dynamicisland.island.graphics.GlyphIcon;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.view.IslandHost;
import dev.android.dynamicisland.island.window.IslandWindow;
import dev.android.dynamicisland.settings.ModuleSettings;
import java.time.Duration;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

/** Cards opened beside a side camera come from the pill there, and touches on that edge reach the island. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w800dp-h360dp-land-mdpi")
public class SideCameraPopupTest {
    private final IslandPlacement[] placement = new IslandPlacement[1];

    /** Forwards the island's expand reports to the placement, as the controller does. */
    private final IslandHost host = new IslandHost() {
        @Override public boolean hasMinimized() { return false; }
        @Override public void onCycle(int direction) { }
        @Override public void onExpandedChanged(boolean expanded) { placement[0].onExpandedChanged(expanded); }
        @Override public void onIslandFrame() { if (placement[0] != null) placement[0].onFrame(); }
        @Override public void onItemAction(IslandItem item, IslandItem.Action action) { }
        @Override public void onMinimize(IslandItem item) { }
        @Override public void onOpenItem(IslandItem item, RectF from) { }
        @Override public void onRestore() { }
        @Override public void onShadeDragEvent(MotionEvent event) { }
        @Override public void onShadeDragStart(float downX, float downY, long downTime) { }
        @Override public boolean onShadeFade(float alpha, float scale, float pivotX, float pivotY) { return false; }
        @Override public void onWindowHeightNeeded(int heightPx) { }
        @Override public AudioLevels audio() { return levels; }
    };
    private final AudioLevels levels = new AudioLevels();

    private IslandWindow window() {
        placement[0] = new IslandPlacement(RuntimeEnvironment.getApplication(), new Handler(Looper.getMainLooper()),
                getClass().getClassLoader(), host, new IslandWindow.Listener() {
                    @Override public void onWindowConfigurationChanged() { }
                    @Override public void onWindowInsetsChanged() { }
                }, new AudioLevels());
        placement[0].ensureWindow(true);
        IslandWindow window = placement[0].window();
        window.view.setSuppressed(false);
        window.view.setGeometry(360, 185, 35, 22, false);
        window.setSideways(IslandWindow.SIDE_LEFT);
        ReflectionHelpers.setField(placement[0], "sideHoleX", 35f);
        ReflectionHelpers.setField(placement[0], "sideHoleY", 175f);
        ReflectionHelpers.setField(placement[0], "sideHoleR", 11f);
        ReflectionHelpers.setField(placement[0], "sideScreenW", 800);
        ReflectionHelpers.setField(placement[0], "sideScreenH", 360);
        return window;
    }

    private static void frames(IslandWindow window, int count, int width) {
        View root = ReflectionHelpers.getField(window, "root");
        for (int i = 0; i < count; i++) {
            root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, width, 360);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16));
            window.view.doFrame(SystemClock.uptimeMillis() * 1_000_000L);
        }
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, width, 360);
    }

    private static void tap(IslandWindow window, float x, float y) {
        View root = ReflectionHelpers.getField(window, "root");
        long now = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent up = MotionEvent.obtain(now, now + 20, MotionEvent.ACTION_UP, x, y, 0);
        root.dispatchTouchEvent(down);
        root.dispatchTouchEvent(up);
    }

    private static IslandItem item(String key, String title) {
        IslandItem it = new IslandItem(key);
        it.kind = IslandItem.Kind.LIVE;
        it.title = title;
        it.icon = GlyphIcon.of(GlyphIcon.Kind.BELL);
        it.trailing = IslandItem.Trailing.NONE;
        return it;
    }

    private static float spring(Object card, String name) {
        return (float) ReflectionHelpers.callInstanceMethod(ReflectionHelpers.getField(card, name), "value");
    }

    @Test public void openCardsGrowOutOfThePillAtTheCamera() {
        GlyphIcon.setPlaybackFrozen(true);
        try {
            IslandWindow window = window();
            window.view.setItems(List.of(item("timer", "Stopwatch")));
            frames(window, 30, 68);
            ReflectionHelpers.callInstanceMethod(ReflectionHelpers.getField(window.view, "director"), "expand",
                    ReflectionHelpers.ClassParameter.from(List.class, List.of(item("timer", "Stopwatch"))),
                    ReflectionHelpers.ClassParameter.from(long.class, 0L));
            assertTrue(window.isUprightWhileOpen());
            assertEquals("still turned while the window is the narrow one at the edge", -90f,
                    ((View) ReflectionHelpers.getField(window, "turner")).getRotation(), 0f);

            // the window now covers the screen: the island turns upright before the cards move
            View root = ReflectionHelpers.getField(window, "root");
            root.measure(View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, 800, 360);
            assertEquals(0f, ((View) ReflectionHelpers.getField(window, "turner")).getRotation(), 0f);
            float dx = ReflectionHelpers.getField(placement[0], "openOffsetX");
            float dy = ReflectionHelpers.getField(placement[0], "openOffsetY");
            Object card = ((List<?>) ReflectionHelpers.getField(ReflectionHelpers.getField(window.view, "scene"), "cards")).get(0);
            float cx = spring(card, "cx"), cy = spring(card, "cy");
            float w = spring(card, "w"), h = spring(card, "h");
            // the card starts as the standing pill drawn at the camera (35, 175)
            assertEquals("starts at the camera on the screen, x: " + (cx + dx), 35f, cx + dx, 2f);
            assertEquals("starts at the camera on the screen, y: " + (cy + dy), 175f, cy + dy, 2f);
            assertTrue("starts as the standing pill: " + w + "x" + h, h > w * 1.5f);

            frames(window, 60, 800);
            float settledCx = spring(card, "cx");
            assertTrue("settles beside the camera: " + (settledCx + dx), settledCx + dx > 200f);
            assertTrue("and becomes the wide card: " + spring(card, "w"), spring(card, "w") > 200f);
        } finally {
            GlyphIcon.setPlaybackFrozen(false);
        }
    }

    @Test public void aTouchLeftOfTheMovedFrameClosesTheOpenCards() {
        GlyphIcon.setPlaybackFrozen(true);
        try {
            IslandWindow window = window();
            IslandItem timer = item("timer", "Stopwatch");
            window.view.setItems(List.of(timer));
            frames(window, 30, 68);
            ReflectionHelpers.callInstanceMethod(ReflectionHelpers.getField(window.view, "director"), "expand",
                    ReflectionHelpers.ClassParameter.from(List.class, List.of(timer)),
                    ReflectionHelpers.ClassParameter.from(long.class, 0L));
            frames(window, 60, 800);
            assertTrue(window.view.isExpanded());
            float dx = ReflectionHelpers.getField(placement[0], "openOffsetX");
            assertTrue("the open island is moved right of the edge", dx > 20f);
            // screen (20, 300) is left of the moved island frame: an outside touch there closes the cards
            tap(window, 20f, 300f);
            assertFalse("a touch outside the cards on the far left closes them", window.view.isExpanded());
        } finally {
            GlyphIcon.setPlaybackFrozen(false);
        }
    }

    @Test public void tappingTheIslandAtTheCameraSwitchesActivitiesRapidly() {
        GlyphIcon.setPlaybackFrozen(true);
        android.content.SharedPreferences prefs = ModuleSettings.openStore(RuntimeEnvironment.getApplication());
        prefs.edit().putBoolean(ModuleSettings.KEY_I_MODE, true).commit();
        ModuleSettings.configurePreview(prefs);
        try {
            IslandWindow window = window();
            window.view.setItems(List.of(item("timer", "Stopwatch"), item("rec", "Recording")));
            frames(window, 40, 68);
            Object iMode = ReflectionHelpers.getField(ReflectionHelpers.getField(window.view, "scene"), "iMode");
            assertNotNull(iMode);
            tap(window, 35f, 175f); // the pill at the camera
            frames(window, 40, 800);
            assertEquals("timer", ReflectionHelpers.callInstanceMethod(iMode, "selectedKey"));
            assertTrue(window.isUprightWhileOpen());
            // repeated taps on the island at the camera switch between the ongoing activities
            for (int attempt = 0; attempt < 4; attempt++) {
                tap(window, 35f, 175f);
                frames(window, 6, 800);
                String expected = attempt % 2 == 0 ? "rec" : "timer";
                assertEquals("tap " + attempt + " on the island at the camera switches activity",
                        expected, ReflectionHelpers.callInstanceMethod(iMode, "selectedKey"));
            }
        } finally {
            GlyphIcon.setPlaybackFrozen(false);
            prefs.edit().remove(ModuleSettings.KEY_I_MODE).commit();
            ModuleSettings.configurePreview(prefs);
        }
    }
}
