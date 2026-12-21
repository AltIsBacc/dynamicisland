package dev.android.dynamicisland.island;

import android.service.notification.StatusBarNotification;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** One stable view of a notification callback, shared by the island's notification consumers. */
final class NotificationSnapshot {
    final List<StatusBarNotification> all;
    final List<StatusBarNotification> allowed;
    final Set<String> liveKeys;

    private NotificationSnapshot(List<StatusBarNotification> all, List<StatusBarNotification> allowed,
            Set<String> liveKeys) {
        this.all = Collections.unmodifiableList(all);
        this.allowed = Collections.unmodifiableList(allowed);
        this.liveKeys = Collections.unmodifiableSet(liveKeys);
    }

    static NotificationSnapshot capture(List<StatusBarNotification> notifications, Predicate<String> appAllowed) {
        List<StatusBarNotification> all = new ArrayList<>(notifications.size());
        List<StatusBarNotification> allowed = new ArrayList<>(notifications.size());
        Set<String> liveKeys = new HashSet<>(notifications.size());
        for (StatusBarNotification sbn : notifications) {
            all.add(sbn);
            if (sbn == null) {
                continue;
            }
            liveKeys.add(sbn.getKey());
            if (appAllowed.test(sbn.getPackageName())) {
                allowed.add(sbn);
            }
        }
        return new NotificationSnapshot(all, allowed, liveKeys);
    }
}
