package dev.fortnitefix

import android.app.Activity
import android.app.Dialog
import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.graphics.drawable.Icon
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.IXposedHookZygoteInit
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class MainHook : IXposedHookLoadPackage, IXposedHookZygoteInit {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != TARGET) return
        log("loaded in ${lpparam.processName}")

        // Crash 2: "Invalid notification (no valid small icon)" from the download worker.
        runCatching {
            XposedBridge.hookAllMethods(NotificationManager::class.java, "notify", iconFixer)
            XposedBridge.hookAllMethods(Service::class.java, "startForeground", iconFixer)
        }.onFailure { log("notification hooks failed: $it") }

        // Crash 1: Dialog.setContentView(0) -> Resources$NotFoundException.
        runCatching {
            XposedBridge.hookAllMethods(Dialog::class.java, "setContentView", layoutZeroGuard)
        }.onFailure { log("dialog hook failed: $it") }

        // Crash 3: PermissionHelper lookup fails -> null jclass -> JNI abort.
        // ClassLoader.loadClass is deliberately NOT hooked: it is on the path of class loading
        // app-wide (the likely cause of the launch hang). This is a one-time check instead.
        runCatching { providePermissionHelper(lpparam.classLoader) }
            .onFailure { log("PermissionHelper fallback failed: $it") }
        // Crash 4: Firebase has no config, so this thunk throws IllegalStateException into
        // native code, which aborts with "No pending exception expected".
        runCatching {
            XposedHelpers.findAndHookMethod(
                GAME_ACTIVITY,
                lpparam.classLoader,
                "AndroidThunkJava_Firebase_EnableFirebaseAutoInit",
                Boolean::class.javaPrimitiveType,
                firebaseGuard,
            )
        }.onFailure { log("firebase hook failed: $it") }
        log("hooks installed")
    }

    override fun initZygote(startupParam: IXposedHookZygoteInit.StartupParam) {
        modulePath = startupParam.modulePath
    }

    private lateinit var modulePath: String

    /**
     * If the app's class loader can't see PermissionHelper, append this module's APK to its dex
     * path so the bundled stub resolves there. If the app has its own copy, change nothing.
     */
    private fun providePermissionHelper(loader: ClassLoader) {
        if (runCatching { loader.loadClass(PERMISSION_HELPER) }.isSuccess) {
            log("PermissionHelper PRESENT in app class loader; stub not added")
            return
        }
        XposedHelpers.callMethod(loader, "addDexPath", modulePath)
        val stub = loader.loadClass(PERMISSION_HELPER)
        log("PermissionHelper ABSENT in app class loader; added bundled stub")

        // The stub now lives in the app's loader, so reach it by reflection, not by direct
        // reference (which would be the module loader's separate copy).
        val setActivity = stub.getMethod("setActivity", Activity::class.java)
        XposedBridge.hookAllMethods(Activity::class.java, "onResume", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: XC_MethodHook.MethodHookParam) {
                setActivity.invoke(null, param.thisObject)
            }
        })
    }

    private val firebaseGuard = object : XC_MethodHook() {
        override fun afterHookedMethod(param: XC_MethodHook.MethodHookParam) {
            val error = param.throwable as? IllegalStateException ?: return
            log("swallowed Firebase error: ${error.message}")
            param.result = null // also clears the throwable
        }
    }

    private val iconFixer = object : XC_MethodHook() {
        override fun beforeHookedMethod(param: XC_MethodHook.MethodHookParam) {
            for (arg in param.args) {
                if (arg is Notification) patch(arg)
            }
        }
    }

    private val layoutZeroGuard = object : XC_MethodHook() {
        override fun beforeHookedMethod(param: XC_MethodHook.MethodHookParam) {
            if (param.args.firstOrNull() == 0) {
                log("blocked Dialog.setContentView(0)")
                param.result = null
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun patch(n: Notification) {
        try {
            if (n.smallIcon != null) return
            val res = android.R.drawable.stat_sys_download
            val icon = Icon.createWithResource("android", res)
            n.icon = res
            try {
                XposedHelpers.setObjectField(n, "mSmallIcon", icon)
            } catch (e: Throwable) {
                XposedHelpers.callMethod(n, "setSmallIcon", icon)
            }
            log("added missing small icon to notification")
        } catch (t: Throwable) {
            log("patch failed: $t")
        }
    }

    private fun log(msg: String) = XposedBridge.log("[FortniteFix] $msg")

    private companion object {
        const val TARGET = "com.epicgames.fortnite"
        const val GAME_ACTIVITY = "com.epicgames.unreal.GameActivity"
        const val PERMISSION_HELPER = "com.google.vr.sdk.samples.permission.PermissionHelper"
    }
}
