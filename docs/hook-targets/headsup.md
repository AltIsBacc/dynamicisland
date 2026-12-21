# Hook group: `headsup`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/HeadsUpHooks.java` (473 lines).

## Why the hook exists

It takes over the stock heads-up banner. `shouldHeadsUpBecomePinned` is the single place that decides whether a
heads-up notification is actually shown on top of the screen. Answering "not pinned" keeps the notification in
the shade and keeps its sound, but no banner appears, because the island shows it. The island claims only
notifications it is ready to display now; everything else stays stock. The group also keeps Samsung's Edge
Lighting brief popup and its suppressor from appearing next to or instead of the island's banner.

## Targets

The manager class is a name pair: `com.android.systemui.statusbar.notification.headsup.HeadsUpManagerImpl` or
`com.android.systemui.statusbar.phone.HeadsUpManagerPhone`. The first class that exists is hooked. All hooks are
by member name, across every overload (`hookAll`).

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| heads-up manager | `shouldHeadsUpBecomePinned` | after | Saves the manager. When the system popup style is off, the result is `true`, the entry's notification exists, and the island claims it (`peekHeadsUp`): sets the result to `false`. |
| heads-up manager | `setEntryPinned` | before | Saves the manager. When the system popup style is off and `args[1]` is the string `PinnedBySystem`: reads the entry (`args[0].mEntry`) and its notification (`mSbn`); when the island claims it, replaces `args[1]` with the pinned-state class's static field `NotPinned`. |
| heads-up manager | `addListener` | after | Saves the manager instance (for later stock-banner dismissal and status reads). |
| heads-up manager | `updateNotificationInternal` | after | Saves the manager instance. |
| `com.android.systemui.edgelighting.SystemUIConditionListenerService$1` | `isRowPinned` | after | When the result is `false` and `args[0]` is a string key: sets the result to `true` when the island already shows that notification, or when a banner decision within the last 6 seconds said System UI will interrupt and the island claims it. With the system popup style on, only when the manager still has the entry (native popup pending). |
| `com.android.systemui.statusbar.notification.interruption.EdgeLightingSuppressor` | `shouldSuppress` | after | When the result is `true` and the call is inside the banner decision of the same entry: if the island claims the notification (and the popup style is off, the entry is not DND-blocked): sets the result to `false`, so System UI makes its banner and the island takes it over. |
| `...notification.interruption.VisualInterruptionDecisionProviderImpl` | `makeAndLogHeadsUpDecision`, `makeUnloggedHeadsUpDecision` | before and after | Before: starts a per-thread decision record `{entry, method, claimed}` when none is active. After: when this is the outer decision call, the call did not throw, the result says `shouldInterrupt`, the entry's notification exists, the island exists, the system popup style is off and the entry is not DND-blocked: records the key (for 6 seconds) as a banner the island expects to take. |

The edge-lighting classes are optional; a missing class is skipped.

## Args, fields and results

- Entry fields read: `mSbn` (a `StatusBarNotification`), `mRanking` (a
  `NotificationListenerService.Ranking`, used for importance and for the Do Not Disturb check). Reads of the
  entry passed to `setEntryPinned` use `args[0].mEntry` and then `mSbn`.
- DND-blocked means the ranking does not match the interruption filter or its suppressed visual effects include
  `SUPPRESSED_EFFECT_PEEK`.
- The decision record is a `ThreadLocal<Object[]>`; inner decision calls are not followed. A recorded key is
  forgotten after 6000 ms.
- The edge-lighting `isRowPinned` post-check does not guess eligibility: without the system popup style it holds
  the popup back only for a notification the island already shows or one that System UI's final decision said it
  would interrupt and the island claims.
- The suppressor flip is `original && !(insideItsDecision && !systemPopupStyle && !blocked && claimed)`.
- The group also gives the island helpers for stock-banner removal (not hooks):
  `dismissStock(key)` removes the stock heads-up through `removeNotification` with a signature matched by types:
  `(String, String, boolean)`, `(String, boolean, String)` or `(String, boolean)`; it checks the manager's
  status through `getHeadsUpEntry(key)`, `getHeadsUpEntryList()` or `getAllEntries()` (a map or iterable of
  entries whose `mSbn`/`getSbn()` gives the notification), and retries after 150 ms and 500 ms on the main
  thread while the island still owns the key. With the experimental recovery setting it tries two immediate
  removals plus one retry. `nativePopupPending(key)` reports whether the manager still holds a key.
- No constructor is hooked. The group keeps the manager instance in a static field. Hook results and arguments
  change only as described above.

## Published signals

- No signal is published. The island claims notifications through `claimsNotification(sbn, importance)` and
  reports what it has through `peekHeadsUp(sbn)` and `showingNotification(key)`.
- Settings read: `systemPopupStyle()`, `experimentalRecovery()`.
- Diagnostics facts: `heads-up hooks` (manager class and counts), `heads-up manager methods` (method names and
  signatures that contain `pin`, `showNotification` or `updateNotification`), `heads-up calls` (counts for
  decision, pin, update and listener, with the last detail).

## Version differences

- The manager class is a name pair, so both One UI and AOSP-style manager names work.
- While the system popup style is on, the takeover is off: `shouldHeadsUpBecomePinned` is not changed, the
  `setEntryPinned` guard is skipped, and `isRowPinned` only answers for a banner the manager already holds.
- Android 17 also pins from a delayed runnable without asking the decision method again; the `setEntryPinned`
  hook covers that path.
- Samsung's Edge Lighting suppressor and condition listener are optional classes, hooked only when present. The
  decision provider methods are both hooked with before and after points.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the heads-up manager hooks attach and the diagnostics `heads-up manager methods` list matches the build;
- a notification the island shows does not also show a stock heads-up banner, and its sound still plays;
- a notification the island does not claim still shows the stock banner;
- with the system popup style on, the stock popup keeps its native lifetime;
- Samsung's brief popup is held back for a banner the island takes, and is not shown next to the island card;
- in a Do Not Disturb state, no banner is taken over or expected.
