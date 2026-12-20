package dev.android.dynamicisland.host.hooks.common.shademediaplayer
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

object ShadeMediaPlayerHooks {
    fun install(cl: ClassLoader) {
        android.util.Log.i("DynamicIsland", "shade media player: pending port")
    }
}