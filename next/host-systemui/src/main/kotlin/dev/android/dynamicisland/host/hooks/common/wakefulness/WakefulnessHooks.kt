package dev.android.dynamicisland.host.hooks.common.wakefulness
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import dev.android.dynamicisland.host.reflection.Refl
import java.lang.reflect.Method

object WakefulnessHooks {
    private enum class Event { SLEEP, ASLEEP, WAKE }
    private class Source { @Volatile var enabled = false }
    private var observed = false
    private var sleeping = false
    private var asleep = false

    fun install(cl: ClassLoader) {
        for (name in arrayOf("com.android.systemui.keyguard.WakefulnessLifecycle",
            "com.android.keyguard.KeyguardUpdateMonitor")) {
            if (!Refl.hasClass(name, cl)) continue
            val type = Refl.findClass(name, cl) ?: continue
            val sleep = method(type, "dispatchStartedGoingToSleep", "handleStartedGoingToSleep")
            val wake = method(type, "dispatchStartedWakingUp", "handleStartedWakingUp")
            if (sleep == null || wake == null) continue
            val source = Source()
            var sleepHooks = hook(type, sleep, Event.SLEEP, source)
            var wakeHooks = hook(type, wake, Event.WAKE, source)
            if (sleepHooks == 0 || wakeHooks == 0) continue
            var attached = sleepHooks + wakeHooks
            val finish = method(type, "dispatchFinishedGoingToSleep", "handleFinishedGoingToSleep")
            if (finish != null) attached += hook(type, finish, Event.ASLEEP, source)
            source.enabled = true
            android.util.Log.i("DynamicIsland", "sleep transition: early ${type.simpleName} hooks $attached")
            return
        }
        android.util.Log.i("DynamicIsland", "sleep transition: dozing callback fallback")
    }

    private fun method(type: Class<*>, vararg names: String): String? {
        for (name in names) for (m in type.declaredMethods)
            if (m.name == name) return name
        return null
    }

    private fun hook(type: Class<*>, name: String, event: Event, source: Source): Int {
        for (m in type.declaredMethods) {
            if (m.name == name) {
                return Refl.hookAll(type, name, SafeHook.before("island sleep $name") { p ->
                    if (source.enabled) dispatch(event)
                })
            }
        }
        return 0
    }

    @Synchronized
    private fun dispatch(event: Event) {
        if (event == Event.SLEEP) {
            if (observed && sleeping) return
            observed = true; sleeping = true; asleep = false
            IslandBridge.setSleeping(true)
        } else if (event == Event.ASLEEP) {
            if (!sleeping || asleep) return
            asleep = true
            IslandBridge.finishSleeping()
        } else {
            if (observed && !sleeping) return
            observed = true; sleeping = false; asleep = false
            IslandBridge.setSleeping(false)
        }
    }

    @Synchronized
    fun applyInitialState() {
        if (!observed) return
        IslandBridge.setSleeping(sleeping)
        if (asleep) IslandBridge.finishSleeping()
    }
}