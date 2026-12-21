# Hook group: `shadecardtheme`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/ShadeCardTheme.java` (160 lines) and
`ShadeMaterialAppearance.java` (274 lines, installed from `ShadeCardTheme.install`).

## Why the hook exists

The shade cards that belong to the island (live cards and the media player) are always dark, even when the system
theme is light. The stock light background, tint and colour curve would make their content unreadable. This
group keeps only those rows dark and never touches rows of other apps.

## Install condition

The group is installed only on builds with blurred shade rows: `SystemUiHooks` installs it only when
`com.android.systemui.statusbar.notification.row.ActivatableNotificationView` declares `isBlurBackground` (One UI
8+). On One UI 7 the card theme and media takeover are off.

## Targets

All hooks are by member name, across every overload (`hookAll`). All run on the System UI main thread.

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `...notification.row.ActivatableNotificationView` | `initBlurBackground`, `keepLandBlurClipInfo` | before and after | Before: marks `thisObject` as the row whose background is being built (thread-local). After: clears the mark. |
| `noticolorpicker.NotificationColorPicker` | `getColorCurvePreset` | after | While an island row is building its background and the result is a light curve preset, swaps it for the dark coefficients. |
| `...notification.row.NotificationBackgroundView` | `setCustomBackground` | after | Paints the background of an island row in the light theme with the dark fill, unless it is fully transparent. |
| `...notification.row.NotificationBackgroundView` | `setTint` | before | For an island row in the light theme, sets `args[0]` (the tint) to `0`, so the light tint does not wash out the dark fill. |
| `android.view.View` | `setClipToOutline` | before | When the argument is `true` and the view belongs to a row a frosted card has leased: sets the argument to `false`, so System UI cannot turn clipping back on around the card. |
| `...notification.row.ExpandableNotificationRow` | `getCustomClipPath` (hierarchy) | before | When a frosted card owns the row and the argument child is inside the leased area: reads the row's `getClipPath(false)` and, if it is a `Path`, sets the result to a rectangular clip with the same bounds, so the stock rounded clip does not cut the card's corners. |

## Args, fields and results

- Curve preset: a `float[]` of at least 7 values. Index 5 at or above `100.0f` marks the light preset. The result
  keeps the original alpha (`preset[0]`) and gets the dark coefficients
  `{0.4f, -23.0f, 5.0f, 250.0f, 21.6f, 141.5f}`.
- Fill: reads `mBackground` on the background view. It must be a `LayerDrawable` with at least one layer whose
  first layer is a `GradientDrawable`. When the gradient colours exist and are not all fully transparent, the
  colours are replaced by `{0xF0202022, 0xF0202022}` and the view is invalidated.
- A row is an island row when `ShadeLiveCards.isCardRow(row)` or `ShadeMediaPlayer.activeRow(row)` is true.
- A row is in the light theme when the night-mode mask of the row resources' configuration is not
  `UI_MODE_NIGHT_YES`.
- The background view belongs to a row when it is an `ActivatableNotificationView` itself, or one of at most 3
  ancestor views is.
- `ShadeMaterialAppearance` (used by live cards, media and the system popup skin) leases the stock perimeter while
  a frosted card draws:
  - it sets row background views' alpha to 0 (`mBackgroundNormal`, `mBackgroundDimmed` on the row), swaps
    `clipToOutline` to `false` and the outline provider for a transparent rectangular provider on the host and
    its ancestors up to the row;
  - it clears the host's background drawable while the card draws;
  - for a view whose class name ends with `QSMediaCornerRoundedView`, it turns the `mIsCornerRound` field off so
    the player's own circular clip does not cut the card corners;
  - every change is recorded and restored when the lease ends (owner gone or detached), with weak references so
    detached rows are not kept alive.
- Static class reference: the row class is `ActivatableNotificationView`.
- `refresh(row)` posts `initBackground()`, `updateBackground()` and `invalidate()` on the row; the live-card
  group calls it after a row is installed or restored.
- No constructor is hooked.

## Published signals

- No signal is published; only views and hook results are changed.
- Settings read: `customCardRoundness()` and `cardCornerRadiusDp()` are used by the material surfaces (not by
  the hooks above).
- Diagnostics facts from the material lease: `shade material perimeter`, `shade material corner clip`,
  `shade material clip`.

## Version differences

- The group is gated by the blur-row probe (`ActivatableNotificationView.isBlurBackground`), which marks One UI
  8+.
- The colour picker class name is `noticolorpicker.NotificationColorPicker`; the row and background class names
  are the One UI 8+ notification row classes.
- The dark colour-curve coefficients and fill colour are Samsung-specific constants.

## Device check

On a One UI 8 or 9 phone in the light system theme, confirm that:

- an island live card and the island media player in the shade stay dark with readable text;
- other apps' notification rows in the shade keep their normal light theme;
- in the dark theme nothing changes (the hooks skip light-theme rows);
- turning the theme while a card is shown repaints it dark, without a light flash.
