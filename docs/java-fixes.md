# Java fixes to port

`java-baseline` is `main` at `98c0e28`. Behaviour changes made in the old app since the rewrite's branch point
(`47625bb`) are listed here; each one is ported as a test when its feature is rebuilt. Refactors that do not change
behaviour are left out. Add a row each time `main` is merged in.

| Commit | Date | Behaviour to carry over | Ported as |
| --- | --- | --- | --- |
| `967d045` | 2026-12-18 | Keep the landscape settings row available after a choice rebuilds the page | pending |
| `9a2fd02` | 2026-12-18 | Wait for the lock-screen reveal timer before switching the landscape placement | pending |
| `521ae6b` | 2026-12-18 | Side camera island: cards grow out of the pill at the camera; touches on that edge reach the island | pending |
| `140f33a` | 2026-12-19 | Use second ticks for steady chronometers | pending |
| `c635607` | 2026-12-19 | Keep background media visible beside focused playback | pending |
| `6dcceba` | 2026-12-19 | Add rotation-aware island handoff | pending |
| `af2b872` | 2026-12-19 | Keep rotation handling scoped to display changes | pending |
| `1c86764` | 2026-12-19 | Coalesce callbacks during rotation handoff | pending |
| `827c670` | 2026-12-19 | Hide the island window through display rotation | pending |
| `45f3f9e` | 2026-12-19 | Use a fade-only rotation dismiss | pending |
| `51a0406` | 2026-12-19 | Hide island immediately on rotation | pending |
| `c3dc1e7` | 2026-12-19 | Hide island surface immediately on rotation | pending |
