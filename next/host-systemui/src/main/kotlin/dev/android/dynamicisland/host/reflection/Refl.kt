package dev.android.dynamicisland.host.reflection

import android.util.Log
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.concurrent.ConcurrentHashMap

/**
 * Reflection and hooking helpers for System UI internals. Every helper tolerates a missing target:
 * the miss is logged once and a neutral value comes back.
 */
object Refl {
    private const val TAG = "DynamicIsland"
    private val ABSENT = Any()
    private val FIELD_CACHE = ConcurrentHashMap<Class<*>, ConcurrentHashMap<String, Any>>()
    private val METHOD_CACHE = ConcurrentHashMap<Class<*>, ConcurrentHashMap<String, Any>>()
    private val LOGGED_MISSES = ConcurrentHashMap.newKeySet<String>()
    private val UNATTACHED = ConcurrentHashMap.newKeySet<String>()

    fun findClass(name: String, cl: ClassLoader): Class<*>? {
        return try {
            Class.forName(name, false, cl)
        } catch (t: Throwable) {
            noteMiss("class:$name", "class not found: $name")
            null
        }
    }

    fun hasClass(name: String, cl: ClassLoader): Boolean = findClass(name, cl) != null

    fun hookFailures(): Set<String> = UNATTACHED.toSortedSet()

    fun hookAll(cls: Class<*>, methodName: String, hook: XC_MethodHook): Int {
        var hooked = 0
        for (m in cls.declaredMethods) {
            if (m.name == methodName && !Modifier.isAbstract(m.modifiers)) {
                try { XposedBridge.hookMethod(m, hook); hooked++ }
                catch (t: Throwable) { Log.e(TAG, "hook failed: ${cls.name}#$methodName", t) }
            }
        }
        if (hooked == 0) UNATTACHED.add("${cls.name}#$methodName")
        return hooked
    }

    private fun noteMiss(key: String, message: String) {
        if (LOGGED_MISSES.add(key)) Log.i(TAG, message)
    }

    fun field(cls: Class<*>, name: String): Field? {
        val byName = FIELD_CACHE.computeIfAbsent(cls) { ConcurrentHashMap() }
        val known = byName[name]
        if (known != null) return if (known === ABSENT) null else known as Field
        var level: Class<*>? = cls
        while (level != null) {
            try {
                val found = level.getDeclaredField(name)
                found.isAccessible = true
                byName[name] = found
                return found
            } catch (e: NoSuchFieldException) {
                level = level.superclass
            }
        }
        byName[name] = ABSENT
        noteMiss("field:${cls.name}#$name", "field not found: ${cls.name}#$name")
        return null
    }

    fun set(obj: Any?, name: String, value: Any?) {
        if (obj == null) return
        try {
            field(obj.javaClass, name)?.set(obj, value)
        } catch (t: Throwable) { }
    }

    fun get(obj: Any?, name: String): Any? {
        if (obj == null) return null
        return try {
            field(obj.javaClass, name)?.get(obj)
        } catch (t: Throwable) {
            null
        }
    }

    fun call(obj: Any?, name: String, vararg args: Any?): Any? {
        if (obj == null) return null
        val m = method(obj.javaClass, name, args.size) ?: return null
        return try {
            m.invoke(obj, *args)
        } catch (t: Throwable) {
            Log.e(TAG, "call failed: $name", t)
            null
        }
    }

    fun method(cls: Class<*>, name: String, paramCount: Int): Method? {
        val byName = METHOD_CACHE.computeIfAbsent(cls) { ConcurrentHashMap() }
        val key = "$name/$paramCount"
        val known = byName[key]
        if (known != null) return if (known === ABSENT) null else known as Method
        var level: Class<*>? = cls
        while (level != null) {
            for (m in level.declaredMethods) {
                if (m.name == name && m.parameterCount == paramCount) {
                    m.isAccessible = true
                    byName[key] = m
                    return m
                }
            }
            level = level.superclass
        }
        byName[key] = ABSENT
        noteMiss("method:${cls.name}#$key", "method not found: ${cls.name}#$key")
        return null
    }

    fun hookAll(cl: ClassLoader, className: String, methodName: String, hook: XC_MethodHook): Int {
        val cls = findClass(className, cl) ?: return 0
        var hooked = 0
        for (m in cls.declaredMethods) {
            if (m.name == methodName && !Modifier.isAbstract(m.modifiers)) {
                try {
                    XposedBridge.hookMethod(m, hook)
                    hooked++
                } catch (t: Throwable) {
                    Log.e(TAG, "hook failed: ${cls.name}#$methodName", t)
                }
            }
        }
        if (hooked == 0) {
            UNATTACHED.add("$className#$methodName")
            Log.i(TAG, "nothing to hook: $className#$methodName")
        }
        return hooked
    }

    fun hookConstructors(cl: ClassLoader, className: String, hook: XC_MethodHook): Int {
        val cls = findClass(className, cl) ?: return 0
        val hooked = XposedBridge.hookAllConstructors(cls, hook)
        val count = hooked?.size ?: 0
        if (count == 0) {
            UNATTACHED.add("$className#<init>")
            Log.i(TAG, "no constructors hooked: $className")
        }
        return count
    }

    fun hookAllHierarchy(cl: ClassLoader, className: String, methodName: String, hook: XC_MethodHook): Int {
        val cls = findClass(className, cl) ?: return 0
        var hooked = 0
        var level: Class<*>? = cls
        while (level != null && level != Object::class.java) {
            for (m in level.declaredMethods) {
                if (m.name == methodName && !Modifier.isAbstract(m.modifiers)) {
                    try {
                        XposedBridge.hookMethod(m, hook)
                        hooked++
                    } catch (t: Throwable) {
                        Log.e(TAG, "hook failed: ${level.name}#$methodName", t)
                    }
                }
            }
            level = level.superclass
        }
        if (hooked == 0) {
            UNATTACHED.add("$className#$methodName")
        }
        return hooked
    }

    fun proxy(iface: Class<*>, handler: (self: Any, method: Method, args: Array<Any?>?) -> Any?): Any {
        return java.lang.reflect.Proxy.newProxyInstance(iface.classLoader, arrayOf(iface)) { _, m, args ->
            handler(Any(), m, args)
        }
    }

    fun getStatic(cls: Class<*>, name: String): Any? {
        return try {
            val f = field(cls, name) ?: return null
            f.get(null)
        } catch (t: Throwable) {
            null
        }
    }

    fun fallbacksUsed(): Set<String> = emptySet()
}