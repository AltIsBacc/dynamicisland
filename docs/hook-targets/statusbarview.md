# Hook group: `statusbarview`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/SystemUiHooks.java` (`hookStatusBarView`,
`statusBarViewOf`).

## Why the hook exists

The island places its window relative to the status bar view. It must know when that view is attached and when it
is detached.

## Targets

All hooks are by member name, across every overload (`hookAll`), and run after the member.

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `com.android.systemui.statusbar.phone.PhoneStatusBarViewController` | `onViewAttached` | after | Reads the `mView` field. If it is an `android.view.View` and the island exists, tells the island the status bar view is attached. |
| `com.android.systemui.statusbar.phone.PhoneStatusBarViewController` | `onViewDetached` | after | Same, and tells the island the status bar view is detached. |

## Args, fields and results

- The hooks ignore all arguments and the return value, and change none of them.
- They read one field of the hooked object: `mView`. It is used only when it is a `View`.
- No constructor is hooked.

## Published signals

- status bar view attached: `onStatusBarViewAttached(view: View)`.
- status bar view detached: `onStatusBarViewDetached(view: View)`.

Both are called only when the island controller already exists. A view that is not a `View` (including `null`)
publishes nothing.

## Version differences

- The old code has no One UI or Android version branch for this group.
- No field type is assumed beyond `View`, so the same hooks work for every supported version.

## Device check

On a One UI 8 or 9 phone, confirm that:

- both hooks attach;
- the island is placed at the status bar when the view attaches after a configuration change or System UI restart;
- after the view detaches, the island does not keep using the old view.
