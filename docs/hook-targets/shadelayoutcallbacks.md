# Hook group: `shadelayoutcallbacks`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/ShadeLayoutCallbacks.java` (133 lines).

## Why the hook exists

The lock screen and shade decorate live notifications (Google sports matches above all) with a
`ViewTreeObserver.OnGlobalLayoutListener` that removes itself once it has run. It removes itself through the
view's current observer, which is not always the observer that is dispatching to it. The removal hits the wrong
observer, the listener stays, and each layout pass runs it again and registers more of them. With a live match
the shade and the lock screen then spend every frame in these callbacks.

## Targets

All hooks are on the framework class `android.view.ViewTreeObserver`, by member name across every overload
(`hookAll`).

| Member | Point | What it does at the hook point |
| --- | --- | --- |
| `dispatchOnGlobalLayout` | before and after | Before: pushes `thisObject` (the dispatching observer) onto a per-thread stack (`ArrayDeque`). After: pops it. |
| `removeOnGlobalLayoutListener` | before | When there is one argument and it is a `ViewTreeObserver.OnGlobalLayoutListener`, and another observer is currently dispatching on this thread: see the rules below. |

## Args, fields and results

- The removal hook reads `args[0]` as the listener and `thisObject` as the requested observer.
- The old code keeps its own per-thread stack of dispatching observers (`ThreadLocal<ArrayDeque<ViewTreeObserver>>`).
- A removal is handled only when the stack has a top observer that is alive and is not the requested observer.
- **Decorator test:** a listener is a decorator when its class declares any field whose type name ends with
  `FaceWidgetNotificationController`. The package of that type differs between One UI builds, so only the suffix
  is matched. The result is cached per class in a concurrent map; a field whose type cannot be resolved counts as
  not a decorator.
- For a decorator, the hook calls `removeOnGlobalLayoutListener(listener)` on the *dispatching* observer. If that
  succeeds, the hook sets the result to `null`, so the wrong removal is skipped. It increments a repaired counter
  and logs at the first repair and then every 32 repairs.
- For any other listener class, the removal is left alone; the class name is noted for diagnostics (up to 6
  names).
- No field of the hooked class is read or written. No constructor is hooked, and no other result is changed.

## Published signals

- No signal is published.
- Diagnostics live fact `shade layout callbacks`: `repaired N`, plus the other listener class names removed on a
  different observer, when any.

## Version differences

- The old code has no One UI or Android version branch. The decorator detection uses the class-name suffix
  `FaceWidgetNotificationController`, which covers the package differences between One UI builds.
- The hook only repairs listeners of those decorator classes. Every other removal on another observer is just
  counted.

## Device check

On a One UI 8 or 9 phone, confirm that:

- both `ViewTreeObserver` hooks attach;
- with a live sports match on the lock screen and shade, `shade layout callbacks` reports a repaired count that
  grows when the problem occurs, and frame drops in the shade stop;
- other listeners are not redirected (the diagnostics list shows at most a few class names).
