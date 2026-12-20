package dev.android.dynamicisland.host.hooks.common.signals
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import dev.android.dynamicisland.host.reflection.Refl
import java.util.Set

object SignalsHooks {
    private const val SUI = "com.android.systemui"
    @Volatile private var shadeManager: Any? = null
    @Volatile private var barState = 0
    @Volatile private var dozing = false
    @Volatile private var windowState = 0

    fun install(cl: ClassLoader) {
        Refl.hookConstructors(cl, "com.android.systemui.shade.ShadeExpansionStateManager",
            SafeHook.after("shade ctor") { p -> listenToShade(cl, p) })
        Refl.hookConstructors(cl, "com.android.systemui.statusbar.StatusBarStateControllerImpl",
            SafeHook.after("state ctor") { p -> listenToBarState(cl, p) })
        Refl.hookConstructors(cl, "com.android.systemui.statusbar.window.StatusBarWindowStateController",
            SafeHook.after("window state ctor") { p -> listenToWindowState(cl, p) })
    }

    private fun listenToShade(cl: ClassLoader, p: de.robv.android.xposed.XC_MethodHook.MethodHookParam) {
        shadeManager = p.thisObject
        val listener = Refl.findClass("com.android.systemui.shade.ShadeExpansionListener", cl) ?: return
        val proxy = Refl.proxy(listener) { _, method, args ->
            if (method.name == "onPanelExpansionChanged" && args != null && args.size == 1) {
                val fraction = Refl.get(args[0], "fraction")
                if (fraction is Float) IslandBridge.setShadeExpansion(fraction)
            }
            null
        }
        Refl.call(p.thisObject, "addExpansionListener", proxy)
    }

    private fun listenToBarState(cl: ClassLoader, p: de.robv.android.xposed.XC_MethodHook.MethodHookParam) {
        val listener = Refl.findClass("com.android.systemui.plugins.statusbar.StatusBarStateController\$StateListener", cl) ?: return
        val proxy = Refl.proxy(listener) { _, method, args ->
            val oneArg = args != null && args.size == 1
            if (oneArg && method.name == "onStateChanged" && args!![0] is Int) {
                barState = args[0] as Int
                IslandBridge.setBarState(barState)
            } else if (oneArg && method.name == "onDozingChanged") {
                dozing = args!![0] == true
                IslandBridge.setDozing(dozing)
            }
            null
        }
        Refl.call(p.thisObject, "addCallback", proxy)
        val current = Refl.get(p.thisObject, "mState")
        if (current is Int) barState = current
    }

    @Suppress("UNCHECKED_CAST")
    private fun listenToWindowState(cl: ClassLoader, p: de.robv.android.xposed.XC_MethodHook.MethodHookParam) {
        if (p.args.isEmpty() || p.args[0] != 0) return
        val listener = Refl.findClass("com.android.systemui.statusbar.window.StatusBarWindowStateListener", cl) ?: return
        val listeners = Refl.get(p.thisObject, "listeners")
        if (listeners !is Set<*>) return
        val proxy = Refl.proxy(listener) { _, method, args ->
            if (method.name == "onStatusBarWindowStateChanged" && args != null && args.size == 1 && args[0] is Int) {
                windowState = args[0] as Int
                IslandBridge.setStatusBarWindowState(windowState)
            }
            null
        }
        (listeners as MutableSet<Any>).add(proxy)
    }
}