package dev.android.dynamicisland.host.hooks.common.shadelayoutcallbacks

import android.view.ViewTreeObserver
import de.robv.android.xposed.XC_MethodHook
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.reflection.Refl
import java.lang.reflect.Field
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

object ShadeLayoutCallbacksHooks {
    private const val TAG = "DynamicIsland"
    private const val OWNER_SUFFIX = "FaceWidgetNotificationController"
    private const val MAX_SEEN = 6

    private val DISPATCH: ThreadLocal<ArrayDeque<ViewTreeObserver>> =
        ThreadLocal.withInitial { ArrayDeque() }
    private val DECORATORS = ConcurrentHashMap<Class<*>, Boolean>()
    private val OTHERS = ConcurrentHashMap.newKeySet<String>()
    private val REPAIRED = AtomicInteger()

    fun install(cl: ClassLoader) {
        Refl.hookAll(ViewTreeObserver::class.java, "dispatchOnGlobalLayout", object : SafeHook("layout dispatch") {
            override fun before(param: XC_MethodHook.MethodHookParam) {
                enter(param.thisObject as ViewTreeObserver)
            }
            override fun after(param: XC_MethodHook.MethodHookParam) {
                leave()
            }
        })
        Refl.hookAll(ViewTreeObserver::class.java, "removeOnGlobalLayoutListener",
            SafeHook.before("layout listener removal") { p ->
                if (p.args.size != 1 || p.args[0] !is ViewTreeObserver.OnGlobalLayoutListener) return@before
                val listener = p.args[0] as ViewTreeObserver.OnGlobalLayoutListener
                val requested = p.thisObject as ViewTreeObserver
                if (!isDispatchedElsewhere(requested)) return@before
                if (!isDecorator(listener.javaClass)) {
                    noteOther(listener.javaClass)
                    return@before
                }
                if (removeFromDispatch(requested, listener)) {
                    p.result = null
                    val count = REPAIRED.incrementAndGet()
                    if (count == 1 || count % 32 == 0) {
                        android.util.Log.i(TAG, "shade decorator callbacks repaired=$count")
                    }
                }
            })
        // diagnostics live hook omitted (no Diagnostics in host); keep a log line
        android.util.Log.i(TAG, "shade layout callbacks installed")
    }

    fun isDecorator(type: Class<*>): Boolean {
        return DECORATORS.computeIfAbsent(type) { cls ->
            try {
                for (f in cls.declaredFields) {
                    if (f.type.name.endsWith(OWNER_SUFFIX)) return@computeIfAbsent true
                }
            } catch (unresolved: Throwable) {
                // plugin class not loaded: not a decorator we know
            }
            false
        }
    }

    fun enter(dispatching: ViewTreeObserver) {
        DISPATCH.get()!!.push(dispatching)
    }

    fun leave() {
        val stack = DISPATCH.get()!!
        if (stack.isNotEmpty()) stack.pop()
    }

    private fun isDispatchedElsewhere(requested: ViewTreeObserver): Boolean {
        val active = DISPATCH.get()!!.peek()
        return active != null && active !== requested && active.isAlive
    }

    fun removeFromDispatch(requested: ViewTreeObserver, listener: ViewTreeObserver.OnGlobalLayoutListener): Boolean {
        val active = DISPATCH.get()!!.peek()
        if (active == null || active === requested || !active.isAlive) return false
        active.removeOnGlobalLayoutListener(listener)
        return true
    }

    private fun noteOther(type: Class<*>) {
        if (OTHERS.size < MAX_SEEN) OTHERS.add(type.name)
    }

    fun summary(): String {
        return "repaired " + REPAIRED.get() + (if (OTHERS.isEmpty()) "" else "; other listeners removed on another observer: " + OTHERS)
    }
}
