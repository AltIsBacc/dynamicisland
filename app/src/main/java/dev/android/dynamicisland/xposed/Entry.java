package dev.android.dynamicisland.xposed;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import dev.android.dynamicisland.xposed.integration.PackageHook;
import dev.android.dynamicisland.xposed.integration.PackageHookRegistry;

/**
 * LSPosed entry point (named in {@code assets/xposed_init}). Routes each package callback to its
 * registered integration; individual integrations decide which processes they need.
 */
public final class Entry implements IXposedHookLoadPackage {
    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        for (PackageHook hook : PackageHookRegistry.getDefault().forPackage(lpparam.packageName)) {
            try {
                hook.install(lpparam);
            } catch (Throwable failure) {
                XLog.e("package integration " + hook.name() + " failed", failure);
            }
        }
    }
}
