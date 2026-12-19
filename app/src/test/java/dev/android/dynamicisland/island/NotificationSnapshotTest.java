package dev.android.dynamicisland.island;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.service.notification.StatusBarNotification;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class NotificationSnapshotTest {
    private static StatusBarNotification notification(String packageName, int id) {
        return new StatusBarNotification(packageName, packageName, id, null, 10100, 1, 0,
                new android.app.Notification(), android.os.Process.myUserHandle(), id);
    }

    @Test
    public void capturesOneImmutableSnapshotAndFiltersOnlyTheAllowedView() {
        StatusBarNotification allowed = notification("example.allowed", 1);
        StatusBarNotification excluded = notification("example.excluded", 2);
        NotificationSnapshot snapshot = NotificationSnapshot.capture(Arrays.asList(allowed, null, excluded),
                "example.allowed"::equals);

        assertEquals(Arrays.asList(allowed, null, excluded), snapshot.all);
        assertEquals(List.of(allowed), snapshot.allowed);
        assertEquals(2, snapshot.liveKeys.size());
        assertTrue(snapshot.liveKeys.contains(allowed.getKey()));
        assertTrue(snapshot.liveKeys.contains(excluded.getKey()));
        assertFalse(snapshot.allowed.contains(excluded));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.all.add(excluded));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.allowed.add(excluded));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.liveKeys.add("example:stale"));
    }
}
