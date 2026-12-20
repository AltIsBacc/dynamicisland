package dev.android.dynamicisland.host

import com.highcapable.yukihookapi.hook.xposed.proxy.IYukiHookXposedInit
import com.highcapable.yukihookapi.annotation.xposed.InjectYukiHookWithXposed

@InjectYukiHookWithXposed
class HookEntry : IYukiHookXposedInit {
    override fun onHook() {
        // Skeleton: real hook groups land in later phases.
        // Keep YukiHook and KavaRef confined to this module.
    }
}