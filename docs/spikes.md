# Phase 0 spikes (recorded)

## Spike 3: framework API, base module, resource/zygote hooks, reflection inventory

- Framework API linked by the build: `xposed-api-82.jar` (see app/libs). Target LSPosed version on the test phone must be recorded separately (no device in this VM).
- Base module default: `yukihook-runtime-xposed82` (matches the API the build links today). `libxposed` flavor stays a later option.
- Resource hooks: none. No use of `XResources` / `hookResources` / Resources Hook anywhere in `app/src/main`. YukiHook 1.5 removal of Resources Hook is therefore not a blocker.
- Zygote-phase hooks: none. Entry implements `IXposedHookLoadPackage` only; no `loadZygote` / `IXposedHookZygoteInit` usage. So `loadZygote` being xposed82-only is not a blocker.
- Reflection: all raw `java.lang.reflect` use in production lives behind `xposed/Refl.java` (422 lines) plus direct calls in 9 hook files. KavaRef migration touches `host.systemui.access` only. 40 main-source files reference `java.lang.reflect` (mostly tests); production count is 33 references across the xposed hook set.
- Conclusion: proceed with YukiHook 1.5 line, base module `xposed82`, no spike blockers for the host skeleton.

## Spike 1 / 2

- Spike 1 (coroutine in System UI on Handler-backed dispatcher): not runnable in this VM (no Samsung device). Design keeps dispatchers injected and the source registry an explicit list, so a failure degrades to a hand-written store.
- Spike 2 (APK size with/without R8): not measured here; keep rules for hook entry points and reflected names to be added with the first hooker.