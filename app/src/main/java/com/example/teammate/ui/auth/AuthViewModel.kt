package com.example.teammate.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.teammate.model.UserProfile
import com.example.teammate.state.TeamMateState
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null
)

class DuplicateStudentIdException(
    message: String = "This student ID is already registered"
) : Exception(message)

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        val cleanEmail = email.trim()
        val problem = when {
            !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> "Enter a valid email"
            password.isEmpty() -> "Enter your password"
            else -> null
        }
        if (problem != null) {
            _state.value = AuthUiState(error = problem)
            return
        }
        submit(onSuccess) { repository.login(cleanEmail, password) }
    }

    fun register(
        name: String,
        email: String,
        studentId: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        val cleanId = studentId.trim()
        val problem = when {
            cleanName.isEmpty() -> "Enter your full name"
            !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> "Enter a valid email"
            cleanId.isEmpty() -> "Enter your student ID"
            password.length < 6 -> "Password must be at least 6 characters"
            else -> null
        }
        if (problem != null) {
            _state.value = AuthUiState(error = problem)
            return
        }
        submit(onSuccess) { repository.register(cleanName, cleanEmail, cleanId, password) }
    }

    private fun submit(onSuccess: () -> Unit, action: suspend () -> UserProfile) {
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.value = AuthUiState(isLoading = true)
            try {
                val profile = action()
                TeamMateState.currentUser.value = profile
                TeamMateState.startFirestoreSync()
                _state.value = AuthUiState()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = AuthUiState(error = friendlyMessage(e))
            }
        }
    }

    // الترتيب مهم: WeakPassword لازم قبل InvalidCredentials
    private fun friendlyMessage(e: Exception): String = when (e) {
        is DuplicateStudentIdException -> e.message ?: "This student ID is already registered"
        is FirebaseAuthWeakPasswordException -> "Password is too weak (min 6 characters)"
        is FirebaseAuthUserCollisionException -> "This email is already registered"
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password"
        is FirebaseNetworkException -> "No internet connection"
        else -> e.localizedMessage ?: "Something went wrong"
    }
}