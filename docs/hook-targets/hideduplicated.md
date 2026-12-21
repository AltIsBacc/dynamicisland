# Hook group: `hideduplicated`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/HideDuplicated.java` (456 lines).

## Why the hook exists

The LiveBridge companion app (`com.locnall.KimGiSa`) mirrors notifications as live copies. The island already
shows the copy, so the shade must show one row instead of two: the original is filtered out of System UI's
notification list while a copy stands for it. A short grace period after the copy disappears avoids flicker when
a copy is replaced.

## Targets

Both hooks are on `com.android.systemui.statusbar.notification.collection.ShadeListBuilder`, by name across
every overload (`hookAll`). The group stops at once when the entry class
`com.android.systemui.statusbar.notification.collection.NotificationEntry` is missing.

| Member | Point | What it does at the hook point |
| --- | --- | --- |
| `filterNotifs` | before | On the pass that runs the pre-group filters, when the argument list includes a `Collection` of entries (and `args[2]` is the builder's `mNotifPreGroupFilters` field): snapshots every entry as a `StatusBarNotification`, then updates the island's notification snapshot. |
| `applyFilters` | after | When the stock filters kept the entry (result is `false` and no throwable): remembers one filter object (`args[2]` list, first item) so the list can be invalidated later; if the entry must be hidden, sets the result to `true`. |

## Args, fields and results

- Entry fields read: `mSbn` (a `StatusBarNotification`), `mRanking` (a `NotificationListenerService.Ranking`).
  Builder field read: `mNotifPreGroupFilters`. The saved filter object is called with
  `invalidateList(String)` to rebuild the list.
- A ranking counts as blocked by Do Not Disturb when `matchesInterruptionFilter()` is false, or
  `getSuppressedVisualEffects()` contains `SUPPRESSED_EFFECT_PEEK`.
- The snapshot handed to the island is the list of notifications plus a map of key to importance and a set of
  DND-blocked keys: `onNotificationsSnapshot(snapshot, importance, blocked)`.

### Copy matching

- A **copy** is a notification from `com.locnall.KimGiSa` whose channel id starts with `livebridge_`.
- A **live copy** is a copy that is not the status bar capsule: its extras `android.ongoingActivityNoti.style`
  is not `2` and its channel id does not start with `livebridge_notification_capsule`.
- An original notification is represented when a live copy stands for it. A copy stands for an original when:
  - the copy's delete intent, extras `com.nowbar.ongoing.DELETE_INTENT`, or one of its action intents names the
    original key. Those intents are read only when created by the LiveBridge package; the clear action is
    `com.kakao.taxi.action.CLEAR_NOTIFICATION_CAPSULE_KEYS` with the string list extra `notification_keys`; or
  - the copy's id equals `abs(key.hashCode())` (zero for `Integer.MIN_VALUE`); or
  - a fallback match on the same user: same title together with the same content intent or the same app label
    (copy sub-text equals the original app label); or same content intent and a shared action intent.
- A group summary is represented once all its non-copy children (same user, package and group key) are
  represented, and the summary has at least one child. A live summary (group summary with the ongoing style
  extra) is always hidden; the summary itself is not cancelled.

### Hiding rules

`shouldHide(entry)` is true when:

- the entry is a LiveBridge notification itself: no (the copy stays);
- the notification is a live summary: yes;
- the key is represented by a live copy: yes, and the time is recorded;
- the island says it hides the original (`IslandController.hidesOriginal(key)`): yes;
- the original was hidden less than 2500 ms ago: yes, and a rebuild is posted for when the grace ends;
- otherwise the entry is not hidden, and its hidden-time record is removed.

The hidden-time map is trimmed to the keys still present on each refresh.

## Published signals

- `onNotificationsSnapshot(snapshot, importance, blocked)` on the pre-group pass.
- `hidesOriginal(key)` queried per entry; `copyKeysOf(key)` and `originalSubText(title, source)` let the island
  map copies back to the original.
- The group exposes `rebuild()` (calls `invalidateList("duplicate copy gone")`) for the island after a copy
  goes away.
- Settings: none read directly.

## Version differences

- The old code has no One UI or Android version branch. The builder and entry class names are the common ones.
- The matching uses Samsung's ongoing style extra and the LiveBridge package strings, which are app contracts,
  not Android version checks.

## Device check

On a One UI 8 or 9 phone with the LiveBridge companion app, confirm that:

- a mirrored notification shows one row in the shade (the copy), not two;
- when the mirror copy goes away, the original returns after about 2.5 seconds, without flicker;
- a LiveBridge notification itself is never hidden;
- a group summary with live cards is hidden from the shade, and its children stay when not all are represented;
- dismissals and action buttons still reach the original notification.
