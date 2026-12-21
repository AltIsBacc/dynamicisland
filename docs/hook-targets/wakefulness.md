# Hook group: `wakefulness`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/WakefulnessHooks.java` (78 lines).

## Why the hook exists

It observes power transitions before keyguard and doze hide the status-bar overlay. It changes no display policy.

## Targets

The old code tries two providers in order and uses the first one that has both a sleep and a wake method. Only one
provider is hooked, because hooking both would deliver duplicate events from the dispatcher and the handler.

1. `com.android.systemui.keyguard.WakefulnessLifecycle`
2. `com.android.keyguard.KeyguardUpdateMonitor`

A provider is used only when the class exists and both a sleep name and a wake name are present.

| Member name (first present in this order) | Event | Point |
| --- | --- | --- |
| `dispatchStartedGoingToSleep` / `handleStartedGoingToSleep` | SLEEP | before |
| `dispatchStartedWakingUp` / `handleStartedWakingUp` | WAKE | before |
| `dispatchFinishedGoingToSleep` / `handleFinishedGoingToSleep` (optional) | ASLEEP | before |

All overloads of the chosen member name are hooked (`hookAll`). Parameter and return types are not used.

## Args, fields and results

- Every hook ignores parameters and return values, and changes no result.
- No field is read or written.
- No constructor is hooked.
- The group keeps its own process-local state: `observed`, `sleeping`, `asleep`, and a per-source `enabled` flag.

## State rules

- SLEEP is ignored when already observed and sleeping.
- ASLEEP is ignored unless currently sleeping and not yet asleep (a late finish from a cancelled sleep is ignored).
- WAKE is ignored when already observed and not sleeping.
- Transitions publish: sleeping true/false, and finish sleeping.
- The initial state is replayed to a controller created later (`applyInitialState`): if observed, sets sleeping and,
  when asleep, finishes sleeping.
- If neither provider has the methods, the old code logs `dozing callback fallback`; the fallback itself comes from
  the dozing signal in the status bar group.

## Published signals

- `setSleeping(sleeping: Boolean)`
- `finishSleeping()`

## Version differences

- Older builds use the `handle*` names and newer builds the `dispatch*` names; the old code treats them as name
  pairs and does not check an SDK number.
- `dispatchFinishedGoingToSleep` / `handleFinishedGoingToSleep` is optional; its absence is not a broken hook.
- No One UI or Android version branch exists besides the name pairs.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the sleep transition attaches to the provider that exists (the old log says `early <SimpleName> hooks N`);
- screen off and screen on publish sleep and wake before the keyguard or doze changes the status bar;
- `finishSleeping` is published once per sleep, not twice.
