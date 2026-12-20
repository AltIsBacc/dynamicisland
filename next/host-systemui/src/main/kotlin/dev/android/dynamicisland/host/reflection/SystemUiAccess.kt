package dev.android.dynamicisland.host.reflection

import com.highcapable.kavaref.extension.toClassOrNull

/**
 * Thin reflection helpers over KavaRef. All raw reflection stays here.
 */
object SystemUiAccess {
    fun findClass(name: String): Class<*>? = name.toClassOrNull()
}