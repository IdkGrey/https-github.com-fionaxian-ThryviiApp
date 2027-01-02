package com.thryvii.app.data.model

import com.thryvii.app.data.GardenCell
import kotlinx.serialization.Serializable

// Plain, serializable domain models. They hold only strings, numbers and lists (no Compose
// types and no R.drawable ids), so the exact same objects can live in memory or be written to
// disk. Artwork is referenced by a stable string key (e.g. "plant_rose"); the UI turns keys
// back into drawables via ui/ResourceKeys.kt.

@Serializable
data class Profile(
    val email: String = "",
    val username: String = "",
    val gardenName: String = "",
    val trackLocation: Boolean = false,
    val starterSeed: String = "",
    val hairstyleIndex: Int = 2,
    val colorIndex: Int = 1,
    val onboardingComplete: Boolean = false
)

enum class ItemKind { PLANT, DECORATION }

/** One purchasable thing. [key] doubles as the drawable name, e.g. "plant_rose". */
data class CatalogItem(
    val key: String,
    val label: String,
    val kind: ItemKind,
    val price: Int = 10
)

/** A mystery bag: buying it gives one random item whose key is in [pool]. */
data class MysteryBag(
    val key: String,
    val label: String,
    val pool: List<String>,
    val price: Int = 10
)

/** An item the player has put into the garden, and the square it stands on. */
@Serializable
data class PlacedItem(
    val id: Long,
    val key: String,
    val col: Int? = null,
    val row: Int? = null,
    /** How many days it has been watered. Null for decorations and plants that don't need to grow. */
    val waterings: Int? = null,
    /** The last day it was watered, like "2027-01-31". */
    val wateredDay: String? = null
) {
    /** Null for items that don't have a square yet. */
    val cell: GardenCell?
        get() = if (col != null && row != null) GardenCell(col, row) else null
}

sealed interface PurchaseResult {
    data class Success(val received: CatalogItem, val price: Int) : PurchaseResult
    object NotEnoughCoins : PurchaseResult
    object UnknownItem : PurchaseResult
}

sealed interface WaterResult {
    data class Watered(val daysLeft: Int) : WaterResult
    data class FullyGrown(val rewardCoins: Int) : WaterResult
    object AlreadyWatered : WaterResult
    /** Already full size, a decoration, or no longer in the garden. */
    object NotGrowing : WaterResult
}

enum class EntryType { DRAWING, WRITING }

@Serializable
data class StrokePoint(val x: Float, val y: Float)

/** A freehand stroke with Compose types flattened to plain numbers (ARGB int, width in dp). */
@Serializable
data class StrokeData(
    val points: List<StrokePoint>,
    val colorArgb: Int,
    val widthDp: Float
)

@Serializable
data class JournalEntry(
    val title: String,
    val caption: String,
    val pageNumber: Int,
    val preview: String?,
    val type: EntryType,
    val date: String,
    val prompt: String,
    val fullBody: String,
    val photoKey: String? = null,
    val artKey: String? = null,
    val viewerReady: Boolean = true,
    val strokes: List<StrokeData>? = null,
    /** Unique across devices. Empty only for entries saved before the journal had ids. */
    val id: String = "",
    /** When it was saved, in milliseconds. Entries are sorted and numbered by this. */
    val createdAt: Long = 0L,
    /** When it was last saved or edited. Different for every version of the entry. */
    val updatedAt: Long = 0L,
    /** Width in pixels of the canvas the strokes were drawn on, to fit them to other screens. */
    val canvasWidth: Float? = null
)

enum class QuestStatus { NOT_STARTED, IN_PROGRESS, COMPLETED }

enum class QuestGroup { WEATHER, DAILY }

@Serializable
data class Quest(
    val id: String,
    val iconKey: String,
    val text: String,
    val group: QuestGroup,
    val status: QuestStatus,
    val progressText: String? = null,
    val rewardCoins: Int = 5
)
