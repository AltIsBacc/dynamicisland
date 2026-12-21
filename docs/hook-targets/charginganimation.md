# Hook group: `charginganimation`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/ChargingAnimation.java` (56 lines).

## Why the hook exists

It suppresses the status bar battery's expanding charging chip (the stock charging animation) when the island replaces
it. It changes no battery data: charging state and percentage stay real. The switch is the setting
`stockChargingAnimation()` (show stock animation).

## Targets

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `com.android.systemui.statusbar.pipeline.shared.domain.interactor.SamsungHomeStatusBarInteractor$shouldHideStatusBarForChargingVI$2` | `invoke` and `invokeSuspend` | after | If the call did not throw and the setting is off, replaces the result with the idle pair `Pair(false, false)`. |
| `com.android.systemui.statusbar.events.SystemStatusAnimationSchedulerImpl` | `onStatusEvent` | before | If there is exactly one argument and it is an instance of `com.android.systemui.statusbar.events.BatteryEvent` and the setting is off, sets the result to `null`. |

Also resolves the class `com.android.systemui.statusbar.events.BatteryEvent` to use as an `instanceof` check.

All hooks are by member name across every overload (`hookAll`).

## Args, fields, constructors and results

- For the Compose transition: the old comment says this is a `runningFold` that produces
  `Pair(current, previous)` for the charging VI only, and its next filter accepts a false to true transition. Returning
  the idle pair prevents the Compose chip and prevents hiding the normal battery or status icons. The idle pair is
  built with the `kotlin.Pair(Object, Object)` constructor, loaded in System UI's class loader.
- The Compose result is changed only when the callback has no throwable (`!hasThrowable()`).
- `onStatusEvent` changes the result to `null` only for the one-argument `BatteryEvent` case; camera, mic and privacy
  events on the same scheduler keep their normal path.
- No field of either hooked class is read or written, and no constructor of a hooked class is hooked.
- No parameters other than the single `onStatusEvent` argument are inspected.

## Published signals

- No signal is published. Only the hook result is changed.
- Settings read at the hook point: `stockChargingAnimation()` (when on, the original value passes through).

## Version differences

- The `SamsungHomeStatusBarInteractor$shouldHideStatusBarForChargingVI$2` target is the Compose-based status bar path
  (One UI 8+). The `SystemStatusAnimationSchedulerImpl` target is the view-based scheduler (One UI 7 / AOSP).
- Both are attempted; a missing class is skipped and its counter stays zero. There is no SDK-number branch.
- On newer builds the Compose class may exist and call `invokeSuspend`; the old code adds both `invoke` and
  `invokeSuspend` hooks because the exact body can be inlined differently under ART.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the old log reports the compose and event hook counts;
- with the setting off, plugging in does not show the stock charging chip, and camera/mic/privacy events still show;
- with the setting on, the stock charging chip is unchanged;
- the normal battery percentage and charging state stay real.
