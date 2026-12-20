package dev.android.dynamicisland.host.hooks.common.android16chips
import dev.android.dynamicisland.host.hooks.common.capsulehiding.CapsuleHidingHooks
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import android.view.View
import de.robv.android.xposed.XC_MethodHook
import dev.android.dynamicisland.host.reflection.Refl

object Android16ChipsHooks {
    private const val SUI = "com.android.systemui"
    private const val STATUS_BAR_FRAGMENT = "$SUI.statusbar.phone.fragment.CollapsedStatusBarFragment"
    private const val AOSP_CALL_CONTROLLER = "$SUI.statusbar.phone.ongoingcall.OngoingCallController"
    private val CALL_CHANGE_METHODS = arrayOf("sendStateChangeEvent", "updateChip", "removeChipInfo")

    fun install(cl: ClassLoader) {
        Refl.hookAll(cl, STATUS_BAR_FRAGMENT, "animateShow",
            SafeHook.before("animateShow (A16)") { p ->
                goneIfChipView(p, CapsuleHidingHooks.ids())
            })
        Refl.hookConstructors(cl, AOSP_CALL_CONTROLLER,
            SafeHook.after("call ctor (A16)") { p -> IslandBridge.onCallController(p.thisObject) })
        refreshAfter(cl, AOSP_CALL_CONTROLLER, "call change (A16)", *CALL_CHANGE_METHODS)
    }

    private fun refreshAfter(cl: ClassLoader, className: String, label: String, vararg methods: String) {
        val hook = SafeHook.after(label) { IslandBridge.refresh() }
        for (method in methods) Refl.hookAll(cl, className, method, hook)
    }

    private fun goneIfChipView(p: XC_MethodHook.MethodHookParam, ids: IntArray) {
        if (p.args.isEmpty() || p.args[0] !is View) return
        val view = p.args[0] as View
        if (view.id == View.NO_ID) return
        for (chipId in ids) {
            if (view.id == chipId) {
                view.animate().cancel()
                view.visibility = View.GONE
                p.result = null
                return
            }
        }
    }
}