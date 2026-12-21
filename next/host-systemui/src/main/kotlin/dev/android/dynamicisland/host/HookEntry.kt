package dev.android.dynamicisland.host

import com.highcapable.yukihookapi.annotation.xposed.YukiHookXposed82Entry
import com.highcapable.yukihookapi.hook.xposed.YukiHookXposedModule
import dev.android.dynamicisland.host.hooks.framework.Hooks

@YukiHookXposed82Entry(modulePackageName = "dev.android.dynamicisland.host")
class HookEntry : YukiHookXposedModule {
    override fun onHook() {
        try {
            Hooks.installAll(HookEntry::class.java.classLoader!!)
        } catch (t: Throwable) {
            android.util.Log.e("DynamicIsland", "hook installation failed", t)
        }
    }
}
