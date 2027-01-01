package com.thryvii.app.data.repository

import com.thryvii.app.data.Catalog
import com.thryvii.app.data.GardenCell
import com.thryvii.app.data.GardenGrid
import com.thryvii.app.data.model.JournalEntry
import com.thryvii.app.data.model.PlacedItem
import com.thryvii.app.data.model.Profile
import com.thryvii.app.data.model.PurchaseResult
import com.thryvii.app.data.model.Quest
import com.thryvii.app.data.model.QuestStatus
import com.thryvii.app.data.state.AppState
import com.thryvii.app.data.state.AppStateStore
import com.thryvii.app.data.state.SeedData
import com.thryvii.app.data.state.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.random.Random

// All five repositories are thin views over one AppStateStore. They hold no data themselves, so
// whether it is kept in memory, on the phone or in the cloud is decided by which store AppContainer builds.

/** Fake sign-in for demos and tests: any email and password are accepted, nothing leaves the phone. */
class DefaultSessionRepository(private val store: AppStateStore) : SessionRepository {

    override val session: Flow<SessionState> =
        combine(store.loaded, store.state) { loaded, state -> SessionState(loaded, state.profile) }
            .distinctUntilChanged()

    override suspend fun signUp(email: String, password: String): AuthResult =
        store.transact { s ->
            val profile = (s.profile ?: Profile()).copy(email = email.trim())
            s.copy(profile = profile) to AuthResult.Success(profile)
        }

    override suspend fun signIn(email: String, password: String): AuthResult =
        store.transact { s ->
            val profile = s.profile ?: Profile(email = email.trim())
            s.copy(profile = profile) to AuthResult.Success(profile)
        }

    override suspend fun saveGarden(gardenName: String, username: String, trackLocation: Boolean) =
        store.update { s ->
            s.copy(
                profile = (s.profile ?: Profile()).copy(
                    gardenName = gardenName.trim(),
                    username = username.trim(),
                    trackLocation = trackLocation
                )
            )
        }

    override suspend fun saveStarterSeed(seed: String) = store.update { s ->
        s.copy(profile = (s.profile ?: Profile()).copy(starterSeed = seed))
    }

    override suspend fun saveAvatar(hairstyleIndex: Int, colorIndex: Int) = store.update { s ->
        s.copy(
            profile = (s.profile ?: Profile()).copy(
                hairstyleIndex = hairstyleIndex,
                colorIndex = colorIndex,
                onboardingComplete = true
            )
        )
    }

    override suspend fun signOut() = store.update { s -> s.copy(profile = null) }

    override suspend fun resetPassword(email: String): String? =
        "Any password works while Firebase is turned off."

    override suspend fun deleteAccount(password: String): String? {
        store.update { AppState() }
        return null
    }
}

class DefaultWalletRepository(private val store: AppStateStore) : WalletRepository {

    override val coins: Flow<Int> = store.state.map { it.coins }.distinctUntilChanged()

    override suspend fun add(amount: Int) = store.update { s ->
        s.copy(coins = (s.coins + amount).coerceAtLeast(0))
    }
}

class DefaultGardenRepository(private val store: AppStateStore) : GardenRepository {

    override val inventory: Flow<Map<String, Int>> =
        store.state.map { it.inventory }.distinctUntilChanged()

    override val placed: Flow<List<PlacedItem>> =
        store.state.map { GardenGrid.withCells(it.placed) }.distinctUntilChanged()

    override suspend fun purchase(catalogKey: String): PurchaseResult =
        store.transact { s ->
            val bag = Catalog.bag(catalogKey)
            val received = if (bag != null) Catalog.item(bag.pool.random(Random.Default)) else Catalog.item(catalogKey)
            val price = bag?.price ?: received?.price
            if (received == null || price == null) {
                return@transact s to PurchaseResult.UnknownItem
            }
            if (s.coins < price) {
                return@transact s to PurchaseResult.NotEnoughCoins
            }
            val owned = s.inventory[received.key] ?: 0
            val next = s.copy(
                coins = s.coins - price,
                inventory = s.inventory + (received.key to owned + 1)
            )
            next to PurchaseResult.Success(received, price)
        }

    override suspend fun place(itemKey: String): Long? =
        store.transact { s ->
            val placed = GardenGrid.withCells(s.placed)
            val owned = s.inventory[itemKey] ?: 0
            val cell = GardenGrid.cellFor(itemKey, placed)
            if (owned <= 0 || cell == null) {
                s to null
            } else {
                s.copy(
                    inventory = s.inventory + (itemKey to owned - 1),
                    placed = placed + PlacedItem(s.nextPlacedId, itemKey, cell.col, cell.row),
                    nextPlacedId = s.nextPlacedId + 1
                ) to s.nextPlacedId
            }
        }

    override suspend fun move(placedId: Long, cell: GardenCell): Boolean =
        store.transact { s ->
            val placed = GardenGrid.withCells(s.placed)
            if (placed.none { it.id == placedId } || cell !in GardenGrid.freeCells(placed)) {
                s to false
            } else {
                s.copy(
                    placed = placed.map {
                        if (it.id == placedId) it.copy(col = cell.col, row = cell.row) else it
                    }
                ) to true
            }
        }

    override suspend fun remove(placedId: Long) = store.update { s ->
        // Fix positions first, so the remaining items don't shift when one is taken out.
        val placed = GardenGrid.withCells(s.placed)
        val item = placed.firstOrNull { it.id == placedId } ?: return@update s
        s.copy(
            inventory = s.inventory + (item.key to (s.inventory[item.key] ?: 0) + 1),
            placed = placed - item
        )
    }
}

class DefaultJournalRepository(private val store: AppStateStore) : JournalRepository {

    override val entries: Flow<List<JournalEntry>> =
        store.state.map { it.journal }.distinctUntilChanged()

    override suspend fun add(entry: JournalEntry) = store.update { s ->
        val nextPage = (s.journal.maxOfOrNull { it.pageNumber } ?: 0) + 1
        val saved = entry.copy(
            id = UUID.randomUUID().toString(),
            createdAt = System.currentTimeMillis(),
            pageNumber = nextPage
        )
        s.copy(journal = listOf(saved) + s.journal)
    }
}

class DefaultQuestRepository(
    private val store: AppStateStore,
    private val today: () -> String = ::currentDay
) : QuestRepository {

    // Checks the date regularly, so the list also resets if the app is open at midnight.
    private val day: Flow<String> = flow {
        while (true) {
            emit(today())
            delay(DAY_CHECK_MS)
        }
    }.distinctUntilChanged()

    override val quests: Flow<List<Quest>> =
        combine(store.state, day) { state, day ->
            state.withQuestsFor(day).quests.filter { it.id !in SeedData.hiddenQuests }
        }.distinctUntilChanged()

    override suspend fun complete(questId: String): Boolean =
        store.transact { saved ->
            val s = saved.withQuestsFor(today())
            val quest = s.quests.firstOrNull { it.id == questId }
            if (quest == null || quest.status == QuestStatus.COMPLETED) {
                s to false
            } else {
                s.copy(
                    coins = s.coins + quest.rewardCoins,
                    quests = s.quests.map {
                        if (it.id == questId) it.copy(status = QuestStatus.COMPLETED, progressText = "100%") else it
                    }
                ) to true
            }
        }

    private companion object {
        const val DAY_CHECK_MS = 10_000L
    }
}

private fun AppState.withQuestsFor(day: String): AppState =
    if (questDay == day) this else copy(quests = SeedData.quests, questDay = day)

/** Today in the phone's time zone. */
private fun currentDay(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
