# Hook group: `calls`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/SystemUiHooks.java` (`hookCalls`,
`captureCallController`, `refreshAfter`).

## Why the hook exists

It captures Samsung's call controller so the island can read and control the stock ongoing-call chip, and it asks
the island to refresh when the call chip state changes.

## Targets

All hooks are by member name, across every overload (`hookAll`).

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `com.android.systemui.statusbar.phone.ongoingcall.SamsungOngoingCallController` | all constructors | after | Saves the new instance and hands it to the island, if the island exists. |
| `SamsungOngoingCallController` | `sendStateChangeEvent`, `updateChip`, `removeChipInfo` | after | Asks the island to refresh. |

The group stops at once when `SamsungOngoingCallController` does not exist. One UI 7 and Android 16 builds without
it use the AOSP `OngoingCallController` instead; those are handled by the `android16chips` group.

## Args, fields and results

- Every hook ignores parameters and return values, and changes none of them.
- No field of the hooked class is read or written.
- The captured instance is the constructor hook's `thisObject`. It is kept until the island starts, then handed
  over by `init`.
- A refresh is `IslandController.get().requestRefresh()` when the island exists.

## Published signals

- `setCallController(instance)` at construction, when the island already exists.
- refresh request after each of the three change methods.
- The controller instance is also handed over at `init` when constructed before the island.

## Version differences

- The group is guarded by the presence of `SamsungOngoingCallController`, not by an SDK number.
- On One UI 7 and on Android 16 builds without the Samsung controller, this group does nothing. The AOSP call
  controller is captured by `android16chips` when that group is installed.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the call controller constructor hook attaches;
- starting and ending a call changes the island's call card through a refresh;
- the call-chip change hooks attach, or a missing name is reported in diagnostics.
