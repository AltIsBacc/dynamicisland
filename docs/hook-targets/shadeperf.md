# Hook group: `shadeperf`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/ShadePerf.java` (174 lines).

## Why the hook exists

Small performance hooks keep the shade smooth while the island runs: no GPU cache trim each time the shade
closes, no debug-caller stack capture and panel state log on every shade frame, fewer noisy log lines, no repeated
blur reset, and remembered small tile-animation frames. Each hook only skips work that would be repeated for
nothing.

## Targets

All hooks are by member name, across every overload (`hookAll`). All hooks except the `log` groups ignore
arguments they do not use and leave the result alone unless stated.

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `android.view.WindowManagerGlobal` | `trimMemory` | before | When `args[0]` is the integer `20` (`TRIM_MEMORY_UI_HIDDEN`): sets the result to `null`, so the GPU caches are kept when the shade closes. Counts the skips and logs the first one. |
| `com.android.systemui.qs.animator.QSAnimView` | `nowWithDebugCallers` | before | Sets the result to the empty string, so the debug stack capture is skipped. |
| `com.android.systemui.log.QuickPanelLoggerHelper$PanelStateLogger` | `log` | before | Sets the result to `null`. |
| `android.util.Log` | `println_native` | before | When there are at least 4 arguments, `args[1]` is an `Integer` priority at or below `Log.INFO`, and `args[2]` is a noisy tag: sets the result to `0`. |
| `android.view.View` | `semSetBlurInfo` | before | When there is exactly 1 argument and `thisObject` is `com.android.systemui.blur.SecQSNewBlurView`: a non-null argument clears the view from the cleared set; a `null` argument for a view already in the set sets the result to `null` (skips the repeated clear). |
| `android.content.res.ResourcesImpl` | `loadDrawable` | after | When the result is a `BitmapDrawable` of a `.webp` resource (a `TypedValue` argument has a string ending in `.webp`), the bitmap is at most 512 by 512 pixels, and its `ConstantState` is not `null`: stores the state in a bounded map. |

## Args, fields and results

- `trimMemory` reads `args[0]` only. `println_native` reads `args[1]` and `args[2]` as above.
- `loadDrawable` scans arguments for a `TypedValue` and reads `string` and `density`.
- The blur hook keeps its own weak set of views (not a field of the hooked class). The frame map is an
  access-ordered map keyed `resource string + "#" + density`, with at most 32 entries, synchronized on the map.
- No field of any hooked class is read or written. No constructor is hooked.

Noisy log tags are a fixed set of 60 names, including `QuickPanelLog`, `PanelSplitOpenAnimator`, `View`,
`KeyguardUpdateMonitor`, `ShadeExpansionStateManager`, `NowBarCardViewModel`, `NotificationPanelView`,
`CentralSurfaces`, `ScrimController`, `BLASTBufferQueue_Java`, `ImeFocusController`; plus four prefixes: `VRI[`,
`NowBarItemManager`, `SamsungAnalytics`, `QuickTile[`. The full list is in the source at the time of writing.

## Published signals

- No signal is published. Only hook results are changed.
- Diagnostics: a log line on the first skipped trim; `semSetBlurInfo not found` and
  `ResourcesImpl.loadDrawable not found` when their hooks attach to nothing.

## Version differences

- The old code has no One UI or Android version branch. Each hook is optional: a missing class or member is
  skipped.
- `View.semSetBlurInfo` is a Samsung extension; the check for the blur view class name means the hook does nothing
  on other views.
- The `Log.println_native` and `ResourcesImpl.loadDrawable` hooks cover all overloads by name.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the log shows `skipping UI_HIDDEN trims` once after the shade closes, and opening the shade again is smooth;
- the shade frame time does not regress, and the panel debug stack and panel state log hooks attach;
- opening and closing quick settings does not log a `semSetBlurInfo` error, and tile animation frames are reused;
- diagnostics report no unexpected hook failures.
