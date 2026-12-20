package dev.android.dynamicisland.host.hooks.common.init
import dev.android.dynamicisland.host.hooks.common.capsulehiding.CapsuleHidingHooks
import dev.android.dynamicisland.host.hooks.common.wakefulness.WakefulnessHooks
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import android.app.Application
import android.app.Instrumentation
import de.robv.android.xposed.XC_MethodHook
import dev.android.dynamicisland.host.reflection.Refl

object InitHooks {
    private const val SUI = "com.android.systemui"

    fun install(cl: ClassLoader) {
        val hook = SafeHook.before("app onCreate") { p -> startIsland(cl, p) }
        de.robv.android.xposed.XposedBridge.hookAllMethods(Instrumentation::class.java, "callApplicationOnCreate", hook)
    }

    private fun startIsland(cl: ClassLoader, p: XC_MethodHook.MethodHookParam) {
        val app = p.args.firstOrNull() as? Application ?: return
        if (app.packageName != SUI) return
        CapsuleHidingHooks.resolveIds(app.resources)
        IslandBridge.onAppCreated(app, cl)
        WakefulnessHooks.applyInitialState()
        android.util.Log.i("DynamicIsland", "SystemUI hooks installed (SDK ${android.os.Build.VERSION.SDK_INT})")
    }
}