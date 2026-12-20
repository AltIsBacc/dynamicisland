package dev.android.dynamicisland.host.hooks.common.unlock
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import dev.android.dynamicisland.host.reflection.Refl

object UnlockHooks {
    private const val MONITOR = "com.android.keyguard.KeyguardUpdateMonitor"
    private const val UNLOCK_CONTROLLER = "com.android.systemui.statusbar.phone.BiometricUnlockController"

    fun install(cl: ClassLoader) {
        val hooked = Refl.hookAll(cl, MONITOR, "dispatchStartedWakingUp",
            SafeHook.after("unlock notice monitor") { p -> IslandBridge.unlockRememberMonitor(p.thisObject) })
        val face = Refl.hookAll(cl, MONITOR, "onFaceAuthenticated",
            SafeHook.before("unlock notice face") { IslandBridge.unlockBiometricAuthenticated(true) })
        val finger = Refl.hookAll(cl, MONITOR, "onFingerprintAuthenticated",
            SafeHook.before("unlock notice fingerprint") { IslandBridge.unlockBiometricAuthenticated(false) })
        val controller = Refl.hookAll(cl, UNLOCK_CONTROLLER, "onBiometricAuthenticated",
            SafeHook.before("unlock notice biometric") { p -> biometricAccepted(p.args) })
        android.util.Log.i("DynamicIsland", "unlock notice: ${if (hooked > 0) "keyguard monitor hooked (face $face, fingerprint $finger)" else "keyguard monitor not found"}; unlock controller $controller")
    }

    fun faceOrFingerprint(args: Array<Any?>?): Boolean? {
        if (args == null) return null
        for (arg in args) {
            val name = if (arg == null || arg is Number || arg is Boolean) null else arg.toString()
            if (name == "FACE") return true
            if (name == "FINGERPRINT" || name == "IRIS") return false
        }
        return null
    }

    private fun biometricAccepted(args: Array<Any?>?) {
        val face = faceOrFingerprint(args)
        if (face != null) IslandBridge.unlockBiometricAuthenticated(face)
    }
}