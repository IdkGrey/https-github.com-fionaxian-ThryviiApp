package com.thryvii.app.ui.screens

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thryvii.app.R
import com.thryvii.app.data.Catalog
import com.thryvii.app.data.GardenCell
import com.thryvii.app.data.GardenGrid
import com.thryvii.app.data.PlantGrowth
import com.thryvii.app.data.PlantStage
import com.thryvii.app.data.model.PlacedItem
import com.thryvii.app.ui.drawableFor
import com.thryvii.app.ui.theme.CardCream
import com.thryvii.app.ui.theme.JuaFontFamily
import com.thryvii.app.ui.theme.TextBlack
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The player's plants and decorations, drawn over the background. Must fill the same box as the
 * background image so the squares line up with the grid in the art.
 *
 * While editing, tapping an item selects it. Otherwise, tapping a growing plant waters it.
 */
@Composable
fun GardenItemsLayer(
    placed: List<PlacedItem>,
    thirsty: Set<Long>,
    isEditing: Boolean,
    selectedId: Long?,
    isMoving: Boolean,
    onSelect: (Long?) -> Unit,
    onMoveTo: (GardenCell) -> Unit,
    onWater: (Long) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Same math as ContentScale.Crop, which the background uses.
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val scale = maxOf(width / GardenGrid.ART_WIDTH, height / GardenGrid.ART_HEIGHT)
        val left = (width - GardenGrid.ART_WIDTH * scale) / 2
        val top = (height - GardenGrid.ART_HEIGHT * scale) / 2
        val density = LocalDensity.current

        fun squareAt(cell: GardenCell): Modifier = with(density) {
            Modifier
                .offset(
                    x = (left + GardenGrid.left(cell) * scale).toDp(),
                    y = (top + GardenGrid.top(cell) * scale).toDp()
                )
                .size((GardenGrid.CELL_SIZE * scale).toDp())
        }

        if (isEditing && selectedId != null) {
            // Tapping empty ground cancels the selection.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(null) }
                    )
            )
        }

        // Lower rows are drawn last so they overlap the ones behind them.
        placed.filter { it.cell != null }.sortedBy { it.row }.forEach { item ->
            val cell = item.cell ?: return@forEach
            val stage = PlantGrowth.stage(item)
            key(item.id) {
                Box(
                    modifier = squareAt(cell)
                        .then(
                            if (isEditing && item.id == selectedId) {
                                Modifier
                                    .background(CardCream.copy(alpha = 0.35f), CellShape)
                                    .border(2.dp, CardCream, CellShape)
                            } else {
                                Modifier
                            }
                        )
                        .then(
                            if (isEditing) {
                                Modifier.clickable {
                                    onSelect(if (item.id == selectedId) null else item.id)
                                }
                            } else if (stage != PlantStage.FULL) {
                                Modifier.clickable { onWater(item.id) }
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val image = itemImage(
                        if (stage == PlantStage.SPROUT) R.drawable.plant_sprout else drawableFor(item.key)
                    )
                    val imageScale = if (stage == PlantStage.SMALL) SMALL_PLANT_SCALE else IMAGE_SCALE
                    if (image != null) {
                        Image(
                            bitmap = image,
                            contentDescription = Catalog.item(item.key)?.label,
                            // The art has empty space around it, so draw it larger than the square.
                            modifier = Modifier.requiredSize(
                                with(density) { (GardenGrid.CELL_SIZE * scale * imageScale).toDp() }
                            )
                        )
                    }
                    if (!isEditing && item.id in thirsty) {
                        Image(
                            painter = painterResource(R.drawable.icon_water_drop),
                            contentDescription = "Needs water",
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(with(density) { (GardenGrid.CELL_SIZE * scale * DROP_SCALE).toDp() })
                        )
                    }
                }
            }
        }

        if (isEditing && isMoving && selectedId != null) {
            GardenGrid.freeCells(placed).forEach { cell ->
                Box(
                    modifier = squareAt(cell)
                        .background(CardCream.copy(alpha = 0.25f), CellShape)
                        .border(1.dp, CardCream, CellShape)
                        .clickable { onMoveTo(cell) }
                )
            }
        }
    }
}

/** Short message shown near the top of the garden. */
@Composable
fun GardenHint(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontFamily = JuaFontFamily,
        fontSize = 15.sp,
        color = TextBlack,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(CardCream)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

private const val IMAGE_SCALE = 1.5f
private const val SMALL_PLANT_SCALE = 0.9f
private const val DROP_SCALE = 0.36f
private val CellShape = RoundedCornerShape(6.dp)

/** Loads item art in the background. Null until it's ready. */
@Composable
private fun itemImage(drawableRes: Int): ImageBitmap? {
    val resources = LocalContext.current.resources
    val image by produceState(ItemImages.cached(drawableRes), drawableRes) {
        value = withContext(Dispatchers.IO) { ItemImages.load(resources, drawableRes) }
    }
    return image
}

/**
 * Item art is 2048 x 2048, about 16 MB each in memory. Loading it at a quarter of that size keeps
 * a full garden to about 1 MB per item.
 */
private object ItemImages {
    private val images = ConcurrentHashMap<Int, ImageBitmap>()

    fun cached(drawableRes: Int): ImageBitmap? = images[drawableRes]

    fun load(resources: Resources, drawableRes: Int): ImageBitmap? {
        images[drawableRes]?.let { return it }
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inSampleSize = 4
        }
        return BitmapFactory.decodeResource(resources, drawableRes, options)
            ?.asImageBitmap()
            ?.also { images[drawableRes] = it }
    }
}
