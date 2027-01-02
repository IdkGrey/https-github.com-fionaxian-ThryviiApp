package com.thryvii.app.ui.viewmodel

import android.util.Patterns
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.thryvii.app.ThryviiApplication
import com.thryvii.app.data.Catalog
import com.thryvii.app.data.GardenCell
import com.thryvii.app.data.model.CatalogItem
import com.thryvii.app.data.model.JournalEntry
import com.thryvii.app.data.model.PlacedItem
import com.thryvii.app.data.model.Profile
import com.thryvii.app.data.model.PurchaseResult
import com.thryvii.app.data.model.Quest
import com.thryvii.app.data.model.WaterResult
import com.thryvii.app.data.repository.AuthResult
import com.thryvii.app.data.repository.GardenRepository
import com.thryvii.app.data.repository.JournalRepository
import com.thryvii.app.data.repository.QuestRepository
import com.thryvii.app.data.repository.SessionRepository
import com.thryvii.app.data.repository.SessionState
import com.thryvii.app.data.repository.WalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * What the account screens show while Firebase is checking, or after it says no. [message] is good
 * news, such as "check your email".
 */
data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val message: String? = null
)

/** Sign-in / onboarding. Shared by the whole nav graph (created once in ThryviiNavHost). */
class SessionViewModel(private val repo: SessionRepository) : ViewModel() {

    val session: StateFlow<SessionState> =
        repo.session.stateIn(viewModelScope, SharingStarted.Eagerly, SessionState(false, null))

    // The email typed on the first sign-up screen, held until SIGN UP on the password screen.
    private var pendingEmail = ""

    private val mutableAuthUi = MutableStateFlow(AuthUiState())
    val authUi: StateFlow<AuthUiState> = mutableAuthUi.asStateFlow()

    /** Called when an account screen opens, so an old error doesn't follow the user. */
    fun clearAuthError() {
        mutableAuthUi.value = mutableAuthUi.value.copy(error = null, message = null)
    }

    /** Keeps the email for the password screen. Returns false (and shows why) if it isn't valid. */
    fun onEmailEntered(email: String): Boolean {
        if (!isValidEmail(email)) return showError(INVALID_EMAIL)
        pendingEmail = email.trim()
        clearAuthError()
        return true
    }

    fun signUp(password: String, confirmPassword: String, onSuccess: (Profile) -> Unit) {
        when {
            password.length < MIN_PASSWORD_LENGTH ->
                showError("Use at least $MIN_PASSWORD_LENGTH characters for your password.")
            password != confirmPassword -> showError("The passwords don't match.")
            else -> authenticate(onSuccess) { repo.signUp(pendingEmail, password) }
        }
    }

    fun signIn(email: String, password: String, onSuccess: (Profile) -> Unit) {
        when {
            !isValidEmail(email) -> showError(INVALID_EMAIL)
            password.isEmpty() -> showError("Please enter your password.")
            else -> authenticate(onSuccess) { repo.signIn(email, password) }
        }
    }

    fun resetPassword(email: String) {
        if (mutableAuthUi.value.isLoading) return
        if (!isValidEmail(email)) {
            showError("Enter your email above, then tap \"Forgot password?\" again.")
            return
        }
        mutableAuthUi.value = AuthUiState(message = "Sending the email...")
        viewModelScope.launch {
            val error = repo.resetPassword(email)
            mutableAuthUi.value = if (error == null) {
                AuthUiState(
                    message = "If that email has an account, a reset link is on its way. " +
                        "Check your spam folder too."
                )
            } else {
                AuthUiState(error = error)
            }
        }
    }

    fun deleteAccount(password: String, onSuccess: () -> Unit) {
        if (mutableAuthUi.value.isLoading) return
        if (password.isEmpty()) {
            showError("Please enter your password.")
            return
        }
        mutableAuthUi.value = AuthUiState(isLoading = true)
        viewModelScope.launch {
            val error = repo.deleteAccount(password)
            mutableAuthUi.value = AuthUiState(error = error)
            if (error == null) onSuccess()
        }
    }

    private fun authenticate(onSuccess: (Profile) -> Unit, call: suspend () -> AuthResult) {
        if (mutableAuthUi.value.isLoading) return
        mutableAuthUi.value = AuthUiState(isLoading = true)
        viewModelScope.launch {
            when (val result = call()) {
                is AuthResult.Success -> {
                    mutableAuthUi.value = AuthUiState()
                    onSuccess(result.profile)
                }
                is AuthResult.Failure -> mutableAuthUi.value = AuthUiState(error = result.message)
            }
        }
    }

    private fun showError(message: String): Boolean {
        mutableAuthUi.value = AuthUiState(error = message)
        return false
    }

    private fun isValidEmail(email: String) = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

    fun saveGarden(gardenName: String, username: String, trackLocation: Boolean) {
        viewModelScope.launch { repo.saveGarden(gardenName, username, trackLocation) }
    }

    fun saveStarterSeed(seed: String) {
        viewModelScope.launch { repo.saveStarterSeed(seed) }
    }

    fun saveAvatar(hairstyleIndex: Int, colorIndex: Int) {
        viewModelScope.launch { repo.saveAvatar(hairstyleIndex, colorIndex) }
    }

    fun signOut() {
        viewModelScope.launch { repo.signOut() }
    }

    private companion object {
        const val MIN_PASSWORD_LENGTH = 6 // Firebase's own minimum
        const val INVALID_EMAIL = "Please enter a valid email address."
    }
}

/** An inventory entry joined with its catalog details, for the Add Plant / Add Decoration lists. */
data class OwnedItem(val item: CatalogItem, val owned: Int)

class GardenViewModel(private val garden: GardenRepository) : ViewModel() {

    val ownedPlants: StateFlow<List<OwnedItem>> = ownedOf(Catalog.plants)
    val ownedDecorations: StateFlow<List<OwnedItem>> = ownedOf(Catalog.decorations)

    val placed: StateFlow<List<PlacedItem>> =
        garden.placed.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Ids of the plants that can be watered today. */
    val thirsty: StateFlow<Set<Long>> =
        garden.thirsty.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private fun ownedOf(catalog: List<CatalogItem>): StateFlow<List<OwnedItem>> =
        garden.inventory
            .map { inventory ->
                catalog.mapNotNull { item ->
                    val count = inventory[item.key] ?: 0
                    if (count > 0) OwnedItem(item, count) else null
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** [onResult] gets the new item's id, or null if there was no room for it. */
    fun place(itemKey: String, onResult: (Long?) -> Unit) {
        viewModelScope.launch { onResult(garden.place(itemKey)) }
    }

    fun move(placedId: Long, cell: GardenCell) {
        viewModelScope.launch { garden.move(placedId, cell) }
    }

    fun remove(placedId: Long) {
        viewModelScope.launch { garden.remove(placedId) }
    }

    /** [onMessage] gets a short text about what happened, to show to the player. */
    fun water(placedId: Long, onMessage: (String) -> Unit) {
        viewModelScope.launch {
            when (val result = garden.water(placedId)) {
                is WaterResult.Watered -> {
                    val days = if (result.daysLeft == 1) "1 more day" else "${result.daysLeft} more days"
                    onMessage("Watered! $days of water to go")
                }
                is WaterResult.FullyGrown -> onMessage("Fully grown! +${result.rewardCoins} coins")
                WaterResult.AlreadyWatered -> onMessage("Already watered today. Come back tomorrow!")
                WaterResult.NotGrowing -> Unit
            }
        }
    }
}

class ShopViewModel(
    private val garden: GardenRepository,
    wallet: WalletRepository
) : ViewModel() {

    val coins: StateFlow<Int> =
        wallet.coins.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val mutableMessage = MutableStateFlow<String?>(null)

    /** Result of the latest purchase attempt, shown once and then cleared by [dismissMessage]. */
    val message: StateFlow<String?> = mutableMessage.asStateFlow()

    fun buy(catalogKey: String) {
        viewModelScope.launch {
            mutableMessage.value = when (val result = garden.purchase(catalogKey)) {
                is PurchaseResult.Success ->
                    "You got ${result.received.label}! (-${result.price} coins)"
                PurchaseResult.NotEnoughCoins -> "Not enough coins yet"
                PurchaseResult.UnknownItem -> "That item isn't available"
            }
        }
    }

    fun dismissMessage() {
        mutableMessage.value = null
    }
}

class JournalViewModel(private val repo: JournalRepository) : ViewModel() {

    val entries: StateFlow<List<JournalEntry>> =
        repo.entries.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun save(entry: JournalEntry) {
        viewModelScope.launch { repo.add(entry) }
    }

    fun update(entry: JournalEntry) {
        viewModelScope.launch { repo.update(entry) }
    }

    fun delete(entryId: String) {
        viewModelScope.launch { repo.delete(entryId) }
    }
}

class QuestsViewModel(private val repo: QuestRepository) : ViewModel() {

    val quests: StateFlow<List<Quest>> =
        repo.quests.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun complete(questId: String) {
        viewModelScope.launch { repo.complete(questId) }
    }
}

/** Builds the ViewModels above, handing each the repositories it needs from the AppContainer. */
class ThryviiViewModelFactory(private val app: ThryviiApplication) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val c = app.container
        val viewModel: ViewModel = when {
            modelClass.isAssignableFrom(SessionViewModel::class.java) -> SessionViewModel(c.session)
            modelClass.isAssignableFrom(GardenViewModel::class.java) -> GardenViewModel(c.garden)
            modelClass.isAssignableFrom(ShopViewModel::class.java) -> ShopViewModel(c.garden, c.wallet)
            modelClass.isAssignableFrom(JournalViewModel::class.java) -> JournalViewModel(c.journal)
            modelClass.isAssignableFrom(QuestsViewModel::class.java) -> QuestsViewModel(c.quests)
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
        return viewModel as T
    }
}

@Composable
fun rememberViewModelFactory(): ViewModelProvider.Factory {
    val app = LocalContext.current.applicationContext as ThryviiApplication
    return androidx.compose.runtime.remember(app) { ThryviiViewModelFactory(app) }
}
