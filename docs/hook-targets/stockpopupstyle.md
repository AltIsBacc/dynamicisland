# Hook group: `stockpopupstyle`

Source: `app/src/main/java/dev/android/dynamicisland/xposed/hooks/StockPopupStyle.java` (246 lines), with
`ShadeMaterialAppearance.java` (274 lines).

## Why the hook exists

It skins the stock heads-up popup in place when the system popup style option is on. It is not a second
notification presenter: the original heads-up child, wrappers, actions and RemoteInput views stay attached and
receive their original events. No pin decisions, timers, touch listeners, dimensions or visibility policies are
replaced here. The popup gets the same dark frosted material as the island cards and readable text.

## Install condition

The group stops unless `com.android.systemui.statusbar.notification.row.NotificationContentView` declares both
fields `mHeadsUpChild` and `mVisibleType`. Both hooks must attach.

## Targets

All hooks are by member name, across every overload (`hookAll`).

| Class | Member | Point | What it does at the hook point |
| --- | --- | --- | --- |
| `...row.NotificationContentView` | `onAttachedToWindow` | after | Starts watching the content view: creates a state object (weak map by content view) and adds it as an `OnPreDrawListener` on the view's tree observer. |
| `...row.NotificationContentView` | `onDetachedFromWindow` | before | Removes the content view from the weak map, removes the pre-draw listener and restores the popup appearance. |

All work is done from the pre-draw listener, on the System UI main thread.

## Args, fields and results

- Content view fields read (none written): `mIsHeadsUp`, `mHeadsUpAnimatingAway`, `mVisibleType`,
  `mHeadsUpChild`, `mExpandedChild`, `mContainingNotification`, `mEntryAdapter` or `mEntry` (whichever exists).
- A popup is eligible when the system popup style setting is on, the content view is shown, and:
  - `mVisibleType` is `2` (heads-up) and the child is `mHeadsUpChild`; or
  - `mVisibleType` is `1` (expanded), the containing notification is pinned (`isPinned()`), and the child is
    `mExpandedChild`. This covers a pinned popup that switches to the expanded child for its native reply editor.
    A regular expanded notification in the shade is not styled.
- On an eligible popup:
  - any live card previously installed by the shade card group in this content view is restored first;
  - the child's background is replaced by a material drawable (the same frosted surface as island cards; the
    fallback is the dark fill `0xFF141416` with a 0.5 dp white `0x38FFFFFF` outline; corner radius is the
    custom card radius setting or width × 100 / 1072, capped at half the height). The original background is
    kept and restored;
  - dark text colours (luminance below 0.3) are lifted to L* 100 through `ColorStateList.withLStar(100)`, keeping
    the disabled/pressed states and alpha; original colours are restored later;
  - the material appearance lease is synced on the child (keeping the host background), so stock outlines do not
    clip the frosted surface;
  - the notification key is read from the containing notification's entry (`getSbn()` or field `mSbn`) and the
    island is told the popup changed (`onSystemPopupChanged`, posted on the content view).
- When the content is no longer eligible (shade expanded, redaction, unpin), the child background, text colours,
  material appearance and backdrop are restored, and the island is told again when the state changed.
- The group exposes `isShowing(key)` and `refresh()` (re-prepares visible popups when the setting changes).

## Published signals

- `onSystemPopupChanged()` on the island after a popup is skinned or restored.
- `isShowing(key)` lets the island check whether a notification is shown as a system popup.
- Settings read: `systemPopupStyle()`, `customCardRoundness()`, `cardCornerRadiusDp()`.
- Diagnostics fact: `system popup renderer` when the hooks attach.

## Version differences

- The old code has no One UI or Android version branch. The field probe decides whether the build has the
  heads-up content shape the group knows.
- The pinned popup expanding to the expanded child is handled by the `mVisibleType == 1` and `isPinned()` check.
- `mEntryAdapter` and `mEntry` are both tried for the notification entry.

## Device check

On a One UI 8 or 9 phone, confirm that:

- with the system popup style on, an incoming heads-up popup has the dark card material and readable text;
- replying to a pinned popup still opens the stock reply editor, styled;
- unfolding the shade or dismissing the popup restores the stock appearance;
- a normal expanded notification in the shade is not styled;
- with the option off, the popup is unchanged.
