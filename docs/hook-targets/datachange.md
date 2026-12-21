# Hook group: `datachange`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/SystemUiHooks.java` (`hookDataChanges`,
`refreshAfter`).

## Why the hook exists

It captures Samsung's `OngoingActivityController` so the island can read the stock ongoing-activity list, and it
asks the island to refresh whenever the stock list, its data helper or the controller points change.

## Targets

All hooks are by member name, across every overload (`hookAll`).

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `...ongoingactivity.OngoingActivityController` | all constructors | after | Saves the new instance and hands it to the island, if the island exists. |
| `...ongoingactivity.OngoingActivityController` | `onAsyncInflationFinished`, `OaDataListChanged`, `add$1`, `update`, `update$1$1`, `remove`, `updateMediaChipData`, `removeOngoingActivityData`, `killGhost` | after | Asks the island to refresh. |
| `...ongoingactivity.OngoingActivityDataHelper` | `removeOngoingActivityByKey`, `updateOngoingList`, `notifyUpdateItemNowbarObservers`, `notifyRemoveItemNowbarObservers`, `setBaseActivityComponentName`, `notifyRankingStateChanged` | after | Asks the island to refresh. |

`...ongoingactivity` is the package `com.android.systemui.statusbar.phone.ongoingactivity`. The controller class is
`OngoingActivityController`; the helper class is `OngoingActivityDataHelper`.

A refresh is `IslandController.get().requestRefresh()` when the island exists; otherwise it does nothing.

## Args, fields and results

- Every hook ignores parameters and return values, and changes none of them.
- No field of either hooked class is read or written.
- The captured instance is the `thisObject` of the controller constructor hook. It is kept in a static field until
  the island starts, then handed over by `init`.
- No return type, parameter type or field type is assumed.

## Published signals

- `setOngoingActivityController(instance)` at construction, when the island already exists.
- refresh request after every listed change method.
- The controller instance is also handed over at `init` when it was constructed before the island.

## Version differences

- The old code has no explicit One UI or Android version branch. The method names include obfuscated-looking
  names (`add$1`, `update$1$1`), so the list is tied to Samsung's current controller shape.
- A method that is absent is skipped by the name hook; the other names still attach.

## Device check

On a One UI 8 or 9 phone, confirm that:

- the controller constructor hook attaches and the island receives the instance;
- starting and stopping a timer, navigation, recording or similar ongoing activity causes a refresh;
- the change-method hooks attach without a failure report, and a renamed method is recorded as not attached.
