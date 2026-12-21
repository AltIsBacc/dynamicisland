# Hook group: `shademediaplayer`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/ShadeMediaPlayer.java` (176 lines), with
`MediaPlayerBinding.java` (316), `MediaMeasure.java` (157), `MediaRowBackground.java` (204),
`HeldCard.java` (67), `RecordingRows.java` (31), `ContentMeasureHooks.java` (60) and `ShadeMaterialAppearance.java`
(274).

## Why the hook exists

It draws the island's media card in place of the stock media player of the notification shade
(`SecMediaControlPanel`, type `ENR`), so playback looks and behaves the same in the island and the shade. The
stock player view stays in the tree and still lays out and receives events; its draw and touch methods are
intercepted while the island has a media item for the session. When the island cannot show the session (setting
off, accessibility touch exploration on, options open), the stock player is used.

## Install condition

`SystemUiHooks` installs this group only on builds with blurred rows (`ActivatableNotificationView` declares
`isBlurBackground`, One UI 8+). The group stops if the blur row class is missing.

## Targets

All hooks are by member name, across every overload (`hookAll`), except the per-player methods, which are hooked
once per method with `XposedBridge.hookMethod`.

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `com.android.systemui.media.SecMediaControlPanel` | `bind` | after | When the call did not throw and `mType` is `ENR`: reads `mViewHolder.playerView` (must be a `ViewGroup`); hooks the player view class's `dispatchDraw(Canvas)`, `dispatchTouchEvent(MotionEvent)` and `onMeasure(int, int)` once each, and registers a per-player binding. |
| player view class | `dispatchDraw` | before | When the binding has an item: draws the island media card and sets the result to `null`. When recording is active: hides the row, cancels the binding and sets the result to `null`. On a failure it gives the player back to the stock path. |
| player view class | `dispatchTouchEvent` | before | Same decision for touch: turns the event into card gestures (button tap, seek drag, tap to open) and sets the result to the handled value (`true`); a recording row gets `true` and is hidden; without an item the stock method runs. |
| player view class | `onMeasure` | before | Sets the height spec (`args[1]`) to the exact card height for the item; `0` for a recording row; leaves the stock height when there is no item. |
| `com.android.systemui.qs.SecQSPanelResourcePicker`, `...qs.panelresource.SecQSPanelResourceNormalPicker`, `...qs.panelresource.SecQSPanelResourceWalletPicker` | `getMediaPlayerExpandHeight` | after | While a content view that holds our player is measuring, sets the result to the card height. |
| `...notification.row.NotificationContentView` | `onMeasure` | before and after | Shared once through `ContentMeasureHooks`. Before: for a content view that contains a registered player, forces the card height (or `0` for a recording row): saves and sets `mSmallHeight`, `mMinContractedHeight`, `mNotificationMaxHeight`, `mHeadsUpHeight`, and the layout heights of `mExpandedChild` and `mContractedChild`. After: restores all of them. |
| `...row.ActivatableNotificationView` | `initBackground` | after | Records whether the rebuilt row background was built for our player or the stock look. |
| `...row.ActivatableNotificationView` | `applyGradientBackground` | before | When this is an active media row and the call has 3 arguments: sets `args[2]` (accent) to `false`. |
| `...row.ActivatableNotificationView` | `isMediaNotification` | before | When the argument row is an active media row: sets the result to `false`, so the row does not get the stock transparent media background. |
| `...row.ActivatableNotificationView` | `isBlurBackground` | before and after | Remembers the notification of the row being asked, so `Notification.isColorized` can answer `false` for it; an inactive row is noted as rebuilt in the stock look. |
| `android.app.Notification` | `isColorized` | before | Sets the result to `false` for the notification set by the blur hook above (a colorized notification would not get the blur background the player needs). |

`...row` is `com.android.systemui.statusbar.notification.row`.

## Args, fields and results

- Panel fields read: `mType` (must be `ENR`), `mViewHolder.playerView`, `mController` (a `MediaController`),
  `mViewHolder.options` (a `View`; when it is visible the stock player runs). Row field `mEntryAdapter` is read
  for `getSbn()`.
- The row that holds the player is found by walking the parents until a view whose class name ends with
  `ExpandableNotificationRow`. The row background is rebuilt by calling `initBackground()`,
  `applyGradientBackground(width, height, false)` (only when active) and `updateBackground()`.
- A binding shows the island card scaled down to fit the player's height, centred. It draws a dark frosted card
  and keeps a redraw scheduled while the card animates; otherwise it redraws for the clock. A tap opens the media
  app through the island and collapses the panel (not on the lock screen); a horizontal drag on the seek bar
  keeps parent views from stealing the gesture.
- When the island has no item for a player for a moment, the last card is kept for up to 3 seconds, unless the
  reason is a plain one: setting off, touch exploration on, or options open.
- A recording session's media row is hidden (`RecordingRows` saves and restores the row visibility).
- Each player view, its binding, the hooked methods and the row-background state are kept in weak maps; the group
  keeps no strong reference to a player.
- No hook changes constructor arguments or panel fields. Hooks change only the results and arguments named above.

## Published signals

- No signal is published; the hooks read the island's media item and change the player view.
- Settings read: `shadeMediaPlayer()`, `limitFrameRate()`, `customCardRoundness()`, `cardCornerRadiusDp()`.
- Diagnostics live facts: `shade media player` (card held or bridged counts), `shade music glass` (glass
  render traces).

## Version differences

- The group is installed only on One UI 8+ (blur rows). There is no SDK branch inside the group.
- The panel type `ENR` is the shade media player; the lock screen player uses a different panel type and is not
  taken over by this group.
- The three resource-picker classes are alternatives; each that exists is hooked.

## Device check

On a One UI 8 or 9 phone, confirm that:

- playing music shows the island media card in the shade instead of the stock player, with working play/pause,
  seek and tap-to-open;
- with the shade media player setting off, touch exploration on, or the player options open, the stock player
  shows;
- on the lock screen the stock themed player shows (only the shade player is taken over);
- closing and reopening the shade keeps the row background as a card while the card shows;
- a recording notification's media row is hidden, and the row comes back when recording ends.
