package dev.android.dynamicisland.xposed.integration;

import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** A package-scoped Xposed integration, isolated from hooks for other processes and apps. */
public interface PackageHook {
    String packageName();

    String name();

    void install(XC_LoadPackage.LoadPackageParam params);
}
