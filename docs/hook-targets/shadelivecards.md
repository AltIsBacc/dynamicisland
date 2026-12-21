# Hook group: `shadelivecards`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/ShadeLiveCards.java` (234 lines), with helpers
`CardRowState.java` (325), `LiveCardView.java` (357), `RemoteCardContent.java` (94), `ActionButtonHitTest.java`
(31), `ContentMeasureHooks.java` (60) and `DarkRemote.java` (146).

## Why the hook exists

It replaces the content of a notification row in the shade with an island card for the same live activity, so a
live activity looks the same in the shade as in the island. The stock row, its notification and its gesture
handling stay; only the content view's child views are swapped. Any layout that is not as expected restores the
stock content.

## Targets

Install guards: the group stops if `ExpandableNotificationRow` is missing, if its optional
`isActionButtonLongClick` hook cannot attach, if the binder's `access$apply` hook cannot attach, or if the shared
`NotificationContentView.onMeasure` or `getMinHeight` hook cannot attach.

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `com.android.systemui.statusbar.notification.row.ExpandableNotificationRow` | `isActionButtonLongClick` (2 parameters; only if declared) | before and after | Before: reads `mPrivateLayout`; for an installed card, temporarily sets the layout's `mExpandedChild` to the card during Samsung's synchronous button hit test (`ActionButtonHitTest`), only while `mContractedChild` is the card and `mExpandedChild` is `null`. After: puts `mExpandedChild` back to `null` if it is still the card. |
| `...row.NotificationRowContentBinderImpl$Companion` | `access$apply` | before and after | Before: takes the row from `args[8]`, reads its `mPrivateLayout`, and puts the stock children back into the layout (`CardRowState.exposeOriginals`). After: swaps the card back in (`concealOriginals`); if System UI built new stock children instead, gives up the old card and binds a fresh one. |
| `...row.NotificationContentView` | `onMeasure` | before and after | Shared once through `ContentMeasureHooks`. Before: for a card row, saves the limits `mSmallHeight`, `mMinContractedHeight`, `mHeadsUpHeight` and sets each to the card height plus the layout's vertical insets. After: when the measure succeeded, raises the measured height if the content view reported less than the card needs; then restores the limits (nested measures use a stack). |
| `...row.NotificationContentView` | `getMinHeight` | after | Sets the result to the card's measured height (or its wanted height before measure) plus the layout's padding and card margins. |
| `...row.wrapper.NotificationViewWrapper` | `needsInversion` | before | When `mView` is an island card, sets the result to `false`: the card is already dark and must not be colour-inverted. |
| `...row.NotificationRowContentBinderImpl$AsyncInflationTask` | `onAsyncInflationFinished` | after | When the call did not throw, reads the `row` field and binds a card to that row. |

All hooks are by member name, across every overload. Everything runs on the System UI main thread.

## Args, fields and results

- Row fields read: `mPrivateLayout` (a `ViewGroup`), `mExpandable` (written to `false` while a card is shown and
  restored later), `mEntryAdapter` or `mEntry` (whichever exists; `getKey()` gives the notification key).
- Content view fields read and written: `mContractedChild`, `mExpandedChild`, `mHeadsUpChild`, `mSmallHeight`,
  `mMinContractedHeight`, `mHeadsUpHeight`, `mExpandable`, `mIsHeadsUp`. Required methods on the content view:
  `setContractedChild(1)`, `setExpandedChild(1)`, `setHeadsUpChild(1)`, `updateExpandButtons(1)`,
  `selectLayout(2)`. A missing field or method aborts the card binding and restores the row.
- Row method called: `notifyHeightChanged(String, boolean)`; `doLongClickCallback(int, int)` for a forwarded long
  press.
- A card is installed only when the island has an item for the key (`itemForKey(key)`), the island is not
  showing it as an island card at the same time, and the system-popup setting is off or the row is not a heads-up
  row. The card replaces the contracted child and the heads-up child (if the row had one); the expanded child is
  set to `null`. After install, the content view is laid out again: `selectLayout(false, true)`, `requestLayout`,
  `notifyHeightChanged("island live card", false)`, and the row background is refreshed through `ShadeCardTheme`.
- The card itself is a `FrameLayout` (`LiveCardView`) that draws the island shade card. When the island item has
  custom `RemoteViews`, `RemoteCardContent` inflates them into the card (14 dp padding, 300 dp maximum height),
  updates them in place when the layout id is the same, and lifts dark text colours for the dark card
  (`DarkRemote`: WCAG contrast below 4.5 lifted towards 7.0, hue and alpha kept).
- Touch: a tap opens the live item through the island; a long press is forwarded to the stock row's
  `doLongClickCallback` in row coordinates; buttons and seek bars are handled by the card. Any failure restores
  the stock row (`CardRowState.restore`).
- No constructor is hooked.

## Published signals

- No signal is published; the hooks read the island state and change the row views.
- Settings read: `systemPopupStyle()` (heads-up rows keep the stock content when the system popup style is on).
- Diagnostics facts: `shade live card geometry` (card and ancestor sizes and clip flags while the frosted
  material is on); logs for card installed, restored, given up and failed.

## Version differences

- The group is installed on every version. It has no SDK branch.
- The Samsung long-press hit test is optional: `isActionButtonLongClick` is hooked only when the row declares it;
  older builds without it do not need the guard.
- The hooked names use fields and methods from the One UI 8+ row shape (`mPrivateLayout`, `access$apply`,
  `mHeadsUpChild`, the three content height limits).

## Device check

On a One UI 8 or 9 phone, confirm that:

- a live notification that the island shows as a card (for example a timer or a sports match) shows the island
  card in the shade too, and not the stock row content;
- tapping the card opens the activity, a button on the card works, and long-pressing opens the stock menu;
- a normal notification row and its expanded state are unchanged;
- a failed bind restores the stock row and the log shows the failure once;
- with the system popup style on, an incoming live notification's heads-up keeps the stock content.
