package dev.android.dynamicisland.host.hooks.framework

import android.util.Log
import de.robv.android.xposed.XC_MethodHook

/**
 * An XC_MethodHook that never lets its own code throw into the hooked method.
 */
abstract class SafeHook(private val label: String) : XC_MethodHook() {
    override fun beforeHookedMethod(param: MethodHookParam) {
        try {
            before(param)
        } catch (t: Throwable) {
            Log.e("DynamicIsland", "before $label", t)
        }
    }

    override fun afterHookedMethod(param: MethodHookParam) {
        try {
            after(param)
        } catch (t: Throwable) {
            Log.e("DynamicIsland", "after $label", t)
        }
    }

    open fun before(param: MethodHookParam) {}
    open fun after(param: MethodHookParam) {}

    companion object {
        fun before(label: String, body: (MethodHookParam) -> Unit): SafeHook =
            object : SafeHook(label) {
                override fun before(param: MethodHookParam) = body(param)
            }

        fun after(label: String, body: (MethodHookParam) -> Unit): SafeHook =
            object : SafeHook(label) {
                override fun after(param: MethodHookParam) = body(param)
            }
    }
}