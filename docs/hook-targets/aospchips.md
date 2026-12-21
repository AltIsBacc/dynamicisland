# Hook group: `aospchips`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/AospChips.java` (146 lines).

## Why the hook exists

System UI builds without Samsung's ongoing-activity classes (AOSP, Nothing OS) show calls, screen recording,
sharing and casting as status bar chips in one chip bundle. The island shows the same things, so the group takes
those chips out of the bundle before it is ranked and hands their live models to the island instead. Chips the
island has no card for (promoted app notifications) stay where they are.

## Install condition

The group is installed only when:

- `com.android.systemui.statusbar.phone.ongoingactivity.OngoingActivityController` does not exist, and
- `com.android.systemui.statusbar.chips.ui.viewmodel.OngoingActivityChipsViewModel` exists.

The unused `OngoingActivityChipModel$Inactive` class is loaded and its no-argument constructor is called with
accessibility set, to build the empty chip that replaces a hidden chip. If that fails, the group stops and the
stock chips stay.

The group also turns on the promoted-notification chip handling, because the island has cards for those
notifications too: `PromotedSource.setEnabled(true)`.

## Targets

All hooks are by member name, across every overload (`hookAll`), and run before the member. The first three are
hierarchy hooks (`hookAllHierarchy`).

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `com.android.systemui.statusbar.chips.ui.viewmodel.OngoingActivityChipsViewModel` | `rankChips`, `pickMostImportantChip` | before | Covers the bundle in `args[0]`. |
| `OngoingActivityChipsViewModel` | `access$pickMostImportantChip`, `access$createOutputModel`, `createOutputModel` | before | Same cover, but only when the experimental recovery setting is on. |

## Args, fields and results

- The bundle is the first argument. With the experimental recovery setting on, every argument is checked: the
  first object that declares a field named `screenRecord`, `shareToApp` or `castToOtherDevice` is used.
- Bundle fields read and written:
  - `screenRecord`, `shareToApp`, `castToOtherDevice`: the island has a card for these slots. A model is active
    when its class name contains `$Active`. An active model is copied into the island's feed and the bundle slot
    is set to the shared empty chip. The screen-recording slot is skipped (and the island feed set to `null`)
    when the screen-recording card setting is off, so the stock chip stays.
  - `call`: if the island covers the call (`callController != null` at install time) and the field is active, the
    bundle slot is set to the empty chip.
  - `notifs`: when it is a non-empty `java.util.List`, it is replaced with an empty list.
- The empty chip is used as a marker: a slot that already holds it is skipped, because the ranking pass re-enters
  with copies of the bundle.
- The island feed is an object with three volatile fields with the same names as the stock bundle fields
  (`screenRecord`, `shareToApp`, `castToOtherDevice`). It is handed to the island with `setCastBundle(feed)` when
  the feed changed and the island exists. A diagnostic fact lists which feed slots are non-empty.
- No field of the view model itself is read or written, no constructor is hooked, and no result is changed.

## Published signals

- `setCastBundle(feed)` when the active chip models changed.
- `onNotificationsSnapshot` is not part of this group; the promoted-source flag is a setting of the source layer.
- Settings read: `experimentalRecovery()`, `screenRecordingCard()`.

## Version differences

- The group is guarded by class presence, not by an SDK number. It is the non-Samsung (AOSP-style) chip path.
- The three compatibility hooks (`access$...`, `createOutputModel`) exist only on some builds and are active only
  with the experimental recovery setting.
- On One UI builds with Samsung's ongoing-activity controller, the `capsulehiding` group handles the stock chips
  and this group does nothing.

## Device check

On an AOSP-style phone (for example Nothing OS), confirm that:

- the `stock chips` fact says `AOSP chip bundle`;
- the cast, call, share and recording chips disappear from the status bar while the island shows their cards;
- a promoted notification chip the island has no card for stays in the status bar;
- with the screen-recording card setting off, the stock recording chip stays.
