package com.perman.polyclinicapp.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.perman.polyclinicapp.domain.model.UserProfile
import com.perman.polyclinicapp.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val currentUser: UserProfile? = null,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        if (authRepository.currentUserId != null) {
            observeSession()
        }
    }

    private fun observeSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.observeCurrentUserProfile().collect { profile ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentUser = profile
                    )
                }
            }
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Заполните email и пароль") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.login(email, password)
                .onSuccess { profile ->
                    _uiState.update { it.copy(isLoading = false, currentUser = profile) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Ошибка авторизации"
                        )
                    }
                }
        }
    }

    fun registerPatient(email: String, password: String, fullName: String, phone: String?) {
        when {
            fullName.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "Укажите ваше ФИО") }
                return
            }
            email.isBlank() -> {
                _uiState.update { it.copy(errorMessage = "Укажите корректный email") }
                return
            }
            password.length < 6 -> {
                _uiState.update { it.copy(errorMessage = "Пароль должен содержать минимум 6 символов") }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.registerPatient(email, password, fullName, phone)
                .onSuccess { profile ->
                    _uiState.update { it.copy(isLoading = false, currentUser = profile) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Ошибка регистрации"
                        )
                    }
                }
        }
    }

    fun updateProfile(fullName: String, phone: String?) {
        viewModelScope.launch {
            authRepository.updateProfile(fullName, phone)
            _uiState.update { state ->
                state.copy(
                    currentUser = state.currentUser?.copy(fullName = fullName, phone = phone)
                )
            }
        }
    }

    fun updateFcmToken(token: String) {
        viewModelScope.launch {
            authRepository.updateFcmToken(token)
        }
    }

    fun logout() {
        authRepository.logout()
        _uiState.value = AuthUiState()
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}