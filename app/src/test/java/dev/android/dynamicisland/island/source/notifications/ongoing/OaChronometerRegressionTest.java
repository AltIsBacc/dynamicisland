package dev.android.dynamicisland.island.source.notifications.ongoing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import android.app.Notification;
import android.service.notification.StatusBarNotification;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.source.shared.IconLoader;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class OaChronometerRegressionTest {
    public static class Data {
        public String mNotiID = "watch", mPackageName = "com.sec.android.app.clockpackage";
        public Entry mNotificationEntry;
    }

    public static class Entry {
        public StatusBarNotification mSbn;
    }

    @Test
    public void aPausedStopwatchKeepsTheReportedFrozenTimeOnRepost() throws Exception {
        var app = RuntimeEnvironment.getApplication();
        var icons = new IconLoader(app);
        var builder = new OaCardBuilder(icons, new OaViews(app), new ProgressBinder(icons));
        Notification notification = new Notification.Builder(app, "stopwatch")
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setCategory("stopwatch")
                .build();
        Data data = new Data();
        data.mNotificationEntry = new Entry();
        var method = OaCardBuilder.class.getDeclaredMethod("bindTrailing", IslandItem.class, OaActivity.class,
                OaViews.Chrono.class, String.class, CharSequence.class, CharSequence.class);
        method.setAccessible(true);
        long base = System.currentTimeMillis() - 60_000;
        data.mNotificationEntry.mSbn = new StatusBarNotification(data.mPackageName, data.mPackageName, 1, null,
                10100, 1, 0, notification, android.os.Process.myUserHandle(), base + 60_000);
        var item = new IslandItem("oa:watch");
        method.invoke(builder, item, new OaActivity(data), new OaViews.Chrono(base, false, true, null),
                null, null, null);
        for (long repost : new long[]{base + 60_000, base + 90_000}) {
            data.mNotificationEntry.mSbn = new StatusBarNotification(data.mPackageName, data.mPackageName, 1, null,
                    10100, 1, 0, notification, android.os.Process.myUserHandle(), repost);
            var paused = new IslandItem("oa:watch");
            method.invoke(builder, paused, new OaActivity(data),
                    new OaViews.Chrono(base, false, false, "1:00.00"), null, null, null);
            assertEquals("1:00.00", paused.trailingText);
            assertFalse(paused.hasChronometer());
        }
    }
}
