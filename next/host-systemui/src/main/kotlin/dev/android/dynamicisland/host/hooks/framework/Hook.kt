package dev.android.dynamicisland.host.hooks.framework

/**
 * A single hook. [applies] decides whether it runs for the current System UI build; [install] does
 * the work. A failing hook is caught by the installer and never stops the others.
 */
data class Hook(
    val name: String,
    val applies: (HookContext) -> Boolean = { true },
    val install: (HookContext) -> Unit,
)