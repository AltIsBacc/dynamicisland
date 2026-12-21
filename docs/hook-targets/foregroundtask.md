# Hook group: `foregroundtask`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/SystemUiHooks.java` (`hookForegroundTaskChanges`).

## Why the hook exists

The island cares about the app in the foreground: for example it keeps a card for the foreground task or changes
its placement when the task changes. The group asks the island to refresh when the foreground task stack changes.

## Targets

Only optional callbacks are used: no new binder listener, polling loop or mandatory OEM symbol. Both classes are
tried when present. Hooks are by member name over the class hierarchy (`hookAllHierarchy`), across every overload,
and run after the member.

| Class | Members | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `com.android.systemui.shared.system.TaskStackChangeListeners$Impl` | `onTaskStackChanged`, `onTaskMovedToFront`, `onTaskFocusChanged`, `onActivityPinned`, `onActivityUnpinned` | after | Asks the island to refresh. |
| `com.android.wm.shell.common.TaskStackListenerImpl` | the same five members | after | Asks the island to refresh. |

A missing class is skipped. The total hook count is recorded as the diagnostic fact `foreground task hooks`.

## Args, fields and results

- Every hook ignores parameters and return values, and changes none of them.
- No field of either hooked class is read or written.
- No constructor is hooked.
- A refresh is `IslandController.get().requestRefresh()` when the island exists.

## Published signals

- refresh request after each of the five task-stack callbacks.

## Version differences

- The old code has no One UI or Android version branch. The presence of each class decides whether it is hooked.
- The hierarchy hook also covers an override declared in a superclass or subclass; a method absent from both is
  skipped.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the `foreground task hooks` fact is above zero;
- switching between apps or changing focus causes the island to refresh;
- at least one of the two listener classes is hooked on the phone.
