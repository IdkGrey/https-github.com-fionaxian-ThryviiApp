package com.thryvii.app.di

import android.content.Context
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.thryvii.app.AppConfig
import com.thryvii.app.data.repository.DefaultGardenRepository
import com.thryvii.app.data.repository.DefaultJournalRepository
import com.thryvii.app.data.repository.DefaultQuestRepository
import com.thryvii.app.data.repository.DefaultSessionRepository
import com.thryvii.app.data.repository.DefaultWalletRepository
import com.thryvii.app.data.repository.FirebaseSessionRepository
import com.thryvii.app.data.repository.GardenRepository
import com.thryvii.app.data.repository.JournalRepository
import com.thryvii.app.data.repository.QuestRepository
import com.thryvii.app.data.repository.SessionRepository
import com.thryvii.app.data.repository.WalletRepository
import com.thryvii.app.data.repository.currentUserFlow
import com.thryvii.app.data.state.AppState
import com.thryvii.app.data.state.AppStateSerializer
import com.thryvii.app.data.state.AppStateStore
import com.thryvii.app.data.state.DataStoreStateStore
import com.thryvii.app.data.state.FirestoreStateStore
import com.thryvii.app.data.state.InMemoryStateStore
import com.thryvii.app.data.state.update
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.map

/**
 * Builds the repositories once for the whole process. This is the single place that decides
 * where data lives: in Firebase, or on the phone if [AppConfig.USE_FIREBASE] is false.
 *
 * Without Firebase, set [persistToDisk] to false to keep everything in memory only (data is then
 * lost when the app is closed), which is handy for demos and tests.
 */
class AppContainer(
    context: Context,
    persistToDisk: Boolean = true,
    useFirebase: Boolean = AppConfig.USE_FIREBASE
) {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val phoneStore: AppStateStore =
        if (persistToDisk) {
            DataStoreStateStore(
                dataStore = DataStoreFactory.create(
                    serializer = AppStateSerializer,
                    corruptionHandler = ReplaceFileCorruptionHandler { AppState() },
                    scope = appScope,
                    produceFile = { context.dataStoreFile("thryvii_state.json") }
                ),
                scope = appScope
            )
        } else {
            InMemoryStateStore()
        }

    private val store: AppStateStore =
        if (useFirebase) {
            FirestoreStateStore(
                userId = FirebaseAuth.getInstance().currentUserFlow().map { it?.uid },
                db = FirebaseFirestore.getInstance(),
                phoneStore = phoneStore,
                scope = appScope
            )
        } else {
            phoneStore
        }

    val session: SessionRepository =
        if (useFirebase) {
            FirebaseSessionRepository(
                onAccountDeleted = { uid ->
                    // Also remove the copy from before cloud saving, if it belonged to them.
                    phoneStore.update { if (it.importedTo == uid) AppState(importedTo = uid) else it }
                }
            )
        } else {
            DefaultSessionRepository(store)
        }
    val wallet: WalletRepository = DefaultWalletRepository(store)
    val garden: GardenRepository = DefaultGardenRepository(store)
    val journal: JournalRepository = DefaultJournalRepository(store)
    val quests: QuestRepository = DefaultQuestRepository(store)
}
