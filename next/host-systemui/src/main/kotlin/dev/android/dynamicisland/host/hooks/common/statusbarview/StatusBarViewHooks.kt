package dev.android.dynamicisland.host.hooks.common.statusbarview
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import android.view.View
import de.robv.android.xposed.XC_MethodHook
import dev.android.dynamicisland.host.reflection.Refl

object StatusBarViewHooks {
    private const val SUI = "com.android.systemui"
    private const val STATUS_BAR_VIEW_CONTROLLER = "$SUI.statusbar.phone.PhoneStatusBarViewController"

    fun install(cl: ClassLoader) {
        Refl.hookAll(cl, STATUS_BAR_VIEW_CONTROLLER, "onViewAttached",
            SafeHook.after("onViewAttached") { p ->
                val bar = statusBarViewOf(p)
                if (bar != null) IslandBridge.onStatusBarViewAttached(bar)
            })
        Refl.hookAll(cl, STATUS_BAR_VIEW_CONTROLLER, "onViewDetached",
            SafeHook.after("onViewDetached") { p ->
                val bar = statusBarViewOf(p)
                if (bar != null) IslandBridge.onStatusBarViewDetached(bar)
            })
    }

    private fun statusBarViewOf(p: XC_MethodHook.MethodHookParam): View? {
        val view = Refl.get(p.thisObject, "mView")
        return view as? View
    }
}