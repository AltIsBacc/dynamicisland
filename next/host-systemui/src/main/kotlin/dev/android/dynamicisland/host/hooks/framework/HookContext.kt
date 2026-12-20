package dev.android.dynamicisland.host.hooks.framework
import dev.android.dynamicisland.host.reflection.Refl

import android.os.Build

/**
 * Facts about the System UI build the module is running in. Hooks use these to decide whether they
 * apply, so a hook for one System UI version never runs on another.
 */
data class HookContext(
    val sdkInt: Int,
    val oneUiRaw: String,
    val isSamsung: Boolean,
    val hasBinderStyle: Boolean,
    val classLoader: ClassLoader,
) {
    val oneUiMajor: Int
        get() = oneUiRaw.takeWhile { it.isDigit() }.toIntOrNull()?.div(10000) ?: 0

    companion object {
        fun detect(cl: ClassLoader): HookContext {
            val oneUi = readOneUi()
            val samsung = Refl.hasClass(
                "com.android.systemui.statusbar.phone.ongoingactivity.OngoingActivityController", cl
            )
            val binder = Refl.hasClass(
                "com.android.systemui.statusbar.pipeline.shared.ui.binder.HomeStatusBarViewBinderImpl", cl
            )
            return HookContext(Build.VERSION.SDK_INT, oneUi, samsung, binder, cl)
        }

        private fun readOneUi(): String {
            return try {
                val cls = Class.forName("android.os.SystemProperties")
                val m = cls.getMethod("get", String::class.java, String::class.java)
                m.invoke(null, "ro.build.version.oneui", "") as? String ?: ""
            } catch (t: Throwable) {
                ""
            }
        }
    }
}

fun HookContext.sdkAtLeast(n: Int): Boolean = sdkInt >= n
fun HookContext.sdkEquals(n: Int): Boolean = sdkInt == n
fun HookContext.oneUiAtLeast(major: Int): Boolean = oneUiMajor >= major
fun HookContext.samsung(): Boolean = isSamsung
fun HookContext.aosp(): Boolean = !isSamsung