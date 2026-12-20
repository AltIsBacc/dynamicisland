package dev.android.dynamicisland.host

import android.util.Log

/**
 * Registry and runner for all hooks. Each hook is tried on its own: an exception in one hook is
 * logged and does not stop the rest, and never reaches System UI.
 */
object Hooks {
    private const val TAG = "DynamicIsland"

    private val registry: MutableList<Hook> = mutableListOf()

    fun register(hook: Hook) {
        registry.add(hook)
    }

    fun installAll() {
        val ctx = HookContext.detect()
        Log.i(TAG, "installing hooks: sdk=${ctx.sdkInt} oneUi=${ctx.oneUiRaw} samsung=${ctx.isSamsung} binder=${ctx.hasBinderStyle}")

        if (registry.isEmpty()) {
            registerBuiltins()
        }

        for (hook in registry.toList()) {
            if (!hook.applies(ctx)) {
                Log.d(TAG, "skip hook '${hook.name}': not applicable")
                continue
            }
            try {
                hook.install(ctx)
                Log.i(TAG, "hook '${hook.name}' ok")
            } catch (t: Throwable) {
                Log.e(TAG, "hook '${hook.name}' failed", t)
            }
        }
    }

    private fun registerBuiltins() {
        register(Hook("log build") { ctx ->
            Log.i(TAG, "SystemUI build: sdk=${ctx.sdkInt} oneUi=${ctx.oneUiRaw} samsung=${ctx.isSamsung}")
        })
        register(Hook(
            name = "binder capsule hiding",
            applies = { it.hasBinderStyle },
        ) { _ ->
            val cls = SystemUiAccess.findClass(
                "com.android.systemui.statusbar.pipeline.shared.ui.binder.HomeStatusBarViewBinderImpl"
            )
            Log.i(TAG, "binder style present (class=${cls != null}); capsule hiding hook point ready")
        })
        register(Hook(
            name = "aosp stock chips",
            applies = { !it.isSamsung },
        ) { _ ->
            Log.i(TAG, "AOSP SystemUI detected; stock chip hook point ready")
        })
        register(Hook(
            name = "android 16 chips",
            applies = { it.sdkInt == 36 || !it.hasBinderStyle },
        ) { _ ->
            Log.i(TAG, "android 16 chip hook point ready")
        })
    }
}