# Hook group: `briefpopupbridge`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/BriefPopupBridge.java` (166 lines).

## Why the hook exists

Samsung's brief popup runs in the `com.android.systemui:edgelighting` process, not in the island process. At the
final effect draw, after Samsung's own alert/lockscreen/bubble/duplicate policies, the hook uses Samsung's
existing expand-to-heads-up operation so the brief popup can become the stock heads-up banner that the island
then takes over. It also skips the popup when the island already has the notification. Only this small rendering
bridge is installed in that process; there is no island window or System UI hook bundle there.

## Install condition

The group is installed in the `com.android.systemui:edgelighting` process (`SystemUiIntegration`) and stops at
once when `com.android.systemui.edgelighting.EdgeLightingService` does not exist.

## Targets

All hooks are by member name, across every overload (`hookAll`).

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `com.android.systemui.edgelighting.EdgeLightingService` | `onCreate` | after | When `thisObject` is a `Context`: keeps a weak reference to it as the service context. |
| `EdgeLightingService` | `onDestroy` | before | Cancels every pending handoff and clears the service reference. |
| `com.android.systemui.edgelighting.scheduler.EdgeLightingScheduler` | `startNotiEffect` (name pair with `-$$Nest$mstartNotiEffect`) | before | Handles the brief popup draw: either skips it for the island or hands it to the stock heads-up path. |

## Args, fields and results

### Shared reads

- If the hooked method is static, the scheduler object is `args[0]` and the "black" (Turnover lighting) flag is
  `args[1]`; otherwise the scheduler is `thisObject` and the flag is `args[0]`. The flag `true` means Turnover
  lighting, which has no popup: the hook returns.
- Scheduler fields: `mNotificationLightingScheduler` (the lighting scheduler), `mHandler` (a `Handler`),
  `mRequester` (the condition requester).
- Lighting scheduler field: `mCurrentLightingScheduleInfo`, whose `getNotificationKey()` gives the key string.
- Service context field: `mConditionListener`, whose `isRowPinned(String)` and `turnToHeadsUp(String)` take the
  key.
- Notification key must be a non-empty string.

### Mode A: system popup style off (`skipWhenTheIslandHasIt`)

Runs only when the heads-up-island setting or the all-notifications setting is on. It asks Samsung's own binder
once: when `isRowPinned(key)` is `true` the island has the notification; the hook calls `flushNotiNow()` on the
lighting scheduler (when it exists) and sets the result to `null`, so the brief popup is not drawn. Any error
leaves the popup drawn as usual.

### Mode B: system popup style on (handoff to the stock banner)

Preconditions: the service context exists; the power manager says the device is interactive; the keyguard is not
locked; the method has `flushNotiNow()` on the lighting scheduler, a `Handler`, a non-empty key, and the binder
has `turnToHeadsUp(1)` and `isRowPinned(1)`.

Content Samsung would sanitize, app-lock or hide in a locked work profile is never handed over:

- the notification user must equal `Process.myUid() / 100_000`;
- requester `isScreenOn()` must be `true`;
- requester `isSensitiveStateActive()` must be `false`;
- requester `isNeedToSanitized(user, visibility, key)` must be `false` (visibility is `getVisibility()`);
- requester `isSupportAppLock()` must be `false`; or, when it is `true`, `isAppLockEnabled()` must be `false`;
  or, when that is `true`, `shouldHideNotiForAppLockByPackage(info.mPackageName)` must be `false`.

Then:

- If a handoff is already pending for this lighting scheduler: same schedule info means the popup is skipped and
  the result is set to `null`; a different info cancels the old pending handoff.
- If the binder already says the row is pinned: `flushNotiNow()` and set the result to `null`.
- Otherwise the hook calls binder `turnToHeadsUp(key)` (the same Binder call Samsung's brief expand button uses).
  If that throws, the original draw runs.
- After the call, the original draw is deferred: a `Pending` runnable is posted on the scheduler's `Handler`. It
  checks every 24 ms, at most 25 times: if the schedule info changed, stop; if `isRowPinned(key)` is now `true`,
  call `flushNotiNow()`; if the limit is reached, invoke the original method again (the fallback draw). On success
  the original draw is skipped (`setResult(null)`).

Pending entries are kept in a weak map by the lighting scheduler, so a cancelled or obsolete posting never draws
the original popup.

## Published signals

- No island signal is published. The hook changes only whether Samsung's brief popup draw runs or is replaced by
  the stock heads-up path.
- Settings read: `systemPopupStyle()`, `headsUpIsland()`, `allNotifications()`.

## Version differences

- The old code has no One UI or Android version branch. The class-present check on `EdgeLightingService` decides
  whether the bridge is installed.
- The method is hooked through a name pair with the nest-mangled name, and the hook checks whether the method is
  static at run time.
- The sanitize, app-lock and pinned checks are run-time calls on Samsung's binder, not version checks.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the bridge is installed only in the `:edgelighting` process (the main System UI process does not load it);
- with the system popup style off and the island showing a notification, the brief popup does not appear;
- with the system popup style on, the brief popup becomes the stock heads-up and stays one banner;
- a notification Samsung would sanitize, app-lock or hide in a work profile is not auto-expanded;
- when the handoff does not complete, the original brief popup still draws.
