package dev.android.dynamicisland.island.source.shared;

import static org.junit.Assert.*;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.view.TimeFormat;
import java.time.Duration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowSystemClock;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class ChronometerRegressionTest {
    @Test public void wallClockChangesDoNotAffectElapsedTimeEvenWhenTheCardIsRebuilt() {
        var clocks=new ChronometerClock();
        long[] wall = {System.currentTimeMillis()}; clocks.wallTime = () -> wall[0];
        var item=new IslandItem("timer"); item.chronoBase=wall[0]-60_000;
        clocks.bind(item);assertEquals("1:00",TimeFormat.chronometer(item));
        long base=item.chronoBase;
        wall[0] += 3_600_000;
        assertEquals("1:00",TimeFormat.chronometer(item));
        ShadowSystemClock.advanceBy(Duration.ofSeconds(10));
        var repost=new IslandItem("timer");repost.chronoBase=base;clocks.bind(repost);
        assertEquals("1:10",TimeFormat.chronometer(repost));
        var down=new IslandItem("countdown");down.chronoBase=wall[0]+60_000;down.chronoCountDown=true;
        clocks.bind(down);assertEquals("1:00",TimeFormat.chronometer(down));
        wall[0] -= 3_600_000;
        assertEquals("1:00",TimeFormat.chronometer(down));
        ShadowSystemClock.advanceBy(Duration.ofSeconds(10));assertEquals("0:50",TimeFormat.chronometer(down));
    }
}
