package dev.android.dynamicisland.host.hooks.shadeperf
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

object ShadePerfHooks {
    fun install(cl: ClassLoader) {
        android.util.Log.i("DynamicIsland", "shade perf hooks: pending port")
    }
}