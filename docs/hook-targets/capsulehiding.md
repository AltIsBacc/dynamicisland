# Hook group: `capsulehiding`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/SystemUiHooks.java` (`hookCapsuleHiding`,
`hookCapsuleHidingOneUi7`, `goneIfChipView`, `keepChipParentGone`, `keepCapsuleGone`,
`redirectExitAnimation`).

## Why the hook exists

Samsung's status bar shows an ongoing-activity capsule, a cast chip and a call chip for the same activities the
island shows. This group hides the stock chip views and stops the animations that would reveal them. It also
redirects the launcher's app-exit animation, because that animation would fly the app window into the hidden chip.

## Targets

The old code chooses one of two variants by a class probe:

- **binder style (One UI 8+)** when `com.android.systemui.statusbar.pipeline.shared.ui.binder.HomeStatusBarViewBinderImpl`
  exists.
- **fragment style (One UI 7 and One UI 8.0)** when that class is absent.

The stock chip view ids are resolved at start-up from System UI resources: `ongoing_activity_capsule`,
`samsung_ongoing_activity_chip_container`, `samsung_status_bar_chips_container`, `samsung_ongoing_cast_chip`,
`ongoing_call_chip`.

### Binder style

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `HomeStatusBarViewBinderImpl` | `adjustVisibility` | before | If the first argument is a `View` with one of the ids `samsung_ongoing_activity_chip_container`, `samsung_status_bar_chips_container`, `samsung_ongoing_cast_chip`, `ongoing_call_chip`: cancels its animation, sets it `GONE` and sets the result to `null`. |
| `com.android.systemui.statusbar.phone.ongoingactivity.OngoingActivityController` | `updateParentViewVisibility` | before | Reads `mParentView`: if it is a `View`, cancels its animation and sets it `GONE`. Reads `showingOAChip`: if not `null`, calls `updateState(false)`. Sets the result to `null` and asks the island to refresh. |
| `OngoingActivityController` | `isChipExpandCondition` | before | Sets the result to `Boolean.FALSE`. |
| `com.android.systemui.statusbar.phone.ongoingactivity.ChipAnimationController` | `handleOnGoingActivityChipAnimation`, `clockViewNudgeAnimation`, `handleOnGoingCallChipAnimation` | before | Sets the result to `null`. |
| `ChipAnimationController` | `animateChipShow` | before | If the first argument is a `View` with the id `ongoing_activity_capsule`: sets it `GONE` and sets the result to `null`. |
| `OngoingActivityController` | `sendChipInfoForAppExitAnimation` | before | Saves the controller instance. If the island exists, calls `onExitTargetsRequested()` and sets the result to `null`. Without an island the original call runs. |

### Fragment style (One UI 7 and One UI 8.0)

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `OngoingActivityController` | `shouldVisible` | before | Sets the result to `Boolean.FALSE`. |
| `ChipAnimationController` | `animateChipShow`, `showView` | before | If the first argument is a `View` with the id `ongoing_activity_capsule`: sets it `GONE` and sets the result to `null`. |
| `ChipAnimationController` | `nudgeAnimation`, `clockViewNudgeAnimation` | before | Sets the result to `null`. |
| `OngoingActivityController` | `updateParentViewVisibility` | before | Same as the binder-style hook: keeps `mParentView` gone, tells `showingOAChip` false, skips the call and asks the island to refresh. |

All hooks are by member name, across every overload (`hookAll`). The chip-view helper skips a view whose id is
`View.NO_ID`.

## Args, fields and results

- `adjustVisibility` and `animateChipShow`/`showView` read only `args[0]` and expect a `View`. Other argument shapes
  pass through.
- `updateParentViewVisibility` reads two fields of the hook's `thisObject`: `mParentView` (a `View`) and
  `showingOAChip` (an object with an `updateState(boolean)` call, made with a `null` second argument).
- `sendChipInfoForAppExitAnimation` uses `thisObject` as the captured `OngoingActivityController`; args and result
  are otherwise untouched.
- The five resource ids are the only view ids compared. No constructor is hooked.
- The group keeps one process-local field: the captured `OngoingActivityController`, later handed over at `init`.

## Published signals

- `onExitTargetsRequested()` when the launcher asks the controller for the chip info used by the app-exit
  animation.
- A refresh request after `updateParentViewVisibility`.
- States published by changed results: chip parent hidden, capsule hidden, expand condition false, chip animations
  skipped.

## Version differences

- The variant is chosen by class presence, not by an SDK number.
- One UI 8+ uses the status bar binder path; One UI 7 and One UI 8.0 use the fragment path. One UI 8.0 has no
  binder class, but the fragment path also hooks `updateParentViewVisibility`, because that controller sets the
  capsule parent visible from many places (media changes, heads-up, state and configuration changes) without
  asking `shouldVisible`.
- `showView` and `nudgeAnimation` exist only in the fragment path. `handleOnGoingActivityChipAnimation`,
  `handleOnGoingCallChipAnimation` and `isChipExpandCondition` are hooked only in the binder path.
- `sendChipInfoForAppExitAnimation` is hooked only in the binder path.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the chip style fact says binder or fragment as expected for the build;
- the capsule, cast chip and call chip never appear in the status bar;
- the stock chip animations log no errors and the chip animation hooks attach;
- an app-closing animation from the launcher does not fly into a hidden chip, and the island gets the exit-targets
  request.
