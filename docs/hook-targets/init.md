# Hook group: `init`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/SystemUiHooks.java` (`hookInit`, `startIsland`,
`resolveIds`, `describeSystemUi`, `oneUiVersion`).

## Why the hook exists

It starts the island when the System UI application is created, because the island needs a live `Application`
context. It also hands over the System UI objects and state that the other hook groups captured before the island
existed.

## Targets

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `android.app.Instrumentation` | `callApplicationOnCreate` (every overload) | before | Reads the only argument. If it is an `Application` whose package name is `com.android.systemui`, starts the island with that application and System UI's class loader. |

## Args, fields and results

- The hook reads `args[0]` and ignores every other argument. It changes no argument and no result.
- It reads no field of `Instrumentation`.
- No constructor is hooked.
- Before the island starts, it resolves resource ids from the application's resources with
  `Resources.getIdentifier(name, "id", "com.android.systemui")` for:
  `ongoing_activity_capsule`, `samsung_ongoing_activity_chip_container`,
  `samsung_status_bar_chips_container`, `samsung_ongoing_cast_chip`, `ongoing_call_chip`.
- It reads facts for diagnostics: the One UI version from the hidden system property
  `ro.build.version.oneui` (through `android.os.SystemProperties.get(name, "")`), the value is formatted when it is
  5 or 6 digits (for example `80000` becomes `8.0 (80000)`); and the `com.android.systemui` package
  `versionName` and `longVersionCode`.

## Published signals

On start it creates the island controller and gives it, in this order:

- the `OngoingActivityController` instance, if captured;
- the call controller instance, if captured;
- the cast controller instance, if captured;
- the cast chip bundle, if captured;
- the flashlight controller instance, if captured;
- the last status bar state (`Integer`), dozing state (`Boolean`) and status bar window state (`Integer`);
- the wakefulness initial state (`WakefulnessHooks.applyInitialState`).

## Version differences

- The old code has no One UI or Android version branch. The One UI version is recorded for diagnostics only.
- A missing captured object is simply not handed over. The island source then reads the stock object again, or
  falls back to its own path.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the `Instrumentation.callApplicationOnCreate` hook attaches;
- the island starts once, with the System UI application context, before the first status bar view appears;
- the log shows the One UI and System UI version facts, and the controller stage succeeds.
