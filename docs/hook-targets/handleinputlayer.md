# Hook group: `handleinputlayer`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/HandleInputLayer.java` (53 lines).

## Why the hook exists

While an app is in front, One UI keeps an invisible window over the top centre of the status bar for its multitasking
handle. When a finger lands in that window, it takes the finger away from every other window (`pilferPointers`). A
touch that lands on the island must be left alone by those listeners, so the island keeps the whole gesture.

## Targets

All hooks are by member name, across every overload (`hookAll`), and run before the member.

| Class | Member | Point |
| --- | --- | --- |
| `com.android.wm.shell.windowdecor.viewholder.MultiTaskingHandleViewHolder$createStatusBarInputLayer$2` | `onTouch` | before |
| `com.android.wm.shell.windowdecor.viewholder.MultiTaskingHandleViewHolder$createStatusBarInputLayer$4` | `onTouch` | before |
| `com.android.wm.shell.windowdecor.viewholder.AppHandleViewHolder$createStatusBarInputLayer$2` | `onTouch` | before |

A class that is missing is skipped; the remaining listeners are still hooked.

## Args, fields and results

- The hook expects two arguments with `args[1]` as `android.view.MotionEvent`. Any other shape passes through.
- For a `MotionEvent`:
  - on `ACTION_DOWN`, reads `rawX` and `rawY` and asks the island whether the point is on the island; if yes, remembers
    the event's down time, otherwise clears it to -1;
  - for every event, if the event's down time equals the remembered down time, sets the hook result to `Boolean.FALSE`
    so the listener does not take the gesture;
  - otherwise leaves the result unchanged.
- The remembered down time is a main-thread-only static long (`islandGesture`). It is not a field of a hooked class.
- No parameter types or return type of `onTouch` are assumed beyond reading `args[1]` and setting a boolean result.
- No constructor or field of the hooked classes is read or written.

## Published signals

- Reads the island hit test at the hook point; no signal is published.
- Changes the hook result to `false` to skip the listener for the whole gesture that started on the island.

## Version differences

- The old code has no One UI or Android version branch. The three class names carry the shell window-decor shape.
- `AppHandleViewHolder` is the AOSP-style holder; the `MultiTaskingHandleViewHolder` listeners are the Samsung-style
  ones. Both are attempted on every version.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the touch listener count from the old log is above zero;
- a touch that starts on the island reaches the island, and does not start the multitasking handle gesture;
- a touch outside the island still reaches the handle.
