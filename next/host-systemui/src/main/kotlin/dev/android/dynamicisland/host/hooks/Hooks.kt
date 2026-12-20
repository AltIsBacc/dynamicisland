package dev.android.dynamicisland.host.hooks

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

    fun installAll(cl: ClassLoader) {
        val ctx = HookContext.detect(cl)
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
            name = "capsule hiding (binder style)",
            applies = { it.hasBinderStyle },
        ) { ctx ->
            CapsuleHidingHooks.installBinderStyle(ctx.classLoader)
        })

        register(Hook(
            name = "capsule hiding (fragment style)",
            applies = { !it.hasBinderStyle },
        ) { ctx ->
            CapsuleHidingHooks.installFragmentStyle(ctx.classLoader)
        })

        register(Hook(
            name = "data changes",
            applies = { it.isSamsung },
        ) { ctx ->
            DataChangeHooks.install(ctx.classLoader)
        })
    }
}