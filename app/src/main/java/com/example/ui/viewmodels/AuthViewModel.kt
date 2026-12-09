package com.example.ui.viewmodels

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.auth.UserProfile
import com.example.data.auth.UserProfileRepository
import com.example.data.auth.UserProfileSyncOutcome
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.authStateFlow
import com.example.data.auth.mapFirestoreExceptionToBangla
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.auth.signOutUser
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Success(val profile: UserProfile?) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

data class AuthSessionUiState(
    val currentUser: FirebaseUser? = null,
    val isSigningIn: Boolean = false,
    val isSigningOut: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class AuthSessionViewModel(
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()
) : ViewModel() {

    private val _currentUser = MutableStateFlow(auth?.currentUser)
    private val _isSigningIn = MutableStateFlow(false)
    private val _isSigningOut = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _infoMessage = MutableStateFlow<String?>(null)

    private var hasAttemptedStartupAutoSignIn = false

    val sessionState: StateFlow<AuthSessionUiState> = kotlinx.coroutines.flow.combine(
        _currentUser,
        _isSigningIn,
        _isSigningOut,
        _errorMessage,
        _infoMessage
    ) { user, signingIn, signingOut, err, info ->
        AuthSessionUiState(
            currentUser = user,
            isSigningIn = signingIn,
            isSigningOut = signingOut,
            errorMessage = err,
            infoMessage = info
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AuthSessionUiState(currentUser = auth?.currentUser)
    )

    init {
        if (auth != null) {
            viewModelScope.launch {
                auth.authStateFlow().collect { user ->
                    _currentUser.value = user
                    if (user != null) {
                        _errorMessage.value = null
                    }
                }
            }
        }
    }

    fun tryStartupAutoSignIn(context: Context) {
        if (hasAttemptedStartupAutoSignIn) return
        hasAttemptedStartupAutoSignIn = true
        val firebaseAuth = auth ?: return
        if (firebaseAuth.currentUser != null) return

        val credentialManager = runCatching { CredentialManager.create(context) }.getOrNull() ?: return
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { user ->
                _currentUser.value = user
                _errorMessage.value = null
            },
            onUnauthenticated = {
                // Keep silent on clean startup when no cached Google credential exists
            },
            scope = viewModelScope,
            auth = firebaseAuth
        )
    }

    fun startGoogleSignIn(context: Context) {
        if (_isSigningIn.value || _isSigningOut.value) return
        _isSigningIn.value = true
        _errorMessage.value = null
        _infoMessage.value = null

        val credentialManager = try {
            CredentialManager.create(context)
        } catch (e: Exception) {
            _isSigningIn.value = false
            _errorMessage.value = e.localizedMessage ?: "Credential Manager শুরু করা যায়নি।"
            return
        }

        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { user ->
                _isSigningIn.value = false
                _currentUser.value = user
                _errorMessage.value = null
            },
            onAuthError = { message ->
                _isSigningIn.value = false
                _errorMessage.value = message
            },
            scope = viewModelScope,
            onAuthCancelled = {
                _isSigningIn.value = false
                _infoMessage.value = "সাইন ইন বাতিল করা হয়েছে। আপনি যেকোনো সময় আবার চেষ্টা করতে পারেন।"
            },
            auth = auth
        )
    }

    fun signOut(context: Context) {
        if (_isSigningOut.value) return
        _isSigningOut.value = true
        _errorMessage.value = null
        _infoMessage.value = null

        val credentialManager = runCatching { CredentialManager.create(context) }.getOrNull()
        if (credentialManager == null) {
            runCatching { auth?.signOut() }
            _currentUser.value = null
            _isSigningOut.value = false
            _infoMessage.value = "সফলভাবে সাইন আউট সম্পন্ন হয়েছে।"
            return
        }

        signOutUser(
            credentialManager = credentialManager,
            scope = viewModelScope,
            onSignOutComplete = {
                _currentUser.value = null
                _isSigningOut.value = false
                _infoMessage.value = "সফলভাবে সাইন আউট সম্পন্ন হয়েছে।"
            },
            auth = auth
        )
    }

    fun clearMessages() {
        _errorMessage.value = null
        _infoMessage.value = null
    }
}

/**
 * Instantiated ONLY inside `key(uid)` when an authenticated user session is active.
 * Automatically creates /users/{uid} for new users or updates lastLoginAt for returning users
 * without duplicating accounts.
 */
class UserProfileViewModel(
    private val repository: UserProfileRepository,
    private val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<ProfileUiState> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, ProfileUiState> { profile -> ProfileUiState.Success(profile) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            emit(ProfileUiState.Error(mapFirestoreExceptionToBangla(rootError)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ProfileUiState.Loading
        )

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private var hasSyncedThisSession = false

    fun syncProfileIfNeeded(user: FirebaseUser, force: Boolean = false) {
        if (user.uid != currentUserId) return
        if (hasSyncedThisSession && !force) return
        hasSyncedThisSession = true

        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            val result = repository.syncUserProfileOnLogin(user)
            _isSyncing.value = false
            result.onSuccess { outcome ->
                _syncMessage.value = when (outcome) {
                    UserProfileSyncOutcome.CREATED_NEW_USER ->
                        "স্বাগতম! আপনার নতুন সাদি প্রোফাইল তৈরি হয়েছে।"
                    UserProfileSyncOutcome.EXISTING_USER_UPDATED ->
                        "আপনার Google প্রোফাইল সফলভাবে সংযুক্ত আছে।"
                }
            }.onFailure { error ->
                hasSyncedThisSession = false
                _syncError.value = mapFirestoreExceptionToBangla(error)
            }
        }
    }

    private companion object {
        const val TAG = "UserProfileVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
