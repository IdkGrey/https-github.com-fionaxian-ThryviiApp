package com.thryvii.app.data.repository

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.thryvii.app.data.model.Profile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Real accounts. Firebase Authentication checks the email and password, and the player's
 * profile is stored in Firestore at users/{uid}. Passwords are never saved by the app.
 *
 * [onAccountDeleted] gets the user id, to clear anything else kept about that account.
 */
class FirebaseSessionRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val onAccountDeleted: suspend (uid: String) -> Unit = {}
) : SessionRepository {

    // Firebase remembers the signed-in user between launches, so this starts with them.
    // It never emits loaded = false: the UI starts from that value until the first emission.
    @OptIn(ExperimentalCoroutinesApi::class)
    override val session: Flow<SessionState> =
        auth.currentUserFlow()
            .flatMapLatest { user ->
                if (user == null) flowOf<Profile?>(null) else profileOf(user)
            }
            .map { profile -> SessionState(loaded = true, profile = profile) }
            .distinctUntilChanged()

    override suspend fun signUp(email: String, password: String): AuthResult = authenticate(
        firebaseCall = { auth.createUserWithEmailAndPassword(email.trim(), password).await().user },
        profileError = "Your account was created, but we couldn't set up your garden. Try logging in."
    )

    override suspend fun signIn(email: String, password: String): AuthResult = authenticate(
        firebaseCall = { auth.signInWithEmailAndPassword(email.trim(), password).await().user },
        profileError = "We couldn't load your garden. Check your connection and try again."
    )

    override suspend fun saveGarden(gardenName: String, username: String, trackLocation: Boolean) =
        saveFields(
            "gardenName" to gardenName.trim(),
            "username" to username.trim(),
            "trackLocation" to trackLocation
        )

    override suspend fun saveStarterSeed(seed: String) = saveFields("starterSeed" to seed)

    override suspend fun saveAvatar(hairstyleIndex: Int, colorIndex: Int) =
        saveFields(
            "hairstyleIndex" to hairstyleIndex,
            "colorIndex" to colorIndex,
            "onboardingComplete" to true
        )

    override suspend fun signOut() = auth.signOut()

    override suspend fun resetPassword(email: String): String? =
        try {
            auth.sendPasswordResetEmail(email.trim()).await()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidUserException) {
            null
        } catch (e: Exception) {
            Log.w(TAG, "Could not send the password email", e)
            messageFor(e)
        }

    override suspend fun deleteAccount(password: String): String? {
        val user = auth.currentUser ?: return GENERIC_ERROR
        val email = user.email ?: return GENERIC_ERROR
        try {
            // Firebase only deletes an account soon after the password was entered.
            user.reauthenticate(EmailAuthProvider.getCredential(email, password)).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            return "That password isn't right."
        } catch (e: Exception) {
            Log.w(TAG, "Could not confirm the password", e)
            return messageFor(e)
        }

        return try {
            val isDone = withTimeoutOrNull(DELETE_TIMEOUT_MS) {
                // The data goes first, because nobody can reach it once the account is gone.
                deleteSavedData(user.uid)
                user.delete().await()
                true
            }
            if (isDone == true) {
                onAccountDeleted(user.uid)
                null
            } else {
                DELETE_UNFINISHED
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Could not delete the account", e)
            DELETE_UNFINISHED
        }
    }

    private suspend fun deleteSavedData(uid: String) {
        // Deleting a document doesn't delete the collections inside it, so do the journal first.
        // Ask the server, because this phone may not have every entry.
        val entries = userDoc(uid).collection("journal").get(Source.SERVER).await().documents
        entries.map { it.reference.delete() }.forEach { it.await() }
        userDoc(uid).delete().await()
    }

    private suspend fun authenticate(
        firebaseCall: suspend () -> FirebaseUser?,
        profileError: String
    ): AuthResult {
        val user = try {
            firebaseCall()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Sign-up or login failed", e)
            return AuthResult.Failure(messageFor(e))
        } ?: return AuthResult.Failure(GENERIC_ERROR)

        return try {
            AuthResult.Success(loadOrCreateProfile(user))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // PERMISSION_DENIED here means the Firestore security rules are not published.
            Log.e(TAG, "Signed in, but the profile could not be read or created", e)
            auth.signOut()
            AuthResult.Failure(profileError)
        }
    }

    private suspend fun loadOrCreateProfile(user: FirebaseUser): Profile {
        val doc = userDoc(user.uid)
        val saved = doc.get().await()
        if (saved.exists()) return saved.toProfile(user)

        val profile = Profile(email = user.email.orEmpty())
        // If the connection drops, Firestore keeps the write and sends it later, so don't wait
        // forever for the server to confirm.
        withTimeoutOrNull(SAVE_TIMEOUT_MS) { doc.set(profile.toFields(), SetOptions.merge()).await() }
        return profile
    }

    // Not awaited on purpose: Firestore applies the change on the phone straight away and syncs
    // it when there is a connection. Awaiting would hang while offline.
    private fun saveFields(vararg fields: Pair<String, Any>) {
        val uid = auth.currentUser?.uid ?: return
        userDoc(uid).set(mapOf(*fields), SetOptions.merge())
            .addOnFailureListener { e -> Log.e(TAG, "Could not save the profile", e) }
    }

    private fun profileOf(user: FirebaseUser): Flow<Profile?> = callbackFlow {
        val registration = userDoc(user.uid).addSnapshotListener { snapshot, error ->
            if (error != null) Log.e(TAG, "Could not read the profile", error)
            // On an error, null sends the player to the Welcome screen instead of a blank one.
            trySend(snapshot?.toProfile(user))
        }
        awaitClose { registration.remove() }
    }

    private fun userDoc(uid: String): DocumentReference = db.collection("users").document(uid)

    private fun messageFor(e: Exception): String = when (e) {
        // Must come before InvalidCredentials, which it extends.
        is FirebaseAuthWeakPasswordException -> "Please choose a stronger password."
        is FirebaseAuthUserCollisionException -> "That email already has an account. Try logging in."
        is FirebaseAuthInvalidCredentialsException ->
            if (e.errorCode == "ERROR_INVALID_EMAIL") "That email address doesn't look right."
            else WRONG_LOGIN
        is FirebaseAuthInvalidUserException ->
            if (e.errorCode == "ERROR_USER_DISABLED") "This account has been turned off."
            else WRONG_LOGIN
        is FirebaseNetworkException -> "No internet connection. Please try again."
        is FirebaseTooManyRequestsException -> "Too many tries. Please wait a few minutes."
        is FirebaseAuthException ->
            if (e.errorCode == "ERROR_OPERATION_NOT_ALLOWED") "Email sign-in isn't turned on in Firebase."
            else GENERIC_ERROR
        else -> GENERIC_ERROR
    }

    private companion object {
        const val TAG = "FirebaseSession"
        const val SAVE_TIMEOUT_MS = 10_000L
        const val DELETE_TIMEOUT_MS = 60_000L
        const val DELETE_UNFINISHED =
            "We couldn't finish deleting your account. Check your connection and try again."
        const val WRONG_LOGIN = "Wrong email or password."
        const val GENERIC_ERROR = "Something went wrong. Please try again."
    }
}

/** The signed-in user, and every change to it. Null while signed out. */
internal fun FirebaseAuth.currentUserFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private fun Profile.toFields(): Map<String, Any> = mapOf(
    "email" to email,
    "username" to username,
    "gardenName" to gardenName,
    "trackLocation" to trackLocation,
    "starterSeed" to starterSeed,
    "hairstyleIndex" to hairstyleIndex,
    "colorIndex" to colorIndex,
    "onboardingComplete" to onboardingComplete
)

/** Missing fields fall back to the defaults in [Profile]. */
private fun DocumentSnapshot.toProfile(user: FirebaseUser): Profile {
    val defaults = Profile()
    return Profile(
        email = getString("email") ?: user.email.orEmpty(),
        username = getString("username") ?: defaults.username,
        gardenName = getString("gardenName") ?: defaults.gardenName,
        trackLocation = getBoolean("trackLocation") ?: defaults.trackLocation,
        starterSeed = getString("starterSeed") ?: defaults.starterSeed,
        hairstyleIndex = getLong("hairstyleIndex")?.toInt() ?: defaults.hairstyleIndex,
        colorIndex = getLong("colorIndex")?.toInt() ?: defaults.colorIndex,
        onboardingComplete = getBoolean("onboardingComplete") ?: defaults.onboardingComplete
    )
}
