# Hook group: `cast`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/SystemUiHooks.java` (`hookCast`).

## Why the hook exists

It captures the stock cast chip bundle and cast controller, so the island can show the active cast and offer to
stop it from its own card.

## Targets

Both hooks are constructor hooks, on every constructor of the class (`hookConstructors`), and run after the
constructor.

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `com.android.systemui.statusbar.phone.ongoingcast.SamsungOngoingCastViewModel$SamsungCastChipBundle` | constructors | after | Saves the new bundle and hands it to the island, if the island exists. |
| `com.android.systemui.statusbar.phone.ongoingcast.SamsungOngoingCastController` | constructors | after | Saves the new controller and hands it to the island, if the island exists. |

The bundle class is the nested `SamsungCastChipBundle` inside `SamsungOngoingCastViewModel` in the package
`com.android.systemui.statusbar.phone.ongoingcast`.

## Args, fields and results

- Both hooks ignore constructor arguments and change nothing.
- No field of either class is read or written.
- The captured objects are the constructor hook's `thisObject`. They are kept until the island starts, then handed
  over by `init`.
- No class-present guard is used: a class that cannot be found is skipped by the name/constructor hook.

## Published signals

- `setCastBundle(bundle)` and `setCastController(controller)` at construction, when the island already exists.
- Both objects are also handed over at `init` when constructed before the island.

## Version differences

- The old code has no One UI or Android version branch for this group.
- On a build with AOSP-style System UI instead, the `cast` group is not the source of the cast bundle; the
  `aospchips` group supplies a feed bundle instead.

## Device check

On a One UI 8 or 9 phone, confirm that:

- both constructor hooks attach;
- starting screen casting makes the island show the cast card;
- stopping the cast from the island stops the stock cast session.
