package com.thryvii.app.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Help
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.TextStyle
import java.util.Date
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.thryvii.app.R
import com.thryvii.app.ui.components.SquareIconCard
import com.thryvii.app.ui.theme.BackgroundGreen
import com.thryvii.app.ui.theme.ButtonRed
import com.thryvii.app.ui.theme.ButtonTextCream
import com.thryvii.app.ui.theme.CardCream
import com.thryvii.app.ui.theme.FieldBorderBlack
import com.thryvii.app.ui.theme.JuaFontFamily
import com.thryvii.app.ui.theme.NoteBrown
import com.thryvii.app.ui.theme.PriceBorderGray
import com.thryvii.app.ui.theme.SelectedPeach
import com.thryvii.app.ui.theme.TextBlack
import com.thryvii.app.ui.theme.ScrimBlack
import com.thryvii.app.ui.theme.LogoGreen
import com.thryvii.app.ui.theme.DirtBrown
import com.thryvii.app.ui.components.PrimaryActionButton
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyColumnItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import kotlinx.coroutines.delay
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExitToApp
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.thryvii.app.data.Catalog
import com.thryvii.app.data.model.CatalogItem
import com.thryvii.app.data.model.Profile
import com.thryvii.app.data.model.Quest
import com.thryvii.app.data.model.QuestGroup
import com.thryvii.app.data.model.QuestStatus
import com.thryvii.app.data.DailyContent
import com.thryvii.app.data.PlantGrowth
import com.thryvii.app.data.state.SeedData
import com.thryvii.app.data.state.isTooLarge
import com.thryvii.app.ui.components.FormError
import com.thryvii.app.ui.components.LabeledField
import com.thryvii.app.ui.drawableFor
import com.thryvii.app.ui.viewmodel.GardenViewModel
import com.thryvii.app.ui.viewmodel.JournalViewModel
import com.thryvii.app.ui.viewmodel.QuestsViewModel
import com.thryvii.app.ui.viewmodel.ShopViewModel
import com.thryvii.app.ui.viewmodel.rememberViewModelFactory

/**
 * Main garden screen (Figma nodes 1:1082 "Main" and 1:1260 "Edit"). Both frames share a background
 * and top bar, so Edit is a mode on this screen, not its own route. Selecting an item in edit mode
 * shows Move/Delete.
 */
@Composable
fun MainScreen(
    profile: Profile? = null,
    onAvatarClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    isDeletingAccount: Boolean = false,
    deleteAccountError: String? = null,
    onDeleteAccountOpen: () -> Unit = {},
    onDeleteAccount: (password: String) -> Unit = {}
) {
    val density = LocalDensity.current

    val viewModelFactory = rememberViewModelFactory()
    val shopViewModel: ShopViewModel = viewModel(factory = viewModelFactory)
    val gardenViewModel: GardenViewModel = viewModel(factory = viewModelFactory)
    val journalViewModel: JournalViewModel = viewModel(factory = viewModelFactory)
    val questsViewModel: QuestsViewModel = viewModel(factory = viewModelFactory)
    val coins by shopViewModel.coins.collectAsState()
    val shopMessage by shopViewModel.message.collectAsState()
    val ownedPlants by gardenViewModel.ownedPlants.collectAsState()
    val ownedDecorations by gardenViewModel.ownedDecorations.collectAsState()
    val placedItems by gardenViewModel.placed.collectAsState()
    val thirstyPlants by gardenViewModel.thirsty.collectAsState()
    val journalData by journalViewModel.entries.collectAsState()
    val journalEntries = remember(journalData) { journalData.map { it.toUi() } }
    val quests by questsViewModel.quests.collectAsState()
    val username = profile?.username?.takeIf { it.isNotBlank() } ?: "Sunny_Sprout"
    var isEditMode by remember { mutableStateOf(false) }
    var selectedItemId by remember { mutableStateOf<Long?>(null) }
    var isMovingItem by remember { mutableStateOf(false) }
    var gardenMessage by remember { mutableStateOf<String?>(null) }
    var showRemovePlantDialog by remember { mutableStateOf(false) }
    var showQuoteDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSaveQuoteDialog by remember { mutableStateOf(false) }
    var showWeatherDialog by remember { mutableStateOf(false) }
    var showShopScreen by remember { mutableStateOf(false) }
    var showNotificationsScreen by remember { mutableStateOf(false) }
    var showVisitGardensScreen by remember { mutableStateOf(false) }
    var showQuestsScreen by remember { mutableStateOf(false) }
    var showJournalScreen by remember { mutableStateOf(false) }
    var journalStart by remember { mutableStateOf(JournalStart.LIST) }
    var showAddDecorationScreen by remember { mutableStateOf(false) }
    var showAddPlantScreen by remember { mutableStateOf(false) }
    var showSettingsPanel by remember { mutableStateOf(false) }
    var visitTarget by remember { mutableStateOf<VisitTarget?>(null) }

    // Travel overlay shown while a visit starts or ends. visitTarget changes only after the
    // animation, then the overlay fades out over the new screen.
    var isTraveling by remember { mutableStateOf(false) }
    var showTravelOverlay by remember { mutableStateOf(false) }
    var pendingTravelAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var travelDotCount by remember { mutableStateOf(1) }
    var travelLabel by remember { mutableStateOf("Traveling to garden") }

    LaunchedEffect(isTraveling) {
        if (isTraveling) {
            travelDotCount = 1
            // About 2 seconds of animated dots before the screens swap.
            val stepMs = 330L
            val steps = 6
            repeat(steps) {
                delay(stepMs)
                travelDotCount = (travelDotCount % 3) + 1
            }
            pendingTravelAction?.invoke()
            pendingTravelAction = null
            isTraveling = false
            showTravelOverlay = false
        }
    }

    LaunchedEffect(gardenMessage) {
        if (gardenMessage != null) {
            delay(3000)
            gardenMessage = null
        }
    }

    fun selectItem(id: Long?) {
        selectedItemId = id
        isMovingItem = false
    }

    // A new item starts out selected and ready to move, so the player can choose its spot.
    fun placeItem(itemKey: String) {
        gardenViewModel.place(itemKey) { id ->
            selectedItemId = id
            isMovingItem = id != null
            gardenMessage = if (id == null) "Garden full. Delete an item first." else null
        }
    }

    fun removeSelectedItem() {
        selectedItemId?.let { gardenViewModel.remove(it) }
        selectItem(null)
    }

    fun openQuote() {
        showQuoteDialog = true
        questsViewModel.complete(SeedData.QUEST_DAILY_QUOTE)
    }

    fun openJournal(start: JournalStart) {
        journalStart = start
        showJournalScreen = true
    }

    // showQuestsScreen stays true, so the player returns to Quests and sees it completed.
    fun startQuest(quest: Quest) {
        when (quest.id) {
            SeedData.QUEST_DAILY_QUOTE -> openQuote()
            SeedData.QUEST_DAILY_JOURNAL -> openJournal(JournalStart.NEW_ENTRY)
            SeedData.QUEST_WEATHER_DRAW -> openJournal(JournalStart.DRAWING)
            SeedData.QUEST_WEATHER_MEMORY -> openJournal(JournalStart.WRITING)
        }
    }

    fun startTravelTransition(label: String, action: () -> Unit) {
        travelLabel = label
        pendingTravelAction = action
        showTravelOverlay = true
        isTraveling = true
    }

    val editGardenColor by animateColorAsState(
        targetValue = if (isEditMode) SelectedPeach else CardCream,
        label = "edit-garden-highlight"
    )

    val backgroundRes =
        if (isEditMode) R.drawable.main_background_edit else R.drawable.main_background

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // Scaled up and shifted so the sprout plot is the focal point. The scale must be large
        // enough to cover the shift, or the green window background shows along the bottom edge.
        // Placed items are inside this layer so they stay aligned with the art.
        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.4f
                        scaleY = 1.4f
                        translationY = with(density) { (-55).dp.toPx() }
                    }
            ) {
                Crossfade(targetState = backgroundRes, label = "background-crossfade") { res ->
                    Image(
                        painter = painterResource(res),
                        contentDescription = "Garden background",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                GardenItemsLayer(
                    placed = placedItems,
                    thirsty = thirstyPlants,
                    isEditing = isEditMode,
                    selectedId = selectedItemId,
                    isMoving = isMovingItem,
                    onSelect = { selectItem(it) },
                    onMoveTo = { cell ->
                        selectedItemId?.let { gardenViewModel.move(it, cell) }
                        isMovingItem = false
                    },
                    onWater = { id -> gardenViewModel.water(id) { gardenMessage = it } }
                )
            }
        }

        // Foreground UI is inset from the cutout and status bar. The background stays edge to edge.
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {

        // Top left: garden name and notification bell
        Row(
            modifier = Modifier.align(Alignment.TopStart).padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(CardCream)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.icon_menu),
                    contentDescription = "Menu",
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { showSettingsPanel = true }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = profile?.gardenName?.takeIf { it.isNotBlank() } ?: "My Sprout Land",
                    fontFamily = JuaFontFamily,
                    fontSize = 16.sp,
                    color = TextBlack
                )
            }

            Box {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(CardCream)
                        .clickable { showNotificationsScreen = true },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.icon_bell),
                        contentDescription = "Notifications",
                        modifier = Modifier.size(28.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(ButtonRed),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "2", fontFamily = JuaFontFamily, fontSize = 15.sp, color = Color.White)
                }
            }
        }

        // Top right: coins
        PriceTag(
            price = coins,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(20.dp),
            coinSize = 30.dp,
            fontSize = 22.sp,
            horizontalPadding = 14.dp,
            verticalPadding = 8.dp
        )

        val gardenHint = when {
            gardenMessage != null -> gardenMessage
            isMovingItem -> "Tap a square to move it there"
            isEditMode && selectedItemId == null && placedItems.isNotEmpty() ->
                "Tap an item to move or delete it"
            !isEditMode && placedItems.any { it.waterings == 0 } ->
                "Tap a sprout to water it"
            else -> null
        }
        if (gardenHint != null) {
            GardenHint(
                text = gardenHint,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 28.dp)
            )
        }

        // Right rail: depends on normal or edit mode, and whether an item is selected
        Box(modifier = Modifier.align(Alignment.CenterEnd).padding(end = 40.dp)) {
            Crossfade(
                targetState = Pair(isEditMode, selectedItemId != null),
                label = "side-rail-crossfade"
            ) { (editing, itemSelected) ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when {
                        itemSelected -> {
                            SquareIconCard(
                                iconRes = R.drawable.icon_move,
                                label = "Move",
                                containerColor = if (isMovingItem) SelectedPeach else CardCream,
                                onClick = { isMovingItem = !isMovingItem }
                            )
                            SquareIconCard(
                                iconRes = R.drawable.icon_delete,
                                label = "Delete",
                                onClick = {
                                    val item = placedItems.firstOrNull { it.id == selectedItemId }
                                    if (item != null && PlantGrowth.hasGrown(item)) {
                                        showRemovePlantDialog = true
                                    } else {
                                        removeSelectedItem()
                                    }
                                }
                            )
                        }
                        editing -> {
                            SquareIconCard(
                                iconRes = R.drawable.icon_decorate,
                                label = "Decorate",
                                onClick = { showAddDecorationScreen = true }
                            )
                            SquareIconCard(
                                iconRes = R.drawable.icon_plant,
                                label = "Plant",
                                onClick = { showAddPlantScreen = true }
                            )
                        }
                        else -> {
                            SquareIconCard(
                                iconRes = R.drawable.icon_weather,
                                label = "Weather",
                                onClick = { showWeatherDialog = true }
                            )
                            SquareIconCard(
                                iconRes = R.drawable.icon_journal,
                                label = "Journal",
                                onClick = { openJournal(JournalStart.LIST) }
                            )
                            SquareIconCard(
                                iconRes = R.drawable.icon_quote,
                                label = "Quote",
                                onClick = { openQuote() }
                            )
                        }
                    }
                }
            }
        }

        // Bottom row: Shop, Quests, Edit Garden, Visit. Edit Garden turns peach while active.
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SquareIconCard(
                iconRes = R.drawable.icon_shop,
                label = "Shop",
                onClick = { showShopScreen = true }
            )
            SquareIconCard(
                iconRes = R.drawable.icon_quests,
                label = "Quests",
                onClick = { showQuestsScreen = true }
            )
            SquareIconCard(
                iconRes = R.drawable.icon_edit,
                label = "Edit",
                containerColor = editGardenColor,
                onClick = {
                    if (isEditMode) {
                        isEditMode = false
                        selectItem(null)
                    } else {
                        isEditMode = true
                    }
                }
            )
            SquareIconCard(
                iconRes = R.drawable.icon_people,
                label = "Visit",
                onClick = { showVisitGardensScreen = true }
            )
        }

        }

        // Weather (Figma node 1:2041)
        if (showWeatherDialog) {
            WeatherDialog(onDismiss = { showWeatherDialog = false })
        }

        // Settings. The scrim and panel animate separately so one fades while the other slides.
        AnimatedVisibility(
            visible = showSettingsPanel,
            enter = fadeIn(animationSpec = tween(300)),
            exit = fadeOut(animationSpec = tween(300))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ScrimBlack)
                    .clickable { showSettingsPanel = false }
            )
        }

        AnimatedVisibility(
            visible = showSettingsPanel,
            modifier = Modifier.align(Alignment.CenterStart),
            enter = slideInHorizontally(animationSpec = tween(300), initialOffsetX = { -it }),
            exit = slideOutHorizontally(animationSpec = tween(300), targetOffsetX = { -it })
        ) {
            SettingsPanel(
                username = username,
                onDismiss = { showSettingsPanel = false },
                onAvatarClick = {
                    showSettingsPanel = false
                    onAvatarClick()
                },
                onLogoutClick = {
                    showSettingsPanel = false
                    onLogoutClick()
                },
                onDeleteAccountClick = {
                    showSettingsPanel = false
                    onDeleteAccountOpen()
                    showDeleteAccountDialog = true
                }
            )
        }

        if (showDeleteAccountDialog) {
            DeleteAccountDialog(
                isDeleting = isDeletingAccount,
                error = deleteAccountError,
                onDelete = onDeleteAccount,
                onDismiss = { showDeleteAccountDialog = false }
            )
        }

        if (showRemovePlantDialog) {
            ConfirmDialog(
                title = "Put this plant back in your bag?",
                text = "It will be a sprout again the next time you plant it.",
                confirmLabel = "PUT BACK",
                onConfirm = {
                    showRemovePlantDialog = false
                    removeSelectedItem()
                },
                onDismiss = { showRemovePlantDialog = false }
            )
        }

        // Keeps taps on empty parts of a full screen page from reaching the garden behind it.
        if (showShopScreen || showNotificationsScreen || showVisitGardensScreen ||
            showQuestsScreen || showJournalScreen || showAddDecorationScreen || showAddPlantScreen
        ) {
            Box(modifier = Modifier.fillMaxSize().pointerInput(Unit) {})
        }

        // Shop (Figma node 1:1410)
        if (showShopScreen) {
            ShopScreen(
                coins = coins,
                message = shopMessage,
                onBuy = shopViewModel::buy,
                onDismissMessage = shopViewModel::dismissMessage,
                onClose = { showShopScreen = false }
            )
        }

        // Notifications
        if (showNotificationsScreen) {
            NotificationsScreen(
                onClose = { showNotificationsScreen = false },
                onVisit = { item ->
                    startTravelTransition("Traveling to garden") {
                        visitTarget = VisitTarget(item.gardenName, item.username, VisitOrigin.NOTIFICATIONS)
                    }
                }
            )
        }

        // Visit Gardens
        if (showVisitGardensScreen) {
            VisitGardensScreen(
                onClose = { showVisitGardensScreen = false },
                onVisit = { item ->
                    startTravelTransition("Traveling to garden") {
                        visitTarget = VisitTarget(item.gardenName, item.username, VisitOrigin.VISIT_GARDENS)
                    }
                }
            )
        }

        // Quests. Hidden while the journal is open, and shown again when it closes.
        if (showQuestsScreen && !showJournalScreen) {
            QuestsScreen(
                weatherQuests = quests.filter { it.group == QuestGroup.WEATHER },
                dailyQuests = quests.filter { it.group == QuestGroup.DAILY },
                onStart = { startQuest(it) },
                onClose = { showQuestsScreen = false }
            )
        }

        // Quote of the Day (Figma node 1:1197). Drawn after Quests because it can be
        // opened from there.
        if (showQuoteDialog) {
            QuoteOfTheDayDialog(
                onDismiss = { showQuoteDialog = false },
                onSaveQuote = {
                    showQuoteDialog = false
                    showSaveQuoteDialog = true
                }
            )
        }

        // Save Quote (Figma node 1:1137)
        if (showSaveQuoteDialog) {
            SaveQuoteDialog(onDismiss = { showSaveQuoteDialog = false })
        }

        // Journal
        if (showJournalScreen) {
            JournalScreen(
                entries = journalEntries,
                start = journalStart,
                onSave = { entry ->
                    journalViewModel.save(entry.toData())
                    // Writing in the journal completes the matching quests.
                    questsViewModel.complete(SeedData.QUEST_DAILY_JOURNAL)
                    questsViewModel.complete(
                        if (entry.type == EntryEditorMode.DRAWING) SeedData.QUEST_WEATHER_DRAW
                        else SeedData.QUEST_WEATHER_MEMORY
                    )
                },
                onUpdate = { entry -> journalViewModel.update(entry.toData()) },
                onDelete = { entry -> journalViewModel.delete(entry.id) },
                onClose = { showJournalScreen = false }
            )
        }

        // Add Decoration
        if (showAddDecorationScreen) {
            AddItemScreen(
                title = "Select Decoration to Add:",
                items = ownedDecorations.map { AddItemOption(it.item.key, drawableFor(it.item.key), it.item.label, it.owned) },
                confirmLabel = "ADD DECORATION",
                badgeBorderColor = NoteBrown,
                onConfirm = { option -> placeItem(option.key) },
                onClose = { showAddDecorationScreen = false }
            )
        }

        // Add Plant
        if (showAddPlantScreen) {
            AddItemScreen(
                title = "Select Plant to Add:",
                items = ownedPlants.map { AddItemOption(it.item.key, drawableFor(it.item.key), it.item.label, it.owned) },
                confirmLabel = "ADD PLANT",
                badgeBorderColor = PriceBorderGray,
                onConfirm = { option -> placeItem(option.key) },
                onClose = { showAddPlantScreen = false }
            )
        }

        // Visiting a garden. Covers the list it was opened from. Leaving closes both and returns to
        // the main garden.
        val currentVisitTarget = visitTarget
        if (currentVisitTarget != null) {
            VisitingGardenScreen(
                target = currentVisitTarget,
                onLeave = {
                    startTravelTransition("Returning to garden") {
                        visitTarget = null
                        showNotificationsScreen = false
                        showVisitGardensScreen = false
                    }
                }
            )
        }

        // Travel overlay. Drawn last so it covers every other screen.
        AnimatedVisibility(
            visible = showTravelOverlay,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(),
            exit = fadeOut(animationSpec = tween(600))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DirtBrown),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = travelLabel + ".".repeat(travelDotCount),
                    fontFamily = JuaFontFamily,
                    fontSize = 22.sp,
                    color = ButtonTextCream
                )
            }
        }
    }
}

@Composable
private fun WeatherDialog(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScrimBlack)
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 220.dp)
                .clickable { } // keeps taps from reaching the scrim
                .clip(RoundedCornerShape(10.dp))
                .background(CardCream)
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Weather (Rainy)", fontFamily = JuaFontFamily, fontSize = 16.sp, color = TextBlack)
                Text(
                    text = "✕",
                    fontSize = 16.sp,
                    color = TextBlack,
                    modifier = Modifier.clickable(onClick = onDismiss)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Image(
                painter = painterResource(R.drawable.icon_weather_rainy),
                contentDescription = "Rainy",
                modifier = Modifier
                    .heightIn(max = 150.dp)
                    .aspectRatio(760f / 748f, matchHeightConstraintsFirst = true),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Water your plants every day to help them grow!",
                fontFamily = JuaFontFamily,
                fontSize = 15.sp,
                color = TextBlack,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun QuoteOfTheDayDialog(
    onDismiss: () -> Unit,
    onSaveQuote: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScrimBlack)
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 260.dp)
                .clickable { } // keeps taps from reaching the scrim
                .clip(RoundedCornerShape(10.dp))
                .background(CardCream)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Quote of the Day!", fontFamily = JuaFontFamily, fontSize = 17.sp, color = TextBlack)
                Text(
                    text = "✕",
                    fontSize = 15.sp,
                    color = TextBlack,
                    modifier = Modifier.clickable(onClick = onDismiss)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            // Height is set directly because the screen is short in landscape. Sizing by width
            // pushed the title and button off screen.
            QuoteCard(maxHeight = 190.dp, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(10.dp))
            PrimaryActionButton(
                text = "SAVE QUOTE",
                onClick = onSaveQuote,
                fillWidth = false,
                height = 34.dp,
                fontSize = 15.sp,
                horizontalContentPadding = 20.dp
            )
        }
    }
}

/** Today's quote, written on the watercolor card. */
@Composable
private fun QuoteCard(maxHeight: Dp, fontSize: TextUnit) {
    val quote = remember { DailyContent.quote() }
    Box(
        modifier = Modifier
            .heightIn(max = maxHeight)
            .aspectRatio(1224f / 1068f, matchHeightConstraintsFirst = true)
            .clip(RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.quote_card_blank),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        // The painted area sits a little above and to the left of the middle.
        Text(
            text = quote,
            fontFamily = JuaFontFamily,
            fontSize = fontSize,
            lineHeight = fontSize * 1.25f,
            color = NoteBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth(0.66f)
                .padding(bottom = maxHeight * 0.1f)
        )
    }
}

@Composable
private fun SaveQuoteDialog(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScrimBlack)
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .clickable { } // keeps taps from reaching the scrim
                .clip(RoundedCornerShape(10.dp))
                .background(CardCream)
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Successfully Saved!", fontFamily = JuaFontFamily, fontSize = 16.sp, color = TextBlack)
                Text(
                    text = "✕",
                    fontSize = 15.sp,
                    color = TextBlack,
                    modifier = Modifier.clickable(onClick = onDismiss)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            // Height is set directly, as in the quote dialog.
            QuoteCard(maxHeight = 160.dp, fontSize = 13.sp)
        }
    }
}

/**
 * Settings panel. The cream background reaches the screen edges and only the content is inset. The
 * caller handles the scrim and slide animation.
 */
@Composable
private fun SettingsPanel(
    username: String,
    onDismiss: () -> Unit,
    onAvatarClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit
) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.526f)
                .shadow(8.dp)
                .background(CardCream)
                .clickable(enabled = false) {} // keeps taps from reaching the scrim
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom
                        )
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                // Close button
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "✕",
                        fontFamily = JuaFontFamily,
                        fontSize = 22.sp,
                        color = TextBlack,
                        modifier = Modifier.align(Alignment.TopEnd).clickable(onClick = onDismiss)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Profile photo, username and location
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.dp, Color.Black, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.avatar_sprout),
                            contentDescription = username,
                            modifier = Modifier.size(60.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(text = username, fontFamily = JuaFontFamily, fontSize = 20.sp, color = TextBlack)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = "Seattle, WA", fontFamily = JuaFontFamily, fontSize = 15.sp, color = NoteBrown)
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                SettingsRow(icon = Icons.Filled.Person, label = "Avatar", onClick = onAvatarClick)
                Spacer(modifier = Modifier.height(12.dp))
                SettingsRow(icon = Icons.Outlined.Watch, label = "Smart Watch Connection", onClick = {})
                Spacer(modifier = Modifier.height(12.dp))
                SettingsRow(icon = Icons.Outlined.Settings, label = "Settings", onClick = {})
                Spacer(modifier = Modifier.height(12.dp))
                SettingsRow(icon = Icons.Outlined.Help, label = "Help Center", onClick = {})
                Spacer(modifier = Modifier.height(12.dp))
                SettingsRow(icon = Icons.Outlined.ExitToApp, label = "Log out", onClick = onLogoutClick)
                Spacer(modifier = Modifier.height(12.dp))
                SettingsRow(
                    icon = Icons.Outlined.Delete,
                    label = "Delete account",
                    onClick = onDeleteAccountClick
                )
            }
        }
}

/** Asks for the password before deleting, so it can't happen by accident or on a borrowed phone. */
@Composable
private fun DeleteAccountDialog(
    isDeleting: Boolean,
    error: String?,
    onDelete: (password: String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScrimBlack)
            .clickable(enabled = !isDeleting, onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .clickable { } // keeps taps from reaching the scrim
                .clip(RoundedCornerShape(10.dp))
                .background(CardCream)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(text = "Delete your account?", fontFamily = JuaFontFamily, fontSize = 20.sp, color = TextBlack)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "This deletes your garden, coins, quests and journal for good. It can't be undone.",
                fontFamily = JuaFontFamily,
                fontSize = 15.sp,
                color = TextBlack
            )
            Spacer(modifier = Modifier.height(16.dp))
            LabeledField(
                label = "ENTER YOUR PASSWORD",
                value = password,
                onValueChange = { password = it },
                isPassword = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            FormError(error)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CANCEL",
                    fontFamily = JuaFontFamily,
                    fontSize = 16.sp,
                    color = TextBlack,
                    modifier = Modifier
                        .clickable(enabled = !isDeleting, onClick = onDismiss)
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                )
                PrimaryActionButton(
                    text = if (isDeleting) "DELETING..." else "DELETE",
                    enabled = !isDeleting,
                    onClick = { onDelete(password) },
                    fillWidth = false,
                    height = 40.dp,
                    fontSize = 16.sp,
                    horizontalContentPadding = 20.dp
                )
            }
        }
    }
}

/** One row in the Settings panel. Darkens on hover. */
@Composable
private fun SettingsRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val rowBackground by animateColorAsState(
        targetValue = if (isHovered) SelectedPeach else Color.Transparent,
        label = "settings-row-hover"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(rowBackground)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.Black,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = label, fontFamily = JuaFontFamily, fontSize = 16.sp, color = TextBlack)
    }
}

/** Tabs on the Shop screen. */
private enum class ShopTab(val label: String) {
    MYSTERY_BAGS("Mystery Bags"),
    PLANTS("Plants"),
    DECORATIONS("Decorations")
}

/** Shop screen (Figma node 1:1410). Full page with mystery bags, plants and decorations. */
@Composable
private fun ShopScreen(
    coins: Int,
    message: String?,
    onBuy: (catalogKey: String) -> Unit,
    onDismissMessage: () -> Unit,
    onClose: () -> Unit
) {
    // Purchase messages clear themselves.
    LaunchedEffect(message) {
        if (message != null) {
            delay(2200)
            onDismissMessage()
        }
    }

    var selectedTab by remember { mutableStateOf(ShopTab.MYSTERY_BAGS) }

    // No insets here, so the header, tabs and content fill the screen edge to edge.
    Box(modifier = Modifier.fillMaxSize().background(BackgroundGreen)) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            PriceTag(
                price = coins,
                modifier = Modifier.align(Alignment.CenterStart),
                coinSize = 26.dp,
                fontSize = 20.sp,
                horizontalPadding = 12.dp,
                verticalPadding = 6.dp
            )
            Text(
                text = "SHOP",
                fontFamily = JuaFontFamily,
                fontSize = 26.sp,
                color = TextBlack,
                modifier = Modifier.align(Alignment.Center)
            )
            Text(
                text = "✕",
                fontFamily = JuaFontFamily,
                fontSize = 22.sp,
                color = TextBlack,
                modifier = Modifier.align(Alignment.CenterEnd).clickable(onClick = onClose)
            )
        }

        // Category tabs
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShopTab.values().forEach { tab ->
                val selected = tab == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                        .background(ButtonRed)
                        .border(
                            width = 3.dp,
                            color = if (selected) CardCream else Color.Black,
                            shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
                        )
                        .clickable { selectedTab = tab }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        fontFamily = JuaFontFamily,
                        fontSize = 15.sp,
                        color = CardCream,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Content area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(SelectedPeach)
        ) {
            when (selectedTab) {
                ShopTab.MYSTERY_BAGS -> {
                    // Same grid and card size on all three tabs so the cards line up.
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 40.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        items(Catalog.bags) { bag ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                MysteryBagCard(
                                    iconRes = drawableFor(bag.key),
                                    label = bag.label,
                                    price = bag.price,
                                    onClick = { onBuy(bag.key) },
                                    cardWidth = 106.dp,
                                    cardHeight = 140.dp,
                                    cardPadding = 8.dp,
                                    // Brown borders here, black and gray on the other tabs.
                                    iconSize = 68.dp,
                                    labelFontSize = 15.sp,
                                    labelBoxHeight = 22.dp,
                                    spacerHeight = 4.dp,
                                    priceCoinSize = 18.dp,
                                    priceFontSize = 15.sp,
                                    priceHorizontalPadding = 8.dp,
                                    priceVerticalPadding = 3.dp,
                                    priceSpacing = 4.dp,
                                    priceTextColor = NoteBrown
                                )
                            }
                        }
                    }
                }
                ShopTab.PLANTS -> {
                    // Always 7 per row. The side padding keeps cards off the screen edges.
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 40.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        items(Catalog.plants) { plant ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                MysteryBagCard(
                                    iconRes = drawableFor(plant.key),
                                    label = plant.label,
                                    price = plant.price,
                                    onClick = { onBuy(plant.key) },
                                    cardWidth = 106.dp,
                                    cardHeight = 140.dp,
                                    cardPadding = 8.dp,
                                    cardBorderColor = FieldBorderBlack,
                                    iconSize = 68.dp,
                                    labelFontSize = 15.sp,
                                    labelBoxHeight = 22.dp,
                                    spacerHeight = 4.dp,
                                    priceCoinSize = 18.dp,
                                    priceFontSize = 15.sp,
                                    priceHorizontalPadding = 8.dp,
                                    priceVerticalPadding = 3.dp,
                                    priceSpacing = 4.dp,
                                    priceBorderColor = PriceBorderGray
                                )
                            }
                        }
                    }
                }
                ShopTab.DECORATIONS -> {
                    // Same grid as Plants. Empty slots fill out the last row.
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 40.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        items(decorationShopItems) { item ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item != null) {
                                    MysteryBagCard(
                                        iconRes = drawableFor(item.key),
                                        label = item.label,
                                        price = item.price,
                                        onClick = { onBuy(item.key) },
                                        cardWidth = 106.dp,
                                        cardHeight = 140.dp,
                                        cardPadding = 8.dp,
                                        cardBorderColor = FieldBorderBlack,
                                        iconSize = 68.dp,
                                        labelFontSize = 15.sp,
                                        labelBoxHeight = 22.dp,
                                        spacerHeight = 4.dp,
                                        priceCoinSize = 18.dp,
                                        priceFontSize = 15.sp,
                                        priceHorizontalPadding = 8.dp,
                                        priceVerticalPadding = 3.dp,
                                        priceSpacing = 4.dp,
                                        priceBorderColor = PriceBorderGray
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .width(106.dp)
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(CardCream)
                                            .border(1.dp, FieldBorderBlack, RoundedCornerShape(12.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
        if (message != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp)
                    .clip(RoundedCornerShape(50))
                    .background(CardCream)
                    .border(1.dp, NoteBrown, RoundedCornerShape(50))
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(text = message, fontFamily = JuaFontFamily, fontSize = 16.sp, color = TextBlack)
            }
        }
    }
}

/** One item in the shop. Fixed size so cards line up whatever the label or image. */
@Composable
private fun MysteryBagCard(
    iconRes: Int,
    label: String,
    price: Int,
    cardWidth: Dp = 132.dp,
    cardHeight: Dp = 200.dp,
    cardPadding: Dp = 10.dp,
    cardBorderColor: Color = NoteBrown,
    iconSize: Dp = 104.dp,
    labelFontSize: TextUnit = 15.sp,
    labelBoxHeight: Dp = 34.dp,
    spacerHeight: Dp = 8.dp,
    priceCoinSize: Dp = 22.dp,
    priceFontSize: TextUnit = 15.sp,
    priceHorizontalPadding: Dp = 10.dp,
    priceVerticalPadding: Dp = 4.dp,
    priceSpacing: Dp = 6.dp,
    priceBorderColor: Color = NoteBrown,
    priceTextColor: Color = TextBlack,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .width(cardWidth)
            .height(cardHeight)
            .clip(RoundedCornerShape(12.dp))
            .background(CardCream)
            .border(1.dp, cardBorderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(cardPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(labelBoxHeight),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = JuaFontFamily,
                fontSize = labelFontSize,
                color = TextBlack,
                textAlign = TextAlign.Center,
                lineHeight = 17.sp,
                maxLines = 2
            )
        }
        Spacer(modifier = Modifier.height(spacerHeight))
        Image(
            painter = painterResource(iconRes),
            contentDescription = label,
            modifier = Modifier.size(iconSize)
        )
        Spacer(modifier = Modifier.height(spacerHeight))
        PriceTag(
            price = price,
            coinSize = priceCoinSize,
            fontSize = priceFontSize,
            horizontalPadding = priceHorizontalPadding,
            verticalPadding = priceVerticalPadding,
            spacing = priceSpacing,
            borderColor = priceBorderColor,
            textColor = priceTextColor
        )
    }
}

/**
 * Coin icon and price in one pill. Sizes are parameters because plant cards use a smaller one.
 */
@Composable
private fun PriceTag(
    price: Int,
    modifier: Modifier = Modifier,
    coinSize: Dp = 22.dp,
    fontSize: TextUnit = 15.sp,
    horizontalPadding: Dp = 10.dp,
    verticalPadding: Dp = 4.dp,
    spacing: Dp = 6.dp,
    borderColor: Color = NoteBrown,
    textColor: Color = TextBlack
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(CardCream)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.icon_coin),
            contentDescription = "coin",
            modifier = Modifier.size(coinSize)
        )
        Spacer(modifier = Modifier.width(spacing))
        Text(
            text = price.toString(),
            fontFamily = JuaFontFamily,
            fontSize = fontSize,
            color = textColor
        )
    }
}

/** 17 decorations plus 4 empty slots to fill the 7x3 grid. */
private val decorationShopItems: List<CatalogItem?> = Catalog.decorations + List(4) { null }

/**
 * One notification, and the garden that VISIT opens. The senders and gardens are sample data.
 */
private data class NotificationItem(
    val iconRes: Int,
    val text: String,
    val gardenName: String,
    val username: String
)

/** Sample notifications, in the order used in Figma. */
private val newNotifications = listOf(
    NotificationItem(R.drawable.notif_heart, "SillyDog283 sent a heart to your garden!", "Little Garden", "SillyDog283"),
    NotificationItem(R.drawable.notif_tulip, "MerryMarina sent a Tulip to your garden!", "Marina's Meadow", "MerryMarina")
)

private val pastNotifications = listOf(
    NotificationItem(R.drawable.notif_flower, "DragonRider23 sent a flower to your garden!", "Dragon's Den", "DragonRider23"),
    NotificationItem(R.drawable.notif_smiley, "Mocha_Lover823 sent a smiley to your garden!", "Mocha Grove", "Mocha_Lover823"),
    NotificationItem(R.drawable.notif_smiley, "MysteriousMoo444 sent a Smiley to your garden!", "Moonlit Meadow", "MysteriousMoo444"),
    NotificationItem(R.drawable.notif_star, "RacoonDog817 sent a star to your garden!", "Raccoon Ridge", "RacoonDog817")
)

/** Notifications screen: new on the left, past on the right. */
@Composable
private fun NotificationsScreen(onClose: () -> Unit, onVisit: (NotificationItem) -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(CardCream)) {
    Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text(
                text = "NOTIFICATION",
                fontFamily = JuaFontFamily,
                fontSize = 26.sp,
                color = TextBlack,
                modifier = Modifier.align(Alignment.Center)
            )
            Text(
                text = "✕",
                fontFamily = JuaFontFamily,
                fontSize = 22.sp,
                color = TextBlack,
                modifier = Modifier.align(Alignment.CenterEnd).clickable(onClick = onClose)
            )
        }

        Row(modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 28.dp, vertical = 8.dp)) {
            // New notifications
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Text(
                    text = "New Notifications",
                    fontFamily = JuaFontFamily,
                    fontSize = 15.sp,
                    color = NoteBrown
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    newNotifications.forEach { NotificationCard(it, onVisit) }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 8.dp, horizontal = 8.dp)
                    .width(1.dp)
                    .background(Color.Black)
            )

            // Past notifications
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Text(
                    text = "Past Notifications",
                    fontFamily = JuaFontFamily,
                    fontSize = 15.sp,
                    color = NoteBrown
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    lazyColumnItems(pastNotifications) { NotificationCard(it, onVisit) }
                }
            }
        }
    }
    }
}

/** One notification row with a VISIT button. */
@Composable
private fun NotificationCard(item: NotificationItem, onVisit: (NotificationItem) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SelectedPeach)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(item.iconRes),
            contentDescription = null,
            modifier = Modifier.size(58.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = item.text,
            fontFamily = JuaFontFamily,
            fontSize = 15.sp,
            lineHeight = 18.sp,
            color = TextBlack,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(ButtonRed)
                .border(1.dp, Color.Black, RoundedCornerShape(10.dp))
                .clickable { onVisit(item) }
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = "VISIT",
                fontFamily = JuaFontFamily,
                fontSize = 15.sp,
                color = ButtonTextCream
            )
        }
    }
}

/** One garden in the Visit Gardens list. */
private data class VisitGardenItem(val avatarRes: Int, val gardenName: String, val username: String)

private val thisWeeksShowcase = listOf(
    VisitGardenItem(R.drawable.avatar_sprout, "My Sprout Land", "Sunny_Sprout"),
    VisitGardenItem(R.drawable.avatar_little_garden, "Little Garden", "SillyDog283")
)

private val otherGardens = listOf(
    VisitGardenItem(R.drawable.avatar_fairy_land, "Fairy Land", "Ghastly_Tim21"),
    VisitGardenItem(R.drawable.avatar_cozy_cove, "Cozy Cove", "SuperFly42"),
    VisitGardenItem(R.drawable.avatar_home_garden, "Home Garden", "Faith91"),
    VisitGardenItem(R.drawable.avatar_safe_space, "Safe Space", "RobDog25"),
    VisitGardenItem(R.drawable.avatar_my_little_land, "My Little Land", "SunnyMe"),
    VisitGardenItem(R.drawable.avatar_plant_city, "Plant City", "BookWorm91")
)

/** Visit Gardens screen: this week's showcase on the left, other gardens on the right. */
@Composable
private fun VisitGardensScreen(onClose: () -> Unit, onVisit: (VisitGardenItem) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CardCream)
    ) {
    Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text(
                text = "VISIT GARDENS",
                fontFamily = JuaFontFamily,
                fontSize = 26.sp,
                color = TextBlack,
                modifier = Modifier.align(Alignment.Center)
            )
            Text(
                text = "✕",
                fontFamily = JuaFontFamily,
                fontSize = 22.sp,
                color = TextBlack,
                modifier = Modifier.align(Alignment.CenterEnd).clickable(onClick = onClose)
            )
        }

        Row(modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 28.dp, vertical = 8.dp)) {
            // This week's showcase
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Text(
                    text = "This Week's Showcase",
                    fontFamily = JuaFontFamily,
                    fontSize = 15.sp,
                    color = NoteBrown
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    thisWeeksShowcase.forEach { GardenCard(it, onVisit) }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 8.dp, horizontal = 8.dp)
                    .width(1.dp)
                    .background(Color.Black)
            )

            // Other gardens
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Text(
                    text = "Other Gardens",
                    fontFamily = JuaFontFamily,
                    fontSize = 15.sp,
                    color = NoteBrown
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    lazyColumnItems(otherGardens) { GardenCard(it, onVisit) }
                }
            }
        }
    }
    }
}

/** One garden row with a VISIT button. */
@Composable
private fun GardenCard(item: VisitGardenItem, onVisit: (VisitGardenItem) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SelectedPeach)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The avatar is scaled to fit inside a larger circle so faces aren't cropped.
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(CardCream),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(item.avatarRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.gardenName,
                fontFamily = JuaFontFamily,
                fontSize = 15.sp,
                color = TextBlack
            )
            Text(
                text = item.username,
                fontFamily = JuaFontFamily,
                fontSize = 15.sp,
                color = Color.Black.copy(alpha = 0.4f)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(ButtonRed)
                .border(1.dp, Color.Black, RoundedCornerShape(10.dp))
                .clickable { onVisit(item) }
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = "VISIT",
                fontFamily = JuaFontFamily,
                fontSize = 15.sp,
                color = ButtonTextCream
            )
        }
    }
}

/** Quests screen: weather quests on the left, daily quests on the right. */
@Composable
private fun QuestsScreen(
    weatherQuests: List<Quest>,
    dailyQuests: List<Quest>,
    onStart: (Quest) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CardCream)
    ) {
    Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text(
                text = "QUESTS",
                fontFamily = JuaFontFamily,
                fontSize = 32.sp,
                color = TextBlack,
                modifier = Modifier.align(Alignment.Center)
            )
            Text(
                text = "✕",
                fontFamily = JuaFontFamily,
                fontSize = 22.sp,
                color = TextBlack,
                modifier = Modifier.align(Alignment.CenterEnd).clickable(onClick = onClose)
            )
        }

        Row(modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 28.dp, vertical = 8.dp)) {
            // Weather quests
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Text(
                    text = "Weather Special Quests",
                    fontFamily = JuaFontFamily,
                    fontSize = 15.sp,
                    color = NoteBrown
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    weatherQuests.forEach { QuestCard(it, onStart = { onStart(it) }) }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 8.dp, horizontal = 8.dp)
                    .width(1.dp)
                    .background(Color.Black)
            )

            // Daily quests
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Text(
                    text = "Daily Quests",
                    fontFamily = JuaFontFamily,
                    fontSize = 15.sp,
                    color = NoteBrown
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    lazyColumnItems(dailyQuests) { QuestCard(it, onStart = { onStart(it) }) }
                }
            }
        }
    }
    }
}

/** One quest row with its status. Completed quests have an outline instead of the peach fill. */
@Composable
private fun QuestCard(item: Quest, onStart: () -> Unit) {
    val isCompleted = item.status == QuestStatus.COMPLETED
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isCompleted) CardCream else SelectedPeach)
            .then(
                if (isCompleted) {
                    Modifier.border(1.dp, Color.Black, RoundedCornerShape(14.dp))
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 12.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(drawableFor(item.iconKey)),
            contentDescription = null,
            modifier = Modifier.size(58.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.text,
                fontFamily = JuaFontFamily,
                fontSize = 15.sp,
                lineHeight = 18.sp,
                color = TextBlack
            )
            if (item.progressText != null) {
                Text(
                    text = item.progressText,
                    fontFamily = JuaFontFamily,
                    fontSize = 15.sp,
                    color = TextBlack
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        when (item.status) {
            QuestStatus.NOT_STARTED -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ButtonRed)
                        .border(1.dp, Color.Black, RoundedCornerShape(10.dp))
                        .clickable(onClick = onStart)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "START",
                        fontFamily = JuaFontFamily,
                        fontSize = 15.sp,
                        color = ButtonTextCream
                    )
                }
            }
            QuestStatus.IN_PROGRESS -> {
                Text(
                    text = "IN PROGRESS",
                    fontFamily = JuaFontFamily,
                    fontSize = 15.sp,
                    color = ButtonRed
                )
            }
            QuestStatus.COMPLETED -> {
                Text(
                    text = "COMPLETE",
                    fontFamily = JuaFontFamily,
                    fontSize = 15.sp,
                    color = Color(0xFF69BA76)
                )
            }
        }
    }
}

/** One selectable option on the Add Decoration / Add Plant screens, with how many are owned. */
private data class AddItemOption(val key: String, val iconRes: Int, val label: String, val owned: Int)

/**
 * Shared by the Add Decoration and Add Plant screens, which differ only in title, items, button
 * label and badge color. Select an item, then confirm to place it in the garden.
 */
@Composable
private fun AddItemScreen(
    title: String,
    items: List<AddItemOption>,
    confirmLabel: String,
    badgeBorderColor: Color,
    onConfirm: (AddItemOption) -> Unit,
    onClose: () -> Unit
) {
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(SelectedPeach)) {
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = title,
                        fontFamily = JuaFontFamily,
                        fontSize = 20.sp,
                        color = TextBlack,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                    Text(
                        text = "✕",
                        fontFamily = JuaFontFamily,
                        fontSize = 22.sp,
                        color = TextBlack,
                        modifier = Modifier.align(Alignment.CenterEnd).clickable(onClick = onClose)
                    )
                }

                // Same grid and card size as the Shop.
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 40.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(16.dp)
                ) {
                    itemsIndexed(items) { index, item ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            AddItemCard(
                                item = item,
                                isSelected = selectedIndex == index,
                                badgeBorderColor = badgeBorderColor,
                                onClick = { selectedIndex = index }
                            )
                        }
                    }
                }
            }

            // Confirm button
            val canConfirm = selectedIndex != null
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .shadow(4.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (canConfirm) ButtonRed else PriceBorderGray)
                    .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                    .then(
                        if (canConfirm) {
                            Modifier.clickable {
                                selectedIndex?.let { items.getOrNull(it) }?.let(onConfirm)
                                onClose()
                            }
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 28.dp, vertical = 12.dp)
            ) {
                Text(
                    text = confirmLabel,
                    fontFamily = JuaFontFamily,
                    fontSize = 20.sp,
                    color = ButtonTextCream,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** One owned item with its count. Turns peach with a red border when selected. */
@Composable
private fun AddItemCard(
    item: AddItemOption,
    isSelected: Boolean,
    badgeBorderColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(106.dp)
            .height(140.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) SelectedPeach else CardCream)
            .border(
                if (isSelected) 2.dp else 1.dp,
                if (isSelected) ButtonRed else FieldBorderBlack,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(22.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = item.label,
                fontFamily = JuaFontFamily,
                fontSize = 15.sp,
                color = TextBlack,
                textAlign = TextAlign.Center,
                lineHeight = 17.sp,
                maxLines = 2
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Image(
            painter = painterResource(item.iconRes),
            contentDescription = item.label,
            modifier = Modifier.size(68.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(CardCream)
                .border(1.dp, badgeBorderColor, RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = "\u00d7" + item.owned,
                fontFamily = JuaFontFamily,
                fontSize = 15.sp,
                color = TextBlack
            )
        }
    }
}

private enum class VisitOrigin { NOTIFICATIONS, VISIT_GARDENS }

/** The garden being visited and its owner. */
private data class VisitTarget(val gardenName: String, val username: String, val origin: VisitOrigin)

/** One sticker on the Send a Message panel. */
private data class MessageSticker(val iconRes: Int, val label: String)

// Two rows of three, in this order.
private val messageStickers = listOf(
    MessageSticker(R.drawable.sticker_thank_you, "Thank You"),
    MessageSticker(R.drawable.sticker_frog, "Froggy"),
    MessageSticker(R.drawable.sticker_bear_heart, "Bear Hug"),
    MessageSticker(R.drawable.sticker_tulip, "Tulip"),
    MessageSticker(R.drawable.sticker_smiley_wink, "Wink"),
    MessageSticker(R.drawable.sticker_star, "Star")
)

/** Shown while visiting someone's garden. The list it was opened from stays underneath. */
@Composable
private fun VisitingGardenScreen(target: VisitTarget, onLeave: () -> Unit) {
    // "Send a Message" is a small tab that expands into the sticker panel.
    var isSendPanelExpanded by remember { mutableStateOf(false) }
    var selectedSticker by remember { mutableStateOf<Int?>(null) }
    var showSentBanner by remember { mutableStateOf(false) }

    LaunchedEffect(showSentBanner) {
        if (showSentBanner) {
            delay(2200)
            showSentBanner = false
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(CardCream)) {
        Image(
            painter = painterResource(R.drawable.visiting_garden_background),
            contentDescription = "Garden background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            // Garden being visited
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(20.dp)
                    .widthIn(max = 260.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardCream)
                    .border(1.dp, Color.Black, RoundedCornerShape(10.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "You are visiting: " + target.gardenName,
                    fontFamily = JuaFontFamily,
                    fontSize = 20.sp,
                    color = NoteBrown
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = target.username,
                    fontFamily = JuaFontFamily,
                    fontSize = 15.sp,
                    color = NoteBrown
                )
            }

            // Leave button
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp)
                    .shadow(4.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(ButtonRed)
                    .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                    .clickable(onClick = onLeave)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "LEAVE",
                    fontFamily = JuaFontFamily,
                    fontSize = 20.sp,
                    color = ButtonTextCream,
                    textAlign = TextAlign.Center
                )
            }

            // One card that grows upward in place when expanded.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .widthIn(max = 210.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardCream)
                    .border(1.dp, Color.Black, RoundedCornerShape(10.dp))
            ) {
                AnimatedVisibility(
                    visible = isSendPanelExpanded,
                    enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        // Two rows of stickers
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StickerTile(messageStickers[0], selectedSticker) { selectedSticker = it }
                            StickerTile(messageStickers[1], selectedSticker) { selectedSticker = it }
                            StickerTile(messageStickers[2], selectedSticker) { selectedSticker = it }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StickerTile(messageStickers[3], selectedSticker) { selectedSticker = it }
                            StickerTile(messageStickers[4], selectedSticker) { selectedSticker = it }
                            StickerTile(messageStickers[5], selectedSticker) { selectedSticker = it }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            val canSend = selectedSticker != null
                            Box(
                                modifier = Modifier
                                    .shadow(4.dp, RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (canSend) ButtonRed else PriceBorderGray)
                                    .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                                    .then(if (canSend) Modifier.clickable { showSentBanner = true } else Modifier)
                                    .padding(horizontal = 24.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "SEND",
                                    fontFamily = JuaFontFamily,
                                    fontSize = 16.sp,
                                    color = ButtonTextCream,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isSendPanelExpanded = !isSendPanelExpanded }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Send a Message",
                        fontFamily = JuaFontFamily,
                        fontSize = 15.sp,
                        color = TextBlack
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    // Points up when collapsed, down when expanded.
                    Text(
                        text = if (isSendPanelExpanded) "▼" else "▲",
                        fontFamily = JuaFontFamily,
                        fontSize = 15.sp,
                        color = TextBlack
                    )
                }
            }
        }

        // "Message sent!" banner. Hides itself after a moment.
        AnimatedVisibility(
            visible = showSentBanner,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 8.dp, end = 16.dp),
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(LogoGreen)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Message sent successfully!",
                    fontFamily = JuaFontFamily,
                    fontSize = 15.sp,
                    color = ButtonTextCream
                )
            }
        }
    }
}

/** One sticker tile. Only one can be selected at a time. */
@Composable
private fun StickerTile(sticker: MessageSticker, selectedIconRes: Int?, onSelect: (Int) -> Unit) {
    val isSelected = selectedIconRes == sticker.iconRes
    Box(
        modifier = Modifier
            .size(52.dp)
            .then(if (!isSelected) Modifier.shadow(3.dp, RoundedCornerShape(10.dp)) else Modifier)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) SelectedPeach else CardCream)
            .clickable { onSelect(sticker.iconRes) }
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(sticker.iconRes),
            contentDescription = sticker.label,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}

/**
 * One journal entry. [preview] is the short text on the list card and is null for drawings.
 * Entries with [viewerReady] = false appear in the list but don't open.
 */
internal data class JournalEntry(
    val title: String,
    val caption: String,
    val pageNumber: Int,
    val preview: String?,
    val type: EntryEditorMode,
    val date: String,
    val prompt: String,
    val fullBody: String,
    val photoRes: Int? = null,
    val artRes: Int? = null,
    val viewerReady: Boolean = true,
    // Strokes for drawings made in the app. Null for writing and for the sample art.
    val strokes: List<DrawnStroke>? = null,
    // Width in pixels of the canvas they were drawn on.
    val canvasWidth: Float? = null,
    // Both are empty until the repository saves the entry.
    val id: String = "",
    val createdAt: Long = 0L
)

/** One stroke on the drawing canvas: its points, color and width. */
internal data class DrawnStroke(
    val points: List<Offset>,
    val color: Color,
    val strokeWidthDp: Dp
)

/** What the journal shows first. Quests open it straight at a new entry. */
private enum class JournalStart { LIST, NEW_ENTRY, DRAWING, WRITING }

/** Journal screen, with recent entries and a CREATE NEW button. */
@Composable
private fun JournalScreen(
    entries: List<JournalEntry>,
    start: JournalStart,
    onSave: (JournalEntry) -> Unit,
    onUpdate: (JournalEntry) -> Unit,
    onDelete: (JournalEntry) -> Unit,
    onClose: () -> Unit
) {
    // The journal is designed for portrait, so rotate while it's open and go back to landscape when
    // it closes.
    val activity = LocalContext.current as? Activity
    DisposableEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }

    var showCreateNewEntryDialog by remember { mutableStateOf(start == JournalStart.NEW_ENTRY) }
    var entryEditorMode by remember {
        mutableStateOf(
            when (start) {
                JournalStart.DRAWING -> EntryEditorMode.DRAWING
                JournalStart.WRITING -> EntryEditorMode.WRITING
                else -> null
            }
        )
    }
    // A quest asks for its own topic. Any other entry gets the prompt of the day.
    var questPrompt by remember {
        mutableStateOf(
            when (start) {
                JournalStart.DRAWING -> DailyContent.WEATHER_PROMPT
                JournalStart.WRITING -> DailyContent.MEMORY_PROMPT
                else -> null
            }
        )
    }
    // Kept by id, because positions change when entries are added or deleted on another device.
    var viewingEntryId by remember { mutableStateOf<String?>(null) }
    var editingEntry by remember { mutableStateOf<JournalEntry?>(null) }

    val currentEditorMode = entryEditorMode
    if (currentEditorMode != null) {
        JournalEntryEditorScreen(
            mode = currentEditorMode,
            editing = null,
            questPrompt = questPrompt,
            onClose = {
                entryEditorMode = null
                questPrompt = null
            },
            onSave = onSave
        )
        return
    }

    val currentEditing = editingEntry
    if (currentEditing != null) {
        // Closing returns to the entry, which is still set in viewingEntryId.
        JournalEntryEditorScreen(
            mode = currentEditing.type,
            editing = currentEditing,
            questPrompt = null,
            onClose = { editingEntry = null },
            onSave = onUpdate
        )
        return
    }

    val viewingIndex = entries.indexOfFirst { it.id == viewingEntryId }
    if (viewingIndex >= 0) {
        JournalEntryViewerScreen(
            entries = entries,
            index = viewingIndex,
            onShow = { viewingEntryId = entries[it].id },
            onEdit = { editingEntry = it },
            onDelete = {
                viewingEntryId = null
                onDelete(it)
            },
            onClose = { viewingEntryId = null }
        )
        return
    }

    // The background fills the whole screen, including behind the system bars.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SelectedPeach)
    ) {
        // The content is inset from the status bar, cutout and navigation bar.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardCream)
                    .padding(horizontal = 40.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "MY JOURNAL",
                    fontFamily = JuaFontFamily,
                    fontSize = 32.sp,
                    color = TextBlack
                )
            }

            Text(
                text = "✕",
                fontFamily = JuaFontFamily,
                fontSize = 28.sp,
                color = TextBlack,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 24.dp, end = 20.dp)
                    .clickable(onClick = onClose)
            )

            // Recent entries
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 100.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    // Room to scroll the last entry above the CREATE NEW button.
                    .padding(start = 28.dp, end = 28.dp, bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                entries.forEach { entry ->
                    JournalEntryCard(
                        entry = entry,
                        onClick = { if (entry.viewerReady) viewingEntryId = entry.id }
                    )
                }
            }

            // CREATE NEW button
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 20.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ButtonRed)
                    .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                    .clickable { showCreateNewEntryDialog = true }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(CardCream)
                            .border(2.dp, Color.Black, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "+", fontFamily = JuaFontFamily, fontSize = 15.sp, color = TextBlack)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CREATE NEW",
                        fontFamily = JuaFontFamily,
                        fontSize = 20.sp,
                        color = ButtonTextCream
                    )
                }
            }
        }

        // Create New Entry popup. Outside the inset box so the scrim covers the whole screen.
        if (showCreateNewEntryDialog) {
            CreateNewEntryDialog(
                onDismiss = { showCreateNewEntryDialog = false },
                onSelectMode = { mode ->
                    entryEditorMode = mode
                    showCreateNewEntryDialog = false
                }
            )
        }
    }
}

/** One entry on the journal list. */
@Composable
private fun JournalEntryCard(entry: JournalEntry, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CardCream)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = entry.title,
                fontFamily = JuaFontFamily,
                fontSize = 16.sp,
                color = TextBlack
            )
            Text(
                text = "pg ${entry.pageNumber}",
                fontFamily = JuaFontFamily,
                fontSize = 15.sp,
                color = NoteBrown
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = entry.caption,
                fontFamily = JuaFontFamily,
                fontSize = 15.sp,
                color = NoteBrown,
                modifier = Modifier.weight(0.4f)
            )
            if (entry.preview != null) {
                Text(
                    text = entry.preview,
                    fontFamily = JuaFontFamily,
                    fontSize = 15.sp,
                    color = NoteBrown,
                    modifier = Modifier.weight(0.6f)
                )
            }
        }
    }
}

/** Lets the player choose between a drawing and a writing entry. */
@Composable
private fun CreateNewEntryDialog(onDismiss: () -> Unit, onSelectMode: (EntryEditorMode) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(240.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CardCream)
                .clickable(enabled = false) {}
                .padding(vertical = 20.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Create New...",
                fontFamily = JuaFontFamily,
                fontSize = 24.sp,
                color = TextBlack,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            // Reuses the edit and journal icons for Drawing and Writing.
            CreateEntryOption(
                iconRes = R.drawable.icon_edit,
                label = "Drawing",
                onClick = { onSelectMode(EntryEditorMode.DRAWING) }
            )
            Spacer(modifier = Modifier.height(10.dp))
            CreateEntryOption(
                iconRes = R.drawable.icon_journal,
                label = "Writing",
                onClick = { onSelectMode(EntryEditorMode.WRITING) }
            )
        }
    }
}

@Composable
private fun CreateEntryOption(iconRes: Int, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SelectedPeach)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(36.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontFamily = JuaFontFamily,
            fontSize = 20.sp,
            color = TextBlack
        )
    }
}

/** Type of entry being created. */
internal enum class EntryEditorMode { DRAWING, WRITING }

/**
 * Editor for new entries, or for changing one that is already saved ([editing]). Drawing and
 * Writing share the header, title and toolbar layout. Writing has a text field and Drawing has a
 * canvas with pencil, eraser, color, undo and redo.
 */
@Composable
private fun JournalEntryEditorScreen(
    mode: EntryEditorMode,
    editing: JournalEntry?,
    questPrompt: String?,
    onClose: () -> Unit,
    onSave: (JournalEntry) -> Unit
) {
    // Remembered, so it doesn't change if midnight passes while writing.
    val prompt = remember {
        editing?.prompt ?: run {
            val topic = questPrompt ?: when (mode) {
                EntryEditorMode.DRAWING -> DailyContent.drawingPrompt()
                EntryEditorMode.WRITING -> DailyContent.writingPrompt()
            }
            "Today's Prompt: $topic"
        }
    }
    val typeLabel = if (mode == EntryEditorMode.DRAWING) "Art" else "Writing"
    val dateLabel = remember { editing?.date ?: journalDate() }

    // What SAVE stores. Body text is for Writing and strokes are for Drawing.
    var titleText by remember { mutableStateOf(editing?.title.orEmpty()) }
    var bodyText by remember { mutableStateOf(editing?.fullBody.orEmpty()) }

    // Finished strokes, the stroke being drawn, and undone strokes that Redo can restore. Drawing a
    // new stroke clears the redo list.
    val strokes = remember {
        mutableStateListOf<DrawnStroke>().apply { addAll(editing?.strokes.orEmpty()) }
    }
    val redoStack = remember { mutableStateListOf<DrawnStroke>() }
    val currentPoints = remember { mutableStateListOf<Offset>() }
    var currentColor by remember { mutableStateOf(Color.Black) }
    var isEraser by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    val pencilWidth = 4.dp
    val eraserWidth = 20.dp
    var canvasWidth by remember { mutableStateOf(editing?.canvasWidth ?: 0f) }
    var saveError by remember { mutableStateOf<String?>(null) }
    // Points closer together than this look the same and only make the saved drawing bigger.
    val minPointDistance = with(LocalDensity.current) { 2.dp.toPx() }
    val drawingColors = remember {
        listOf(
            Color.Black,
            Color(0xFFE53935),
            Color(0xFFFF8A00),
            Color(0xFFFFD600),
            Color(0xFF43A047),
            Color(0xFF1E88E5),
            Color(0xFF8E24AA),
            Color(0xFF6D4C41)
        )
    }

    // Keeps the drawing in proportion when the canvas has a different width than before, such as
    // when editing it on another device.
    fun onCanvasResized(newWidth: Float) {
        if (canvasWidth > 0f && newWidth > 0f && canvasWidth != newWidth) {
            val ratio = newWidth / canvasWidth
            listOf(strokes, redoStack).forEach { list ->
                val resized = list.map { it.copy(points = it.points.map { point -> point * ratio }) }
                list.clear()
                list.addAll(resized)
            }
        }
        canvasWidth = newWidth
    }

    fun saveAndClose() {
        val trimmedTitle = titleText.trim()
        val written = JournalEntry(
            title = trimmedTitle.ifEmpty { "Untitled Entry" },
            caption = "Today, ${if (mode == EntryEditorMode.DRAWING) "art" else "writing"}",
            // The repository assigns the real page number when the entry is saved.
            pageNumber = 0,
            preview = if (mode == EntryEditorMode.WRITING) {
                val trimmedBody = bodyText.trim()
                if (trimmedBody.isEmpty()) {
                    null
                } else if (trimmedBody.length > 24) {
                    trimmedBody.take(24) + "..."
                } else {
                    trimmedBody
                }
            } else {
                null
            },
            type = mode,
            date = dateLabel,
            prompt = prompt,
            fullBody = bodyText,
            strokes = if (mode == EntryEditorMode.DRAWING) strokes.toList() else null,
            canvasWidth = canvasWidth.takeIf { mode == EntryEditorMode.DRAWING && it > 0f }
        )
        val newEntry = editing?.copy(
            title = written.title,
            preview = written.preview,
            fullBody = written.fullBody,
            strokes = written.strokes,
            canvasWidth = written.canvasWidth
        ) ?: written
        if (newEntry.toData().isTooLarge()) {
            saveError = if (mode == EntryEditorMode.DRAWING) {
                "This drawing is too detailed to save. Try undoing a few strokes."
            } else {
                "This entry is too long to save. Try splitting it in two."
            }
            return
        }
        onSave(newEntry)
        onClose()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SelectedPeach)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(CardCream)
                        .padding(horizontal = 40.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "MY JOURNAL",
                        fontFamily = JuaFontFamily,
                        fontSize = 32.sp,
                        color = TextBlack
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Closes without saving. An arrow when editing, so it doesn't look like Delete.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(
                            if (editing == null) R.drawable.icon_delete else R.drawable.icon_arrow_back
                        ),
                        contentDescription = if (editing == null) "Discard" else "Cancel editing",
                        modifier = Modifier
                            .size(28.dp)
                            .clickable(onClick = onClose)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ButtonRed)
                            .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                            .clickable { saveAndClose() }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "SAVE",
                            fontFamily = JuaFontFamily,
                            fontSize = 20.sp,
                            color = ButtonTextCream
                        )
                    }
                }

                saveError?.let { message ->
                    Text(
                        text = message,
                        fontFamily = JuaFontFamily,
                        fontSize = 15.sp,
                        color = ButtonRed,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // The page. The toolbar overlaps its bottom edge.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White)
                            .padding(horizontal = 20.dp)
                            .padding(top = 16.dp, bottom = 90.dp)
                    ) {
                        Text(text = dateLabel, fontFamily = JuaFontFamily, fontSize = 15.sp, color = TextBlack)
                        Text(text = typeLabel, fontFamily = JuaFontFamily, fontSize = 15.sp, color = TextBlack)

                        Spacer(modifier = Modifier.height(20.dp))

                        // Editable title
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (titleText.isEmpty()) {
                                Text(
                                    text = "Entry Title",
                                    fontFamily = JuaFontFamily,
                                    fontSize = 20.sp,
                                    color = PriceBorderGray,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            BasicTextField(
                                value = titleText,
                                onValueChange = { titleText = it },
                                textStyle = TextStyle(
                                    fontFamily = JuaFontFamily,
                                    fontSize = 20.sp,
                                    color = TextBlack,
                                    textAlign = TextAlign.Center
                                ),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = prompt,
                            fontFamily = JuaFontFamily,
                            fontSize = 15.sp,
                            color = PriceBorderGray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        if (mode == EntryEditorMode.WRITING) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                if (bodyText.isEmpty()) {
                                    Text(
                                        text = "Start writing...",
                                        fontFamily = JuaFontFamily,
                                        fontSize = 15.sp,
                                        color = PriceBorderGray
                                    )
                                }
                                BasicTextField(
                                    value = bodyText,
                                    onValueChange = { bodyText = it },
                                    textStyle = TextStyle(
                                        fontFamily = JuaFontFamily,
                                        fontSize = 15.sp,
                                        color = TextBlack
                                    ),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            // Drawing canvas
                            DrawingCanvas(
                                strokes = strokes,
                                liveStroke = if (currentPoints.size > 1) {
                                    DrawnStroke(
                                        points = currentPoints.toList(),
                                        color = if (isEraser) Color.White else currentColor,
                                        strokeWidthDp = if (isEraser) eraserWidth else pencilWidth
                                    )
                                } else {
                                    null
                                },
                                onDragStart = { offset ->
                                    currentPoints.clear()
                                    currentPoints.add(offset)
                                },
                                onDrag = { offset ->
                                    val last = currentPoints.lastOrNull()
                                    if (last == null || (offset - last).getDistance() >= minPointDistance) {
                                        currentPoints.add(offset)
                                    }
                                },
                                onDragEnd = {
                                    if (currentPoints.size > 1) {
                                        strokes.add(
                                            DrawnStroke(
                                                points = currentPoints.toList(),
                                                color = if (isEraser) Color.White else currentColor,
                                                strokeWidthDp = if (isEraser) eraserWidth else pencilWidth
                                            )
                                        )
                                        redoStack.clear()
                                    }
                                    currentPoints.clear()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .onSizeChanged { onCanvasResized(it.width.toFloat()) }
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, PriceBorderGray, RoundedCornerShape(8.dp))
                            )
                        }
                    }

                    // Toolbar: drawing tools or writing tools, depending on the mode
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 20.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CardCream)
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (mode == EntryEditorMode.DRAWING) {
                            EditorTool(
                                label = "Pencil",
                                selected = !isEraser,
                                onClick = { isEraser = false; showColorPicker = false }
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.icon_edit),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            EditorTool(
                                label = "Eraser",
                                selected = isEraser,
                                onClick = { isEraser = true; showColorPicker = false }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFF6C9D6))
                                        .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                                )
                            }
                            EditorTool(
                                label = "Color",
                                selected = showColorPicker,
                                onClick = { showColorPicker = !showColorPicker }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(currentColor)
                                        .border(1.dp, Color.Black, CircleShape)
                                )
                            }
                            EditorTool(onClick = {
                                if (strokes.isNotEmpty()) {
                                    redoStack.add(strokes.removeAt(strokes.lastIndex))
                                }
                            }) {
                                Text(text = "UNDO", fontFamily = JuaFontFamily, fontSize = 15.sp, color = TextBlack)
                            }
                            EditorTool(onClick = {
                                if (redoStack.isNotEmpty()) {
                                    strokes.add(redoStack.removeAt(redoStack.lastIndex))
                                }
                            }) {
                                Text(text = "REDO", fontFamily = JuaFontFamily, fontSize = 15.sp, color = TextBlack)
                            }
                        } else {
                            EditorTool(label = "Photo") {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CardCream)
                                        .border(2.dp, Color.Black, RoundedCornerShape(4.dp))
                                )
                            }
                            EditorTool {
                                Text(text = "UNDO", fontFamily = JuaFontFamily, fontSize = 15.sp, color = TextBlack)
                            }
                            EditorTool {
                                Text(text = "REDO", fontFamily = JuaFontFamily, fontSize = 15.sp, color = TextBlack)
                            }
                        }
                    }

                    // Color picker above the toolbar. Choosing a color also turns the eraser off.
                    if (mode == EntryEditorMode.DRAWING && showColorPicker) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 86.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardCream)
                                .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            drawingColors.forEach { swatch ->
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (!isEraser && swatch == currentColor) 3.dp else 1.dp,
                                            color = Color.Black,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            currentColor = swatch
                                            isEraser = false
                                            showColorPicker = false
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Draws the finished strokes and the current one, and reports drags to the caller, which owns the
 * stroke state.
 */
@Composable
private fun DrawingCanvas(
    strokes: List<DrawnStroke>,
    liveStroke: DrawnStroke?,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .background(Color.White)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset -> onDragStart(offset) },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, _ ->
                        change.consume()
                        onDrag(change.position)
                    }
                )
            }
    ) {
        strokes.forEach { drawStroke(it) }
        liveStroke?.let { drawStroke(it) }
    }
}

/** Draws one stroke, or a dot for a single tap. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStroke(stroke: DrawnStroke) {
    if (stroke.points.isEmpty()) return
    if (stroke.points.size == 1) {
        drawCircle(
            color = stroke.color,
            radius = stroke.strokeWidthDp.toPx() / 2f,
            center = stroke.points.first()
        )
        return
    }
    val path = Path().apply {
        moveTo(stroke.points.first().x, stroke.points.first().y)
        stroke.points.drop(1).forEach { point -> lineTo(point.x, point.y) }
    }
    drawPath(
        path = path,
        color = stroke.color,
        style = Stroke(
            width = stroke.strokeWidthDp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

/** One toolbar button: an icon with an optional label. */
@Composable
private fun EditorTool(
    label: String? = null,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    icon: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (selected) SelectedPeach else Color.Transparent)
                .padding(4.dp)
        ) {
            icon()
        }
        if (label != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = label, fontFamily = JuaFontFamily, fontSize = 15.sp, color = TextBlack)
        }
    }
}

/**
 * Shows a saved entry, with buttons to edit or delete it. The chevrons at the bottom page through
 * all entries.
 */
@Composable
private fun JournalEntryViewerScreen(
    entries: List<JournalEntry>,
    index: Int,
    onShow: (index: Int) -> Unit,
    onEdit: (JournalEntry) -> Unit,
    onDelete: (JournalEntry) -> Unit,
    onClose: () -> Unit
) {
    val entry = entries[index]
    var showDeleteDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SelectedPeach)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(CardCream)
                        .padding(horizontal = 40.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "MY JOURNAL",
                        fontFamily = JuaFontFamily,
                        fontSize = 32.sp,
                        color = TextBlack
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Back to the journal list, edit and delete
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.icon_arrow_back),
                        contentDescription = "Back",
                        modifier = Modifier
                            .size(30.dp)
                            .clickable(onClick = onClose)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    // The sample art is a picture, so there is nothing to edit.
                    if (entry.artRes == null) {
                        Image(
                            painter = painterResource(R.drawable.icon_edit),
                            contentDescription = "Edit",
                            modifier = Modifier
                                .size(30.dp)
                                .clickable { onEdit(entry) }
                        )
                        Spacer(modifier = Modifier.width(20.dp))
                    }
                    Image(
                        painter = painterResource(R.drawable.icon_delete),
                        contentDescription = "Delete",
                        modifier = Modifier
                            .size(30.dp)
                            .clickable { showDeleteDialog = true }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // The page: date, title, prompt and the entry itself
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White)
                            .padding(horizontal = 20.dp)
                            .padding(top = 16.dp, bottom = 16.dp)
                    ) {
                        Text(text = entry.date, fontFamily = JuaFontFamily, fontSize = 15.sp, color = TextBlack)
                        Text(
                            text = if (entry.type == EntryEditorMode.DRAWING) "Art" else "Writing",
                            fontFamily = JuaFontFamily,
                            fontSize = 15.sp,
                            color = TextBlack
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = entry.title,
                            fontFamily = JuaFontFamily,
                            fontSize = 20.sp,
                            color = TextBlack,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (entry.prompt.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = entry.prompt,
                                fontFamily = JuaFontFamily,
                                fontSize = 15.sp,
                                color = PriceBorderGray,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        if (entry.type == EntryEditorMode.WRITING) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = entry.fullBody,
                                    fontFamily = JuaFontFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 24.sp,
                                    color = TextBlack
                                )
                                if (entry.photoRes != null) {
                                    Spacer(modifier = Modifier.height(18.dp))
                                    Image(
                                        painter = painterResource(entry.photoRes),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(314f / 209f)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        } else if (entry.artRes != null) {
                            Image(
                                painter = painterResource(entry.artRes),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        } else if (!entry.strokes.isNullOrEmpty()) {
                            // Drawing made in the app
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, PriceBorderGray, RoundedCornerShape(8.dp))
                            ) {
                                // Fit drawings made on a wider or narrower screen.
                                val fit = entry.canvasWidth?.let { size.width / it } ?: 1f
                                scale(scale = fit, pivot = Offset.Zero) {
                                    entry.strokes.forEach { drawStroke(it) }
                                }
                            }
                        } else {
                            // Nothing to show for this entry.
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }
                    }

                    Text(
                        text = entry.pageNumber.toString(),
                        fontFamily = JuaFontFamily,
                        fontSize = 15.sp,
                        color = TextBlack,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 6.dp, bottom = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Previous and next entry
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val canGoBack = index > 0
                    val canGoForward = index < entries.size - 1
                    Box(
                        modifier = Modifier
                            .size(width = 39.dp, height = 37.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ButtonRed)
                            .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                            .clickable(enabled = canGoBack) { onShow(index - 1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "‹",
                            fontFamily = JuaFontFamily,
                            fontSize = 20.sp,
                            color = if (canGoBack) ButtonTextCream else ButtonTextCream.copy(alpha = 0.5f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 39.dp, height = 37.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ButtonRed)
                            .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                            .clickable(enabled = canGoForward) { onShow(index + 1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "›",
                            fontFamily = JuaFontFamily,
                            fontSize = 20.sp,
                            color = if (canGoForward) ButtonTextCream else ButtonTextCream.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }

        if (showDeleteDialog) {
            ConfirmDialog(
                title = "Delete this entry?",
                text = "It will be gone for good.",
                confirmLabel = "DELETE",
                onConfirm = { onDelete(entry) },
                onDismiss = { showDeleteDialog = false }
            )
        }
    }
}

/** Asks before doing something that can't be undone. */
@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScrimBlack)
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clickable { } // keeps taps from reaching the scrim
                .clip(RoundedCornerShape(10.dp))
                .background(CardCream)
                .padding(20.dp)
        ) {
            Text(text = title, fontFamily = JuaFontFamily, fontSize = 20.sp, color = TextBlack)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = text,
                fontFamily = JuaFontFamily,
                fontSize = 15.sp,
                color = TextBlack
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CANCEL",
                    fontFamily = JuaFontFamily,
                    fontSize = 16.sp,
                    color = TextBlack,
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                )
                PrimaryActionButton(
                    text = confirmLabel,
                    onClick = onConfirm,
                    fillWidth = false,
                    height = 40.dp,
                    fontSize = 16.sp,
                    horizontalContentPadding = 20.dp
                )
            }
        }
    }
}
