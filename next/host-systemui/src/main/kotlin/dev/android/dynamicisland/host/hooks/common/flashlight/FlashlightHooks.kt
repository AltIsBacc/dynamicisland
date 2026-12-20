package dev.android.dynamicisland.host.hooks.common.flashlight
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import dev.android.dynamicisland.host.reflection.Refl

object FlashlightHooks {
    private const val SUI = "com.android.systemui"
    fun install(cl: ClassLoader) {
        val controller = "$SUI.statusbar.policy.SecFlashlightControllerImpl"
        if (!Refl.hasClass(controller, cl)) return
        Refl.hookConstructors(cl, controller,
            SafeHook.after("flashlight ctor") { p -> IslandBridge.onFlashlightController(p.thisObject) })
    }
}