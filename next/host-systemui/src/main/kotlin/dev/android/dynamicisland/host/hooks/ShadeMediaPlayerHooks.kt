package dev.android.dynamicisland.host.hooks

object ShadeMediaPlayerHooks {
    fun install(cl: ClassLoader) {
        android.util.Log.i("DynamicIsland", "shade media player: pending port")
    }
}