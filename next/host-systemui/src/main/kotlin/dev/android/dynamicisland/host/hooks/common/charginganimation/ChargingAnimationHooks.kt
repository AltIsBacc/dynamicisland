package dev.android.dynamicisland.host.hooks.common.charginganimation
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import dev.android.dynamicisland.host.reflection.Refl

object ChargingAnimationHooks {
    private const val TRANSITION = "com.android.systemui.statusbar.pipeline.shared.domain.interactor.SamsungHomeStatusBarInteractor\$shouldHideStatusBarForChargingVI\$2"
    private const val SCHEDULER = "com.android.systemui.statusbar.events.SystemStatusAnimationSchedulerImpl"
    private const val BATTERY_EVENT = "com.android.systemui.statusbar.events.BatteryEvent"

    fun install(cl: ClassLoader) {
        var compose = 0
        var events = 0
        if (Refl.hasClass(TRANSITION, cl)) {
            val pair = Class.forName("kotlin.Pair", false, cl)
            val idle = pair.getConstructor(Any::class.java, Any::class.java).newInstance(false, false)
            val gate = SafeHook.after("battery charging transition") { p ->
                if (!p.hasThrowable()) {
                    p.result = transitionResult(p.result, idle, IslandBridge.stockChargingAnimation())
                }
            }
            compose = Refl.hookAll(cl, TRANSITION, "invoke", gate) +
                Refl.hookAll(cl, TRANSITION, "invokeSuspend", gate)
        }
        if (Refl.hasClass(SCHEDULER, cl) && Refl.hasClass(BATTERY_EVENT, cl)) {
            val batteryEvent = Refl.findClass(BATTERY_EVENT, cl)!!
            events = Refl.hookAll(cl, SCHEDULER, "onStatusEvent", SafeHook.before("battery charging event") { p ->
                if (p.args.size == 1 && suppressEvent(p.args[0], batteryEvent, IslandBridge.stockChargingAnimation())) {
                    p.result = null
                }
            })
        }
        android.util.Log.i("DynamicIsland", "stock charging animation: status bar: compose=$compose events=$events")
    }

    fun transitionResult(original: Any?, idle: Any?, showStock: Boolean): Any? =
        if (showStock) original else idle

    fun suppressEvent(event: Any?, batteryEvent: Class<*>, showStock: Boolean): Boolean =
        !showStock && batteryEvent.isInstance(event)
}