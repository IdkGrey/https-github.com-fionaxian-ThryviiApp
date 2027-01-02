package com.thryvii.app.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.thryvii.app.data.model.EntryType
import com.thryvii.app.data.model.StrokeData
import com.thryvii.app.data.model.StrokePoint
import com.thryvii.app.ui.drawableFor
import com.thryvii.app.ui.keyFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.thryvii.app.data.model.JournalEntry as JournalEntryData

// Convert journal entries between the types the UI draws with and the plain ones that are saved.

internal fun JournalEntryData.toUi(): JournalEntry = JournalEntry(
    title = title,
    caption = cardCaption(),
    pageNumber = pageNumber,
    preview = preview,
    type = if (type == EntryType.DRAWING) EntryEditorMode.DRAWING else EntryEditorMode.WRITING,
    date = date,
    prompt = prompt,
    fullBody = fullBody,
    photoRes = photoKey?.let { drawableFor(it) },
    artRes = artKey?.let { drawableFor(it) },
    viewerReady = viewerReady,
    strokes = strokes?.map { stroke ->
        DrawnStroke(
            points = stroke.points.map { Offset(it.x, it.y) },
            color = Color(stroke.colorArgb),
            strokeWidthDp = stroke.widthDp.dp
        )
    },
    canvasWidth = canvasWidth,
    id = id,
    createdAt = createdAt
)

/** The date format used on journal pages. */
internal fun journalDate(date: Date = Date()): String =
    SimpleDateFormat("M/d/yy", Locale.getDefault()).format(date)

/** "Today, art" on the day it was made and "12/31/26, art" after that. */
private fun JournalEntryData.cardCaption(): String {
    if (createdAt == 0L) return caption // the sample entries
    val day = if (date == journalDate()) "Today" else date
    return "$day, ${if (type == EntryType.DRAWING) "art" else "writing"}"
}

internal fun JournalEntry.toData(): JournalEntryData = JournalEntryData(
    title = title,
    caption = caption,
    pageNumber = pageNumber,
    preview = preview,
    type = if (type == EntryEditorMode.DRAWING) EntryType.DRAWING else EntryType.WRITING,
    date = date,
    prompt = prompt,
    fullBody = fullBody,
    photoKey = keyFor(photoRes),
    artKey = keyFor(artRes),
    viewerReady = viewerReady,
    strokes = strokes?.map { stroke ->
        StrokeData(
            points = stroke.points.map { StrokePoint(it.x, it.y) },
            colorArgb = stroke.color.toArgb(),
            widthDp = stroke.strokeWidthDp.value
        )
    },
    canvasWidth = canvasWidth,
    id = id,
    createdAt = createdAt
)
