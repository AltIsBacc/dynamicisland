package dev.android.dynamicisland.xposed.integration;

import android.content.pm.ApplicationInfo;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import dev.android.dynamicisland.xposed.CrashGuard;
import dev.android.dynamicisland.xposed.Diagnostics;
import dev.android.dynamicisland.xposed.XLog;
import dev.android.dynamicisland.xposed.hooks.BriefPopupBridge;
import dev.android.dynamicisland.xposed.hooks.SystemUiHooks;

/** The System UI integration; app-specific integrations can live beside it without coupling to it. */
final class SystemUiIntegration implements PackageHook {
    private static final String SYSTEM_UI = "com.android.systemui";
    private static boolean installed;

    /** Path of the apk this code was loaded from (tells an old install from the new one), or "?". */
    private static String moduleApk() {
        try {
            String loader = String.valueOf(SystemUiIntegration.class.getClassLoader());
            int from = loader.indexOf("zip file \"");
            if (from >= 0) {
                int start = from + "zip file \"".length();
                return loader.substring(start, loader.indexOf('"', start));
            }
            return loader;
        } catch (Throwable t) {
            return "?";
        }
    }

    @Override
    public String packageName() {
        return SYSTEM_UI;
    }

    @Override
    public String name() {
        return "System UI";
    }

    @Override
    public void install(XC_LoadPackage.LoadPackageParam params) {
        if ((SYSTEM_UI + ":edgelighting").equals(params.processName)) {
            if (!installed) {
                installed = true;
                try {
                    BriefPopupBridge.install(params.classLoader);
                } catch (Throwable failure) {
                    XLog.e("brief popup bridge unavailable", failure);
                }
            }
            return;
        }
        boolean mainSystemUi = SYSTEM_UI.equals(params.processName);
        if (!mainSystemUi || installed) {
            return;
        }
        installed = true;
        Diagnostics.fact("entry", "module loaded into " + params.processName);
        Diagnostics.fact("module", CrashGuard.BUILD + " from " + moduleApk());
        ApplicationInfo appInfo = params.appInfo;
        if (!CrashGuard.enter(appInfo)) {
            Diagnostics.stage("crash guard", false,
                    new IllegalStateException("switched the module off for this System UI process"));
            CrashGuard.publishReportLater();
            return;
        }
        Diagnostics.stage("crash guard", true, null);
        try {
            SystemUiHooks.install(params.classLoader);
            Diagnostics.stage("hooks", true, null);
        } catch (Throwable t) {
            Diagnostics.stage("hooks", false, t);
            XLog.e("install failed", t);
        }
    }
}
