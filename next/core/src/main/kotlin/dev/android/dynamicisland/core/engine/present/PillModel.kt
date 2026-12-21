package dev.android.dynamicisland.core.engine.present

import dev.android.dynamicisland.core.event.IslandEvent

/** Value model for the pill at the top of the screen. */
data class PillModel(val primary: IslandEvent? = null, val count: Int = 0)
