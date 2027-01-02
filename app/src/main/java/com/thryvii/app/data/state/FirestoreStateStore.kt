package com.thryvii.app.data.state

import android.util.Log
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import com.thryvii.app.data.model.JournalEntry
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps the signed-in player's coins, garden, quests and journal in Firestore. Each account has
 * its own data, and nothing is shown while signed out.
 *
 * Changes show up on this phone straight away. Without a connection, Firestore keeps them on the
 * phone and sends them later, even if the app is closed in between.
 *
 * [phoneStore] holds what was saved on the phone before cloud saving existed. The first account
 * to sign in gets a copy of it.
 */
class FirestoreStateStore(
    userId: Flow<String?>,
    private val db: FirebaseFirestore,
    private val phoneStore: AppStateStore,
    private val scope: CoroutineScope
) : AppStateStore {

    private val mutableState = MutableStateFlow(NOTHING)
    private val mutableLoaded = MutableStateFlow(false)
    override val state: StateFlow<AppState> = mutableState.asStateFlow()
    override val loaded: StateFlow<Boolean> = mutableLoaded.asStateFlow()

    // Everything below is only used while holding the mutex.
    private val mutex = Mutex()
    private var currentUser: String? = null
    private var hasStartedGame = false
    private var savedGame: Map<*, *>? = null
    private var savedEntries: List<JournalEntry>? = null

    /**
     * Entries added, edited or deleted (null) here that Firestore's list doesn't show yet, by id.
     * They are shown instead of the older version in the list.
     */
    private var changedEntries: Map<String, JournalEntry?> = emptyMap()

    /**
     * Marks the last change made here. Updates from Firestore are skipped until one includes it,
     * because an older one would briefly undo the change.
     */
    private var lastWrite: String? = null

    init {
        scope.launch {
            userId.distinctUntilChanged().collectLatest { uid ->
                mutex.withLock { reset(uid) }
                if (uid != null) {
                    coroutineScope {
                        launch { gameUpdates(uid).collect { onGameUpdate(uid, it) } }
                        launch { journalUpdates(uid).collect { onJournalUpdate(it) } }
                    }
                }
            }
        }
    }

    override suspend fun <T> transact(block: (AppState) -> Pair<AppState, T>): T {
        // Working from unloaded data could overwrite what is already saved.
        loaded.first { it }
        return mutex.withLock {
            val old = mutableState.value
            val (new, result) = block(old)
            currentUser?.let { uid ->
                save(uid, old, new)
                mutableState.value =
                    if (new.journal == old.journal) new else new.copy(journal = numbered(new.journal))
            }
            result
        }
    }

    private fun reset(uid: String?) {
        currentUser = uid
        hasStartedGame = false
        savedGame = null
        savedEntries = null
        changedEntries = emptyMap()
        lastWrite = null
        mutableLoaded.value = false
        mutableState.value = NOTHING
    }

    private fun save(uid: String, old: AppState, new: AppState) {
        val changes = gameChanges(old, new)
        if (changes.isNotEmpty()) writeGame(uid, changes)

        val oldVersions = old.journal.associate { it.id to it.updatedAt }
        new.journal.filter { oldVersions[it.id] != it.updatedAt }.forEach { writeEntry(uid, it) }
        (oldVersions.keys - new.journal.map { it.id }.toSet()).forEach { deleteEntry(uid, it) }
    }

    // Writes are not awaited: Firestore only finishes them once the server has answered, which
    // would hang while offline.
    private fun writeGame(uid: String, fields: Map<String, Any>) {
        val write = UUID.randomUUID().toString()
        lastWrite = write
        userDoc(uid)
            .set(mapOf("game" to fields + ("lastWrite" to write)), SetOptions.merge())
            .addOnFailureListener { e ->
                Log.e(TAG, "Could not save the garden", e)
                scope.launch { mutex.withLock { undoWrite(write) } }
            }
    }

    private fun writeEntry(uid: String, entry: JournalEntry) {
        changedEntries = changedEntries + (entry.id to entry)
        userDoc(uid).collection("journal").document(entry.id).set(entry.toFields())
            .addOnFailureListener { e -> Log.e(TAG, "Could not save a journal entry", e) }
    }

    private fun deleteEntry(uid: String, id: String) {
        changedEntries = changedEntries + (id to null)
        userDoc(uid).collection("journal").document(id).delete()
            .addOnFailureListener { e ->
                Log.e(TAG, "Could not delete a journal entry", e)
                // It still exists, so show it again.
                scope.launch {
                    mutex.withLock {
                        if (currentUser == uid) {
                            changedEntries = changedEntries - id
                            showSaved()
                        }
                    }
                }
            }
    }

    /** The server refused a change, so go back to what is saved. */
    private fun undoWrite(write: String) {
        if (lastWrite != write) return
        lastWrite = null
        showSaved()
    }

    private suspend fun onGameUpdate(uid: String, update: GameUpdate) = mutex.withLock {
        val game = update.game
        when {
            game != null -> {
                hasStartedGame = true
                savedGame = game
                if (lastWrite == null || game["lastWrite"] == lastWrite) {
                    lastWrite = null
                    showSaved()
                }
            }
            // Only the server can tell that an account really has no data yet. If there was data
            // before, the account is being deleted and must not be set up again.
            !update.isFromCache && !hasStartedGame -> {
                hasStartedGame = true
                startGame(uid)
            }
        }
    }

    private suspend fun onJournalUpdate(entries: List<JournalEntry>) = mutex.withLock {
        val versions = entries.associate { it.id to it.updatedAt }
        savedEntries = entries
        // Keep the changes this list doesn't include yet.
        changedEntries = changedEntries.filter { (id, entry) -> versions[id] != entry?.updatedAt }
        showSaved()
    }

    private fun showSaved() {
        val entries = savedEntries ?: return
        val game = savedGame ?: return
        val current = mutableState.value
        // While a change is on its way, keep showing it and only refresh the journal.
        val withGame = if (lastWrite == null) current.withGame(game) else current
        val unchanged = entries.filter { it.id !in changedEntries }
        mutableState.value =
            withGame.copy(journal = numbered(unchanged + changedEntries.values.filterNotNull()))
        mutableLoaded.value = true
    }

    /** Sets up an account, with this phone's earlier data if no other account has taken it. */
    private suspend fun startGame(uid: String) {
        phoneStore.loaded.first { it }
        val onPhone = phoneStore.state.value
        val start = if (onPhone.importedTo == null) onPhone else AppState()

        // Ids and page numbers may have changed since, so leave them out of the comparison.
        val samples = SeedData.journal.map { it.copy(pageNumber = 0) }
        start.journal
            .filter { it.copy(id = "", pageNumber = 0) !in samples }
            .reversed()
            .forEachIndexed { index, entry ->
                // Older entries have no id or time. Small numbers keep them in order, first.
                val complete = entry.copy(
                    id = entry.id.ifEmpty { UUID.randomUUID().toString() },
                    createdAt = if (entry.createdAt == 0L) index + 1L else entry.createdAt
                )
                if (complete.isTooLarge()) {
                    Log.w(TAG, "A journal entry is too large to copy to the cloud")
                } else {
                    writeEntry(uid, complete)
                }
            }
        writeGame(uid, start.toGameFields())
        if (onPhone.importedTo == null) phoneStore.update { it.copy(importedTo = uid) }
    }

    /** Newest first, with page 1 as the oldest. */
    private fun numbered(entries: List<JournalEntry>): List<JournalEntry> =
        entries.sortedWith(compareBy({ it.createdAt }, { it.id }))
            .mapIndexed { index, entry -> entry.copy(pageNumber = index + 1) }
            .reversed()

    private class GameUpdate(val game: Map<*, *>?, val isFromCache: Boolean)

    private fun gameUpdates(uid: String): Flow<GameUpdate> = callbackFlow {
        val registration = userDoc(uid)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) Log.e(TAG, "Could not read the garden", error)
                if (snapshot != null) {
                    trySend(GameUpdate(snapshot.get("game") as? Map<*, *>, snapshot.metadata.isFromCache))
                }
            }
        awaitClose { registration.remove() }
    }

    private fun journalUpdates(uid: String): Flow<List<JournalEntry>> = callbackFlow {
        val registration = userDoc(uid).collection("journal")
            .addSnapshotListener { snapshot, error ->
                if (error != null) Log.e(TAG, "Could not read the journal", error)
                if (snapshot != null) {
                    trySend(snapshot.documents.map { journalEntry(it.id, it.data.orEmpty()) })
                }
            }
        awaitClose { registration.remove() }
    }

    private fun userDoc(uid: String): DocumentReference = db.collection("users").document(uid)

    private companion object {
        const val TAG = "FirestoreState"

        /** Shown while signed out and until the account's data has loaded. */
        val NOTHING = AppState(coins = 0, inventory = emptyMap(), journal = emptyList())
    }
}
