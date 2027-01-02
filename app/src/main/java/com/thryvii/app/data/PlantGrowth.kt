package com.thryvii.app.data

import com.thryvii.app.data.model.PlacedItem

enum class PlantStage { SPROUT, SMALL, FULL }

/**
 * Plants start as sprouts and grow when watered, at most once a day. Skipping a day only pauses
 * them. Decorations, and plants placed before growing was added, count as full size.
 */
object PlantGrowth {
    const val WATERINGS_TO_GROW = 3
    const val REWARD_COINS = 5

    fun stage(item: PlacedItem): PlantStage {
        val waterings = item.waterings ?: return PlantStage.FULL
        return when {
            waterings <= 0 -> PlantStage.SPROUT
            waterings < WATERINGS_TO_GROW -> PlantStage.SMALL
            else -> PlantStage.FULL
        }
    }

    fun needsWater(item: PlacedItem, day: String): Boolean =
        stage(item) != PlantStage.FULL && item.wateredDay != day

    /** True if putting the item back in the bag would lose some growth. */
    fun hasGrown(item: PlacedItem): Boolean =
        item.key.startsWith("plant_") && stage(item) != PlantStage.SPROUT
}
