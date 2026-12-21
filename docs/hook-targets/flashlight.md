# Hook group: `flashlight`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/SystemUiHooks.java` (`hookFlashlight`).

## Why the hook exists

It captures Samsung's flashlight controller. That controller sets the torch level and remembers the level for the
quick-settings tile, so the island uses it to set the torch level and stay in step with the stock tile.

## Targets

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `com.android.systemui.statusbar.policy.SecFlashlightControllerImpl` | all constructors (`hookConstructors`) | after | Saves the new instance and hands it to the island, if the island exists. |

The group stops at once when `SecFlashlightControllerImpl` does not exist. The island then sets the torch level
through the camera service itself.

## Args, fields and results

- The hook ignores constructor arguments and changes nothing.
- No field of the hooked class is read or written.
- The captured instance is the constructor hook's `thisObject`. It is kept until the island starts, then handed
  over by `init`.
- No method of the controller is hooked by this group.

## Published signals

- `setFlashlightController(instance)` at construction, when the island already exists.
- The instance is also handed over at `init` when constructed before the island.

## Version differences

- The group is guarded by the presence of `SecFlashlightControllerImpl`, not by an SDK number.
- On a build without that class, the group does nothing and the island uses the camera service.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the flashlight controller constructor hook attaches;
- the island's torch card turns the torch on and off, and the quick-settings torch tile follows the same state;
- changing the torch level from the island is remembered by the stock tile.
