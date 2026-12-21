# Hook group: `unlock`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/UnlockHooks.java` (49 lines).

## Why the hook exists

It feeds the unlock notice. It remembers the `KeyguardUpdateMonitor` instance when the phone starts waking up, and
notes when a face, fingerprint or iris is accepted. Hooks run before System UI's own method because the keyguard is
dismissed inside that method, so a note made after it returns would come after the unlock. The hooks only read; they
change nothing.

## Targets

All hooks are by member name, across every overload (`hookAll`).

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `com.android.keyguard.KeyguardUpdateMonitor` | `dispatchStartedWakingUp()` | after | Publishes the hook's `thisObject` (the monitor instance) to `UnlockSource.rememberMonitor`. Parameter and return types are ignored. |
| `com.android.keyguard.KeyguardUpdateMonitor` | `onFaceAuthenticated` | before | Publishes `biometricAuthenticated(true)`. Ignores parameters and return value. |
| `com.android.keyguard.KeyguardUpdateMonitor` | `onFingerprintAuthenticated` | before | Publishes `biometricAuthenticated(false)`. Ignores parameters and return value. |
| `com.android.systemui.statusbar.phone.BiometricUnlockController` | `onBiometricAuthenticated(userId, BiometricSourceType, isStrong)` | before | Reads the arguments for a biometric kind and publishes `biometricAuthenticated(true/false)`. |

## Args, fields and results

- `BiometricUnlockController.onBiometricAuthenticated`: the old comment gives the signature
  `onBiometricAuthenticated(userId, BiometricSourceType, isStrong)`. The kind is read by the `toString()` of an enum
  constant argument: `FACE` maps to true; `FINGERPRINT` and `IRIS` map to false. Null, `Number` and `Boolean`
  arguments are skipped. No field is read, and the result is not changed.
- `KeyguardUpdateMonitor`: no field is read or written. `thisObject` is handed to the unlock source, not read here.
- No constructor is hooked.
- No hook result is changed.

## Published signals

Typed facts for the unlock feature:

- remember monitor: `rememberMonitor(monitor: Any)` (the `KeyguardUpdateMonitor` instance).
- biometric accepted: `biometricAuthenticated(isFace: Boolean)`.

## Version differences

- The old code has no One UI or Android version branch for this group. The comment states that
  `onBiometricAuthenticated` is the same call on every phone and the kind is found by enum name.
- All four members are hooked by name on every supported version. There is no `samsung/<sdk>/` or `aosp/<sdk>/`
  variant in the old code.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the keyguard monitor hook attaches and the face and fingerprint hooks attach (the old log reports face and
  fingerprint counts);
- the unlock controller hook attaches (`unlock controller` count is above zero);
- a face unlock and a fingerprint unlock each publish the right kind, before the keyguard is dismissed.
