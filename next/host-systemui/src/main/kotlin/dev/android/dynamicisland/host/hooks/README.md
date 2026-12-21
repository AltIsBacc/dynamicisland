# Host hook groups

This package holds the hook layer of `:host-systemui`. It was cleared for the ground-up rebuild: no code here is
copied from the old Java app, and no hooker is ported line by line. System UI facts come from
`docs/hook-targets/<group>.md`.

## Folder layout

```
hooks/
  framework/           the hook group framework: lifecycle, attach guard, signals, diagnostics
  common/<group>/      a hook group that runs on every supported flavor and SDK
  <flavor>/<sdk>/      only a real difference between flavors or Android versions
```

- **`framework/`** is generic. It knows hooks, their guards and their diagnostics. It does not know System UI
  class names.
- **`common/<group>/`** is one hook group. The folder name is the group name used in `docs/hook-targets/` when a
  page exists. Each group declares its targets, signals and variants as data, and its hooker is written fresh
  against the framework.
- **`<flavor>/<sdk>/`** holds a variant only where a real behavior difference exists between flavors (`samsung`,
  `aosp`) or Android versions. A difference that is detectable from the presence of a class or member is a
  capability probe, not a new folder.

Each group loads inside its own guard. A group that fails to attach is recorded in diagnostics and the other
groups keep running. Groups stay dark behind their switch until their device check passes.

## State

Phase 0 item 3 is done: the copied Java and the Java-derived host Kotlin are gone, and the old empty version
folders are gone. The group framework and the fresh hookers are built in the later phases of the plan.
