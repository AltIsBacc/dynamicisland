package dev.android.dynamicisland.host.hooks.framework

import android.util.Log
import dev.android.dynamicisland.host.reflection.Refl
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge
import dev.android.dynamicisland.host.hooks.common.init.InitHooks
import dev.android.dynamicisland.host.hooks.common.statusbarview.StatusBarViewHooks
import dev.android.dynamicisland.host.hooks.common.capsulehiding.CapsuleHidingHooks
import dev.android.dynamicisland.host.hooks.common.datachange.DataChangeHooks
import dev.android.dynamicisland.host.hooks.common.foregroundtask.ForegroundTaskHooks
import dev.android.dynamicisland.host.hooks.common.calls.CallsHooks
import dev.android.dynamicisland.host.hooks.common.cast.CastHooks
import dev.android.dynamicisland.host.hooks.common.flashlight.FlashlightHooks
import dev.android.dynamicisland.host.hooks.common.signals.SignalsHooks
import dev.android.dynamicisland.host.hooks.common.wakefulness.WakefulnessHooks
import dev.android.dynamicisland.host.hooks.common.unlock.UnlockHooks
import dev.android.dynamicisland.host.hooks.common.handleinputlayer.HandleInputLayerHooks
import dev.android.dynamicisland.host.hooks.common.charginganimation.ChargingAnimationHooks
import dev.android.dynamicisland.host.hooks.common.android16chips.Android16ChipsHooks
import dev.android.dynamicisland.host.hooks.common.aospchips.AospChipsHooks
import dev.android.dynamicisland.host.hooks.common.shadeperf.ShadePerfHooks
import dev.android.dynamicisland.host.hooks.common.shadelayoutcallbacks.ShadeLayoutCallbacksHooks
import dev.android.dynamicisland.host.hooks.common.shadelivecards.ShadeLiveCardsHooks
import dev.android.dynamicisland.host.hooks.common.hideduplicated.HideDuplicatedHooks
import dev.android.dynamicisland.host.hooks.common.shadecardtheme.ShadeCardThemeHooks
import dev.android.dynamicisland.host.hooks.common.shademediaplayer.ShadeMediaPlayerHooks
import dev.android.dynamicisland.host.hooks.common.headsup.HeadsUpHooks
import dev.android.dynamicisland.host.hooks.common.stockpopupstyle.StockPopupStyleHooks

object Hooks {
    private const val TAG = "DynamicIsland"
    private const val SUI = "com.android.systemui"
    private const val OA_CONTROLLER = "$SUI.statusbar.phone.ongoingactivity.OngoingActivityController"
    private const val STATUS_BAR_BINDER = "$SUI.statusbar.pipeline.shared.ui.binder.HomeStatusBarViewBinderImpl"

    private val registry: MutableList<Hook> = mutableListOf()

    fun register(hook: Hook) { registry.add(hook) }

    fun installAll(cl: ClassLoader) {
        val ctx = HookContext.detect(cl)
        Log.i(TAG, "installing hooks: sdk=${ctx.sdkInt} oneUi=${ctx.oneUiRaw} samsung=${ctx.isSamsung} binder=${ctx.hasBinderStyle}")

        if (registry.isEmpty()) registerBuiltins(cl)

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

    private fun registerBuiltins(cl: ClassLoader) {
        val binderStyle = Refl.hasClass(STATUS_BAR_BINDER, cl)
        val blurRows = declares(cl, "com.android.systemui.statusbar.notification.row.ActivatableNotificationView", "isBlurBackground")

        register(Hook("init") { ctx -> InitHooks.install(ctx.classLoader) })

        register(Hook("status bar view") { ctx -> StatusBarViewHooks.install(ctx.classLoader) })

        register(Hook("capsule hiding (binder style)", applies = { it.hasBinderStyle }) { ctx ->
            CapsuleHidingHooks.installBinderStyle(ctx.classLoader)
        })

        register(Hook("capsule hiding (fragment style)", applies = { !it.hasBinderStyle }) { ctx ->
            CapsuleHidingHooks.installFragmentStyle(ctx.classLoader)
        })

        register(Hook("data changes", applies = { it.isSamsung }) { ctx ->
            DataChangeHooks.install(ctx.classLoader)
        })

        register(Hook("foreground task changes") { ctx -> ForegroundTaskHooks.install(ctx.classLoader) })

        register(Hook("calls") { ctx -> CallsHooks.install(ctx.classLoader) })

        register(Hook("cast") { ctx -> CastHooks.install(ctx.classLoader) })

        register(Hook("flashlight") { ctx -> FlashlightHooks.install(ctx.classLoader) })

        register(Hook("signals") { ctx -> SignalsHooks.install(ctx.classLoader) })

        register(Hook("wakefulness") { ctx -> WakefulnessHooks.install(ctx.classLoader) })

        register(Hook("unlock notice") { ctx -> UnlockHooks.install(ctx.classLoader) })

        register(Hook("handle input layer") { ctx -> HandleInputLayerHooks.install(ctx.classLoader) })

        register(Hook("charging animation") { ctx ->
            try { ChargingAnimationHooks.install(ctx.classLoader) }
            catch (e: ReflectiveOperationException) { throw IllegalStateException("charging presentation API changed", e) }
        })

        register(Hook("aosp call chips", applies = { ctx -> ctx.sdkInt == 36 || !ctx.hasBinderStyle }) { ctx ->
            Android16ChipsHooks.install(ctx.classLoader)
        })

        register(Hook("aosp stock chips", applies = { ctx -> !Refl.hasClass(OA_CONTROLLER, ctx.classLoader) && AospChipsHooks.present(ctx.classLoader) }) { ctx ->
            // feed captured when controller exists; install now
            AospChipsHooks.install(ctx.classLoader) { IslandBridge.callController != null }
        })

        register(Hook("shade performance") { ctx -> ShadePerfHooks.install(ctx.classLoader) })

        register(Hook("shade layout callbacks") { ctx -> ShadeLayoutCallbacksHooks.install(ctx.classLoader) })

        register(Hook("shade live cards") { ctx -> ShadeLiveCardsHooks.install(ctx.classLoader) })

        register(Hook("duplicate originals") { ctx -> HideDuplicatedHooks.install(ctx.classLoader) })

        register(Hook("shade card theme", applies = { blurRows }) { ctx -> ShadeCardThemeHooks.install(ctx.classLoader) })

        register(Hook("shade media player", applies = { blurRows }) { ctx -> ShadeMediaPlayerHooks.install(ctx.classLoader) })

        register(Hook("heads-up") { ctx -> HeadsUpHooks.install(ctx.classLoader) })

        register(Hook("system popup style") { ctx -> StockPopupStyleHooks.install(ctx.classLoader) })
    }

    private fun declares(cl: ClassLoader, className: String, method: String): Boolean {
        val cls = if (Refl.hasClass(className, cl)) Refl.findClass(className, cl) else null
        if (cls == null) return false
        return cls.declaredMethods.any { it.name == method }
    }
}