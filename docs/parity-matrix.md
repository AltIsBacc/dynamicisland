# Parity matrix (Kotlin rewrite)

Tiers: **Must** = required for cutover, **Should** = port if time allows, **Later** = cuttable, **Cut** = not ported.

## Sources (waves A-E)

| Wave | Source | Size (lines) | Tier |
| --- | --- | --- | --- |
| A | Charging (session, state, rate) | 542 | Must |
| A | Headset | 145 | Must |
| A | Hotspot | 229 | Must |
| A | Unlock | 186 | Must |
| A | Placement preview | 50 | Must |
| A | Cast | 234 | Must |
| A | Privacy | 312 | Must |
| B | Media | 869 | Must |
| B | Output | 208 | Must |
| B | Cover accent | 63 | Should |
| B | Foreground gate | 53 | Must |
| B | App assets | 75 | Should |
| C | Events (ringer, Bluetooth, ...) | 725 | Must |
| C | Bluetooth grouping/icon | 169 | Should |
| C | Torch | 536 | Should |
| D | Ongoing (Oa*, progress binder) | 1309 | Must |
| D | Notifications (rules, peeks, OTP, progress, recorder, promoted, ...) | 2525 | Must |
| E | Calls (card builder, source, detector, incoming, WhatsApp clock) | 1150 | Must |

## Other features

| Feature | Size today | Tier |
| --- | --- | --- |
| Rendering core (pill, bubble, card stack, springs, window, placement) | ~17700 | Must |
| Heads-up takeover and incoming-call banner | ~953 | Must |
| Crash guard, diagnostics, hook groups | ~6407 | Must |
| Settings app, basic pages | ~6894 | Must (simplified) |
| Shade integration | ~1546 | Should |
| Rules manager and wizard | ~1483 | Should |
| Offline settings search (Korean initials) | ~481 | Later |
| iMode presentation | ~1111 | Later |
| Frosted material and shader | ~779+ | Later |
| Lottie icons | ~1475 | Later |
| Torch beam visual | ~247 | Later |