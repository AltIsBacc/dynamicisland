# Hook group: `signals`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/SystemUiHooks.java` (`hookSignals`,
`listenToShade`, `listenToBarState`, `listenToWindowState`, `shadeFraction`).

## Why the hook exists

The island reacts to the shade expansion, the status bar state (including dozing) and the status bar window state.
The listener interfaces are System UI classes, so the group registers dynamic proxies on the stock controllers as
soon as each controller is constructed.

## Targets

All hooks are constructor hooks, on every constructor (`hookConstructors`), and run after the constructor.

| Class | Member | What it does at the hook point |
| --- | --- | --- |
| `com.android.systemui.shade.ShadeExpansionStateManager` | constructors | Saves the manager instance (for `shadeFraction()`), builds a proxy for `com.android.systemui.shade.ShadeExpansionListener`, and calls `addExpansionListener(proxy)` on the manager. |
| `com.android.systemui.statusbar.StatusBarStateControllerImpl` | constructors | Builds a proxy for `com.android.systemui.plugins.statusbar.StatusBarStateController$StateListener`, calls `addCallback(proxy)`, then reads the `mState` field as the initial status bar state. |
| `com.android.systemui.statusbar.window.StatusBarWindowStateController` | constructors whose first argument is `Integer` `0` | Reads the `listeners` field. If it is a `Set` and the interface `com.android.systemui.statusbar.window.StatusBarWindowStateListener` exists, adds a proxy to that set directly. |

### Proxy behaviour

| Listener interface | Method | Reads | Publishes |
| --- | --- | --- | --- |
| `ShadeExpansionListener` | `onPanelExpansionChanged` (one argument) | `fraction` field of the argument, when it is a `Float` | `setShadeExpansion(fraction)` to the island. |
| `StatusBarStateController$StateListener` | `onStateChanged` (one `Integer` argument) | the argument | Saves it as bar state; `setBarState(state)` to the island. |
| `StatusBarStateController$StateListener` | `onDozingChanged` (one argument) | `Boolean.TRUE.equals(arg)` | Saves it as dozing; `setDozing(dozing)` to the island. |
| `StatusBarWindowStateListener` | `onStatusBarWindowStateChanged` (one `Integer` argument) | the argument | Saves it as window state; `setStatusBarWindowState(state)` to the island. |

Every proxy method returns `null` and ignores other methods or argument shapes.

## Args, fields and results

- No result of a hooked constructor is changed.
- Fields read: `mState` on `StatusBarStateControllerImpl`; `listeners` on `StatusBarWindowStateController`;
  `fraction` on the expansion argument; `shadeManager.fraction` in `shadeFraction()`.
- The window-state group observes only the primary display: the first constructor argument must be `Integer` `0`.
- `shadeFraction()` returns the manager's `fraction` when the manager exists and the field is a `Float`, otherwise
  `null`. This lets the island check the shade position that System UI reports against the reports it receives.
- The captured instance, bar state, dozing state and window state are kept in static fields, so they can be handed
  over at `init` when the island starts later.

## Published signals

- `setShadeExpansion(fraction: Float)` when the shade expansion changes.
- `setBarState(state: Int)` and `setDozing(dozing: Boolean)` on state changes; the last bar state is also read
  at construction.
- `setStatusBarWindowState(state: Int)` on window state changes.
- At `init`, the saved bar state, dozing state and window state are handed over.

## Version differences

- The old code has no One UI or Android version branch. The listener interfaces are loaded by exact name.
- A missing interface class skips that listener without stopping the others. For the window state, a missing
  interface or a `listeners` field that is not a `Set` also skips it.
- The `StatusBarWindowStateController` proxy is added to the `listeners` set directly, not through a method, so no
  method name is assumed there.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the shade expansion report moves as the shade opens and closes, and agrees with `shadeFraction()`;
- turning the screen off publishes dozing true, and turning it on publishes dozing false;
- the status bar state and window state change when the shade or keyguard opens, and the island reacts;
- only one window-state listener is registered (the primary display).
