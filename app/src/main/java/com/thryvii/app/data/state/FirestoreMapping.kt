package com.thryvii.app.data.state

import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.thryvii.app.data.model.EntryType
import com.thryvii.app.data.model.JournalEntry
import com.thryvii.app.data.model.PlacedItem
import com.thryvii.app.data.model.QuestStatus
import com.thryvii.app.data.model.StrokeData
import com.thryvii.app.data.model.StrokePoint
import java.nio.ByteBuffer
import kotlin.math.roundToInt
import kotlin.random.Random

// Converts between AppState and what is stored in Firestore:
//
//   users/{uid}               field "game": coins, inventory, placed, questDay, questsDone
//   users/{uid}/journal/{id}  one document per entry

/** Firestore allows 1 MiB per document. This leaves room for field names and small fields. */
private const val MAX_ENTRY_BYTES = 900_000

/** True if the entry is too big to be saved in the cloud, e.g. an extremely detailed drawing. */
fun JournalEntry.isTooLarge(): Boolean {
    val strokeBytes = strokes.orEmpty().sumOf { it.points.size * BYTES_PER_POINT + 100 }
    return strokeBytes + (title + fullBody).encodeToByteArray().size > MAX_ENTRY_BYTES
}

/** Everything in "game", for an account that has nothing saved yet. */
internal fun AppState.toGameFields(): Map<String, Any> = mapOf(
    "coins" to coins,
    "inventory" to inventory,
    "placed" to placed.associate { it.id.toString() to it.toFields() },
    "questDay" to questDay.orEmpty(),
    "questsDone" to questsDone()
)

/**
 * Only what changed between two states. Coins and item counts are sent as "add 5" or "subtract
 * 10" instead of a new total, so changes made on two devices add up and neither one is lost.
 */
internal fun gameChanges(old: AppState, new: AppState): Map<String, Any> = buildMap {
    if (new.coins != old.coins) put("coins", FieldValue.increment((new.coins - old.coins).toLong()))

    val items = (old.inventory.keys + new.inventory.keys).mapNotNull { key ->
        val change = (new.inventory[key] ?: 0) - (old.inventory[key] ?: 0)
        if (change == 0) null else key to FieldValue.increment(change.toLong())
    }
    if (items.isNotEmpty()) put("inventory", items.toMap())

    val oldPlaced = old.placed.associateBy { it.id }
    val newPlaced = new.placed.associateBy { it.id }
    val placed: Map<String, Any> =
        newPlaced.filter { (id, item) -> oldPlaced[id] != item }
            .map { (id, item) -> id.toString() to item.toFields() }.toMap() +
            (oldPlaced.keys - newPlaced.keys).associate { it.toString() to FieldValue.delete() }
    if (placed.isNotEmpty()) put("placed", placed)

    if (new.questDay != old.questDay) {
        put("questDay", new.questDay.orEmpty())
        put("questsDone", new.questsDone())
    } else {
        val done = new.questsDone() - old.questsDone().toSet()
        if (done.isNotEmpty()) put("questsDone", FieldValue.arrayUnion(*done.toTypedArray()))
    }
}

/** Replaces the coins, garden and quests in this state with the saved ones. */
internal fun AppState.withGame(game: Map<*, *>): AppState {
    val done = (game["questsDone"] as? List<*>).orEmpty().toSet()
    return copy(
        coins = game["coins"].toInt().coerceAtLeast(0),
        inventory = (game["inventory"] as? Map<*, *>).orEmpty().entries
            .associate { (key, count) -> key.toString() to count.toInt().coerceAtLeast(0) },
        placed = (game["placed"] as? Map<*, *>).orEmpty().entries
            .mapNotNull { (id, item) -> placedItem(id, item) }
            .sortedBy { it.id },
        // A random start, so two devices that place items while offline don't pick the same id.
        nextPlacedId = Random.nextLong(1L, Long.MAX_VALUE / 2),
        quests = SeedData.quests.map {
            if (it.id in done) it.copy(status = QuestStatus.COMPLETED, progressText = "100%") else it
        },
        questDay = (game["questDay"] as? String)?.ifEmpty { null }
    )
}

private fun AppState.questsDone(): List<String> =
    quests.filter { it.status == QuestStatus.COMPLETED }.map { it.id }

private fun PlacedItem.toFields(): Map<String, Any> = buildMap {
    put("key", key)
    col?.let { put("col", it) }
    row?.let { put("row", it) }
    waterings?.let { put("waterings", it) }
    wateredDay?.let { put("wateredDay", it) }
}

private fun placedItem(id: Any?, fields: Any?): PlacedItem? {
    val item = fields as? Map<*, *> ?: return null
    return PlacedItem(
        id = id.toString().toLongOrNull() ?: return null,
        key = item["key"] as? String ?: return null,
        col = (item["col"] as? Number)?.toInt(),
        row = (item["row"] as? Number)?.toInt(),
        waterings = (item["waterings"] as? Number)?.toInt(),
        wateredDay = item["wateredDay"] as? String
    )
}

internal fun JournalEntry.toFields(): Map<String, Any?> = mapOf(
    "title" to title,
    "caption" to caption,
    "preview" to preview,
    "type" to type.name,
    "date" to date,
    "prompt" to prompt,
    "fullBody" to fullBody,
    "photoKey" to photoKey,
    "artKey" to artKey,
    "viewerReady" to viewerReady,
    "createdAt" to createdAt,
    "updatedAt" to updatedAt,
    "canvasWidth" to canvasWidth?.toDouble(),
    "strokes" to strokes?.map {
        mapOf(
            "points" to Blob.fromBytes(packPoints(it.points)),
            "color" to it.colorArgb,
            "width" to it.widthDp.toDouble()
        )
    }
)

/** The page number is left at 0 here, because it depends on the other entries. */
internal fun journalEntry(id: String, fields: Map<String, Any?>): JournalEntry = JournalEntry(
    id = id,
    title = fields["title"] as? String ?: "",
    caption = fields["caption"] as? String ?: "",
    pageNumber = 0,
    preview = fields["preview"] as? String,
    type = if (fields["type"] == EntryType.DRAWING.name) EntryType.DRAWING else EntryType.WRITING,
    date = fields["date"] as? String ?: "",
    prompt = fields["prompt"] as? String ?: "",
    fullBody = fields["fullBody"] as? String ?: "",
    photoKey = fields["photoKey"] as? String,
    artKey = fields["artKey"] as? String,
    viewerReady = fields["viewerReady"] as? Boolean ?: true,
    createdAt = (fields["createdAt"] as? Number)?.toLong() ?: 0L,
    updatedAt = (fields["updatedAt"] as? Number)?.toLong() ?: 0L,
    canvasWidth = (fields["canvasWidth"] as? Number)?.toFloat(),
    strokes = (fields["strokes"] as? List<*>)?.mapNotNull { stroke ->
        val parts = stroke as? Map<*, *> ?: return@mapNotNull null
        val points = parts["points"] as? Blob ?: return@mapNotNull null
        StrokeData(
            points = unpackPoints(points.toBytes()),
            colorArgb = parts["color"].toInt(),
            widthDp = (parts["width"] as? Number)?.toFloat() ?: 4f
        )
    }
)

private const val BYTES_PER_POINT = 4

/** Points are stored in eighths of a pixel, two bytes for x and two for y. */
private const val POINT_SCALE = 8f

internal fun packPoints(points: List<StrokePoint>): ByteArray {
    fun pack(value: Float): Short = (value * POINT_SCALE).roundToInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()

    val buffer = ByteBuffer.allocate(points.size * BYTES_PER_POINT)
    points.forEach { buffer.putShort(pack(it.x)).putShort(pack(it.y)) }
    return buffer.array()
}

internal fun unpackPoints(bytes: ByteArray): List<StrokePoint> {
    val buffer = ByteBuffer.wrap(bytes)
    return List(bytes.size / BYTES_PER_POINT) {
        StrokePoint(buffer.short / POINT_SCALE, buffer.short / POINT_SCALE)
    }
}

private fun Any?.toInt(): Int = (this as? Number)?.toInt() ?: 0
