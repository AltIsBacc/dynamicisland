package dev.android.dynamicisland.host.hooks.common.calls
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import dev.android.dynamicisland.host.reflection.Refl

object CallsHooks {
    private const val SUI = "com.android.systemui"
    private const val CALL_PACKAGE = "$SUI.statusbar.phone.ongoingcall."
    private const val SAMSUNG_CALL_CONTROLLER = CALL_PACKAGE + "SamsungOngoingCallController"
    private val CALL_CHANGE_METHODS = arrayOf("sendStateChangeEvent", "updateChip", "removeChipInfo")

    fun install(cl: ClassLoader) {
        if (!Refl.hasClass(SAMSUNG_CALL_CONTROLLER, cl)) return
        Refl.hookConstructors(cl, SAMSUNG_CALL_CONTROLLER,
            SafeHook.after("call ctor") { p -> IslandBridge.onCallController(p.thisObject) })
        refreshAfter(cl, SAMSUNG_CALL_CONTROLLER, "call change", *CALL_CHANGE_METHODS)
    }

    private fun refreshAfter(cl: ClassLoader, className: String, label: String, vararg methods: String) {
        val hook = SafeHook.after(label) { IslandBridge.refresh() }
        for (method in methods) Refl.hookAll(cl, className, method, hook)
    }
}