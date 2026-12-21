# Hook-target inventory

For each hook group, one page in this folder records what the old app hooks in System UI. The old hooks in
`app/src/main/java/dev/android/dynamicisland/xposed/` are the only record of System UI's shape, because there are no
System UI APKs to check against.

A page records, from the old hooks only:

- the classes, constructors and members hooked, with parameter and return types where the old code shows them;
- the fields read or written;
- what the hook reads, changes or publishes at the hook point;
- the differences per One UI and Android version;
- why the hook exists.

Hook code is never copied from the old app. The facts on these pages become the group's declarative target data. The
hooker for each group is written fresh against the group framework.

## Group status

| Group | Old hook source | Page | Status |
| --- | --- | --- | --- |
| `unlock` | `UnlockHooks.java` | [unlock.md](unlock.md) | done |
| `wakefulness` | `WakefulnessHooks.java` | [wakefulness.md](wakefulness.md) | done |
| `handleinputlayer` | `HandleInputLayer.java` | [handleinputlayer.md](handleinputlayer.md) | done |
| `charginganimation` | `ChargingAnimation.java` | [charginganimation.md](charginganimation.md) | done |
| `init` | `SystemUiHooks.java` (`hookInit`) | [init.md](init.md) | done |
| `statusbarview` | `SystemUiHooks.java` (`hookStatusBarView`) | [statusbarview.md](statusbarview.md) | done |
| `capsulehiding` | `SystemUiHooks.java` (`hookCapsuleHiding`, `hookCapsuleHidingOneUi7`) | [capsulehiding.md](capsulehiding.md) | done |
| `datachange` | `SystemUiHooks.java` (`hookDataChanges`) | [datachange.md](datachange.md) | done |
| `foregroundtask` | `SystemUiHooks.java` (`hookForegroundTaskChanges`) | [foregroundtask.md](foregroundtask.md) | done |
| `calls` | `SystemUiHooks.java` (`hookCalls`) | [calls.md](calls.md) | done |
| `cast` | `SystemUiHooks.java` (`hookCast`) | [cast.md](cast.md) | done |
| `flashlight` | `SystemUiHooks.java` (`hookFlashlight`) | [flashlight.md](flashlight.md) | done |
| `signals` | `SystemUiHooks.java` (`hookSignals`) | [signals.md](signals.md) | done |
| `android16chips` | `SystemUiHooks.java` (`hookAndroid16Chips`) | [android16chips.md](android16chips.md) | done |
| `aospchips` | `AospChips.java` | — | todo |
| `shadeperf` | `ShadePerf.java` | — | todo |
| `shadelayoutcallbacks` | `ShadeLayoutCallbacks.java` | — | todo |
| `shadelivecards` | `ShadeLiveCards.java` | — | todo |
| `hideduplicated` | `HideDuplicated.java` | — | todo |
| `shadecardtheme` | `ShadeCardTheme.java` | — | todo |
| `shademediaplayer` | `ShadeMediaPlayer.java` | — | todo |
| `headsup` | `HeadsUpHooks.java` | — | todo |
| `stockpopupstyle` | `StockPopupStyle.java` | — | todo |
| `briefpopupbridge` | `BriefPopupBridge.java` (edgelighting process) | — | todo |

## Per-version rule

A group gets a `samsung/<sdk>/` or `aosp/<sdk>/` variant only where a real difference exists between One UI and
Android versions. A difference that is only detectable by the presence of a class or member is written as a
capability probe, not as an SDK number.
