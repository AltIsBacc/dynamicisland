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
| `aospchips` | `AospChips.java` | [aospchips.md](aospchips.md) | done |
| `shadeperf` | `ShadePerf.java` | [shadeperf.md](shadeperf.md) | done |
| `shadelayoutcallbacks` | `ShadeLayoutCallbacks.java` | [shadelayoutcallbacks.md](shadelayoutcallbacks.md) | done |
| `shadelivecards` | `ShadeLiveCards.java`, `CardRowState.java`, `LiveCardView.java`, `RemoteCardContent.java`, `ActionButtonHitTest.java`, `ContentMeasureHooks.java`, `DarkRemote.java` | [shadelivecards.md](shadelivecards.md) | done |
| `hideduplicated` | `HideDuplicated.java` | [hideduplicated.md](hideduplicated.md) | done |
| `shadecardtheme` | `ShadeCardTheme.java`, `ShadeMaterialAppearance.java` | [shadecardtheme.md](shadecardtheme.md) | done |
| `shademediaplayer` | `ShadeMediaPlayer.java`, `MediaPlayerBinding.java`, `MediaMeasure.java`, `MediaRowBackground.java`, `HeldCard.java`, `RecordingRows.java`, `ContentMeasureHooks.java`, `ShadeMaterialAppearance.java` | [shademediaplayer.md](shademediaplayer.md) | done |
| `headsup` | `HeadsUpHooks.java` | [headsup.md](headsup.md) | done |
| `stockpopupstyle` | `StockPopupStyle.java`, `ShadeMaterialAppearance.java` | [stockpopupstyle.md](stockpopupstyle.md) | done |
| `briefpopupbridge` | `BriefPopupBridge.java` (edgelighting process) | [briefpopupbridge.md](briefpopupbridge.md) | done |

## Per-version rule

A group gets a `samsung/<sdk>/` or `aosp/<sdk>/` variant only where a real difference exists between One UI and
Android versions. A difference that is only detectable by the presence of a class or member is written as a
capability probe, not as an SDK number.
