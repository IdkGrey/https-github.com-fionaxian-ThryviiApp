package com.thryvii.app.data.repository

import com.thryvii.app.data.GardenCell
import com.thryvii.app.data.model.JournalEntry
import com.thryvii.app.data.model.PlacedItem
import com.thryvii.app.data.model.Profile
import com.thryvii.app.data.model.PurchaseResult
import com.thryvii.app.data.model.Quest
import com.thryvii.app.data.model.WaterResult
import kotlinx.coroutines.flow.Flow

/** Who is signed in and how far through onboarding they are. */
data class SessionState(val loaded: Boolean, val profile: Profile?)

/** Outcome of a sign-up or login attempt. [Failure.message] is ready to show to the user. */
sealed interface AuthResult {
    data class Success(val profile: Profile) : AuthResult
    data class Failure(val message: String) : AuthResult
}

interface SessionRepository {
    val session: Flow<SessionState>

    /** Creates an account and signs it in. */
    suspend fun signUp(email: String, password: String): AuthResult

    suspend fun signIn(email: String, password: String): AuthResult

    suspend fun saveGarden(gardenName: String, username: String, trackLocation: Boolean)
    suspend fun saveStarterSeed(seed: String)

    /** Saves the avatar and marks onboarding as finished. */
    suspend fun saveAvatar(hairstyleIndex: Int, colorIndex: Int)

    suspend fun signOut()

    /**
     * Emails a link for choosing a new password. Returns a message to show if it failed, or null
     * if it worked. Also null for an unknown email, so nobody can test which emails have accounts.
     */
    suspend fun resetPassword(email: String): String?

    /**
     * Permanently deletes the account and everything saved in it, then signs out. Returns a
     * message to show if it failed, or null if it worked.
     */
    suspend fun deleteAccount(password: String): String?
}

interface WalletRepository {
    val coins: Flow<Int>
    suspend fun add(amount: Int)
}

interface GardenRepository {
    /** Item key (e.g. "plant_rose") to how many the player owns. */
    val inventory: Flow<Map<String, Int>>
    val placed: Flow<List<PlacedItem>>

    /** Ids of the plants that can be watered today. */
    val thirsty: Flow<Set<Long>>

    /**
     * Buys a shop item or mystery bag by catalog key. Debits the wallet and adds to the
     * inventory in one atomic step, so a failed purchase never costs coins or gives an item.
     */
    suspend fun purchase(catalogKey: String): PurchaseResult

    /**
     * Moves one owned item from the inventory into the garden. Returns the new item's id, or
     * null if none are owned or the garden is full.
     */
    suspend fun place(itemKey: String): Long?

    /** Moves a placed item to another square. False if that square is taken or not allowed. */
    suspend fun move(placedId: Long, cell: GardenCell): Boolean

    /** Takes an item out of the garden and puts it back in the inventory. */
    suspend fun remove(placedId: Long)

    /** Waters a plant, once a day at most. Pays coins when it reaches full size. */
    suspend fun water(placedId: Long): WaterResult
}

interface JournalRepository {
    /** Newest first. */
    val entries: Flow<List<JournalEntry>>

    /** Adds the entry on top and assigns its id, time and page number. */
    suspend fun add(entry: JournalEntry)

    /** Saves changes to an entry. It keeps its id, time and place in the journal. */
    suspend fun update(entry: JournalEntry)

    /** Deletes the entry for good. Later pages move down by one. */
    suspend fun delete(entryId: String)
}

/** Quests start over at midnight, so each one can pay its reward once a day. */
interface QuestRepository {
    val quests: Flow<List<Quest>>

    /** Marks the quest complete and pays its coin reward. False if unknown or already done today. */
    suspend fun complete(questId: String): Boolean
}
