## READS_SHARED_LIST
- CallSource.java:114: scans `out` for an existing CALL card before adding its own.
- RecorderNotificationSource.java:223: scans `out` for an existing RECORDING card before adding its own.
- RuleSource.java:230: scans `out` for existing `oa:` items.
- PromotedSource.java:141: scans `out` for existing sourceKeys before adding its own.
- ProgressSource.java:180: calls `out.removeIf(...)`; line 183 scans `out` for `oa:`/`live:` items.
