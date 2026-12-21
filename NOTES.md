## READS_SHARED_LIST
- CallSource.java:114: scans `out` for an existing CALL card before adding its own.
- RecorderNotificationSource.java:223: scans `out` for an existing RECORDING card before adding its own.
- RuleSource.java:230: scans `out` for existing `oa:` items.
- PromotedSource.java:141: scans `out` for existing sourceKeys before adding its own.
- ProgressSource.java:180: calls `out.removeIf(...)`; line 183 scans `out` for `oa:`/`live:` items.

## BASELINE
Not measured: `adb devices` shows no attached Android device in this cloud VM, so the 60-second
device scenario (music playing, charging, progress notification, screen on) and
`adb shell settings put global dynamicisland_profiler 1` could not run.

## DIRTY_AUDIT
| Source | Collect changes with time without own tick? | Tick / timer | Shared list read | Decision |
|---|---|---|---|---|
| OaSource | No timed expiry in `collect`; held clocks change on notification snapshots. | Speaker `notifyTick` only. No extra timer added because its collect output has no time-only expiry. | No | Cacheable; depends on foreground |
| MediaSource | Yes (paused timeout). | Existing `tick` calls `notifyUpdated()`; collect re-posts it; `foregroundRetry` also notifies. | No | Cacheable; depends on foreground |
| PrivacySource | Yes (use hold expiry). | Existing `tick` calls `notifyUpdated()` and re-posts to earliest expiry. | No | Cacheable; depends on foreground |
| PromotedSource | No | Notification updates call `notifyUpdated()`. | Yes (`out`) | ALWAYS_COLLECT |
| ProgressSource | No | Existing `tick` calls `notifyUpdated()`. | Yes (`out`) | ALWAYS_COLLECT |
| RuleSource | Yes (rule expiry). | Existing `expiryTick` calls `notifyUpdated()`. | Yes (`out`) | ALWAYS_COLLECT |
| CallSource | No | Notification updates post `notifyUpdated()`. | Yes (`out`) | ALWAYS_COLLECT |
| IncomingCallSource | No | Notification snapshot updates drive it. | No | Cacheable; depends on foreground |
| CastSource | No | Cast bundle update requests refresh. | No | Cacheable |
| RecorderNotificationSource | No (chrono base is stored in the item). | Notification updates call `notifyUpdated()`. | Yes (`out`) | ALWAYS_COLLECT |
| EventSource | Yes (event expiry). | Existing `tick` calls `notifyUpdated()` and is re-posted by collect. | No | Cacheable |
| ChargingSource | Yes (sampled values). | Existing `tick` calls `notifyUpdated()` every refresh interval. | No | Cacheable |
| HeadsetSource | Yes (announcement expiry). | Existing `expire` calls `notifyUpdated()`. | No | Cacheable |
| HotspotSource | Yes (traffic sample). | Existing `refresh` calls `notifyUpdated()`. | No | Cacheable |
| UnlockSource | Yes (card expiry). | Existing `expire` calls `notifyUpdated()`. | No | Cacheable |
| TorchSource | Yes (off-controls expiry, ramp). | Existing timers call `notifyUpdated()`. | No | Cacheable |
| PeekSource | Yes (card expiry). | Existing `tick` calls `notifyUpdated()`; collect re-posts it. | No | Cacheable |
| PlacementPreviewSource | Yes (preview recheck). | Existing `recheck` calls `notifyUpdated()`. | No | Cacheable |

`view/media/MediaFx` uses `item.seq` only as a tie-breaker; cached items are the same instances, so `seq` stays stable.

## COMMIT6
Kept after code review. The device measurement in 6a/6d could not be run here (no attached device), so no
revert was made; re-run the 6a scenario on a device to confirm the 10% threshold.
