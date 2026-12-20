package dev.android.dynamicisland.host.hooks.common.cast
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import dev.android.dynamicisland.host.reflection.Refl

object CastHooks {
    private const val SUI = "com.android.systemui"
    private const val CAST_PACKAGE = "$SUI.statusbar.phone.ongoingcast."

    fun install(cl: ClassLoader) {
        Refl.hookConstructors(cl, CAST_PACKAGE + "SamsungOngoingCastViewModel\$SamsungCastChipBundle",
            SafeHook.after("cast bundle") { p -> IslandBridge.onCastBundle(p.thisObject) })
        Refl.hookConstructors(cl, CAST_PACKAGE + "SamsungOngoingCastController",
            SafeHook.after("cast ctor") { p -> IslandBridge.onCastController(p.thisObject) })
    }
}