package dev.android.dynamicisland.core

/**
 * Declarative spec for a source. The engine uses these flags; a source
 * never edits engine code to change its behaviour.
 */
data class SourceSpec(
    val id: SourceId,
    val enabledBy: Setting<Boolean>? = null,
    val readsForeground: Boolean = false,
    val supersedes: Set<SourceId> = emptySet(),
)