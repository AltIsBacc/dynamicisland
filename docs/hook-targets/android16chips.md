# Hook group: `android16chips`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/SystemUiHooks.java` (`hookAndroid16Chips`,
`goneIfChipView`).

## Why the hook exists

On Android 16, and on builds without Samsung's status bar binder, the status bar fragment animates the cast and
call chips in, and the AOSP `OngoingCallController` is used instead of Samsung's. The group hides those chip views
and captures the AOSP call controller so the island still follows the call chip.

## Install condition

The group is installed only when:

- `Build.VERSION.SDK_INT == 36`, or
- the status bar binder class `HomeStatusBarViewBinderImpl` does not exist (fragment style, One UI 7 and One UI 8.0).

Newer builds (One UI 9 / SDK 37 with the binder) ship the AOSP chip classes too, but the old module does not hook
them there.

## Targets

All hooks are by member name, across every overload (`hookAll`), except the controller constructor hook.

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `com.android.systemui.statusbar.phone.fragment.CollapsedStatusBarFragment` | `animateShow` | before | If the first argument is a `View` with one of the ids `ongoing_activity_capsule`, `samsung_ongoing_activity_chip_container`, `samsung_status_bar_chips_container`, `samsung_ongoing_cast_chip`, `ongoing_call_chip`: cancels its animation, sets it `GONE` and sets the result to `null`. |
| `com.android.systemui.statusbar.phone.ongoingcall.OngoingCallController` | all constructors | after | Saves the instance and hands it to the island, if the island exists. |
| `OngoingCallController` | `sendStateChangeEvent`, `updateChip`, `removeChipInfo` | after | Asks the island to refresh. |

A refresh is `IslandController.get().requestRefresh()` when the island exists.

## Args, fields and results

- `animateShow` reads only `args[0]` and expects a `View`. A view with id `View.NO_ID` or any other id passes
  through unchanged.
- The constructor and change hooks ignore arguments and results, and change nothing.
- No field of either hooked class is read or written.
- The chip view ids are the same resource ids resolved at `init`.
- The captured controller is the constructor hook's `thisObject`; it is kept until the island starts, then handed
  over by `init`.

## Published signals

- `setCallController(instance)` at construction, when the island exists.
- refresh request after the three call-chip change methods.
- The controller instance is also handed over at `init` when constructed before the island.
- Stock chips are hidden by changed results: `animateShow` skipped, chip view `GONE`.

## Version differences

- The group runs on Android 16 (SDK 36) on every chip style, and on fragment-style builds on older Android
  versions.
- It does not run on SDK 37 builds that use the status bar binder.
- The class names used are the AOSP-style holders; Samsung's own call controller is handled by the `calls` group.

## Device check

On an Android 16 phone, confirm that:

- the fragment `animateShow` hook attaches and the stock cast and call chips stay hidden;
- the AOSP call controller is captured when Samsung's controller is absent;
- starting and ending a call refreshes the island's call card;
- the hook does not attach on a One UI 9 (SDK 37) build with the status bar binder.
