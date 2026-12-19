package dev.android.dynamicisland.xposed.integration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Dispatches load-package callbacks to integrations that explicitly own that package. */
public final class PackageHookRegistry {
    private static final PackageHookRegistry DEFAULT = new PackageHookRegistry(
            Collections.singletonList(new SystemUiIntegration()));

    private final List<PackageHook> hooks;

    PackageHookRegistry(List<PackageHook> hooks) {
        this.hooks = Collections.unmodifiableList(new ArrayList<>(hooks));
    }

    public static PackageHookRegistry getDefault() {
        return DEFAULT;
    }

    public List<PackageHook> forPackage(String packageName) {
        List<PackageHook> matches = new ArrayList<>();
        for (PackageHook hook : hooks) {
            if (hook.packageName().equals(packageName)) {
                matches.add(hook);
            }
        }
        return Collections.unmodifiableList(matches);
    }
}
