package com.example.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthService
import com.example.auth.OtpVerificationOutcome
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.util.PhoneValidation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AuthState {
    data object CheckingSession : AuthState
    data object Unauthenticated : AuthState
    data class AwaitingOtp(val phoneNumber: String) : AuthState
    data class SelectingRole(val phoneNumber: String) : AuthState
    data class Authenticated(val profile: UserProfile) : AuthState {
        val role: UserRole get() = profile.parsedRole
    }
}

data class AuthUiState(
    val authState: AuthState = AuthState.CheckingSession,
    val isDemoMode: Boolean = true,
    val phoneNumber: String = "",
    val otpCode: String = "",
    val selectedRole: UserRole = UserRole.MANAGER,
    val displayName: String = "",
    val shopName: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

class AuthViewModel(
    private val authService: AuthService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(isDemoMode = authService.isDemoMode)
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        restoreSession()
    }

    fun restoreSession() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    authState = AuthState.CheckingSession,
                    isDemoMode = authService.isDemoMode,
                    errorMessage = null,
                )
            }
            authService.restoreSession().fold(
                onSuccess = { profile ->
                    _uiState.update {
                        it.copy(
                            authState = if (profile != null) {
                                AuthState.Authenticated(profile)
                            } else {
                                AuthState.Unauthenticated
                            },
                            errorMessage = null,
                        )
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            authState = AuthState.Unauthenticated,
                            errorMessage = null,
                        )
                    }
                },
            )
        }
    }

    fun onPhoneNumberChanged(value: String) {
        val digits = PhoneValidation.digitsOnly(value).take(10)
        _uiState.update { it.copy(phoneNumber = digits, errorMessage = null) }
    }

    fun onOtpCodeChanged(value: String) {
        val digits = PhoneValidation.digitsOnly(value).take(6)
        _uiState.update { it.copy(otpCode = digits, errorMessage = null) }
    }

    fun onRoleSelected(role: UserRole) {
        _uiState.update { it.copy(selectedRole = role, errorMessage = null) }
    }

    fun onDisplayNameChanged(value: String) {
        _uiState.update { it.copy(displayName = value.take(60), errorMessage = null) }
    }

    fun onShopNameChanged(value: String) {
        _uiState.update { it.copy(shopName = value.take(80), errorMessage = null) }
    }

    fun requestOtp() {
        val digits = PhoneValidation.digitsOnly(_uiState.value.phoneNumber)
        if (!PhoneValidation.isValidTenDigitPhone(digits)) {
            _uiState.update {
                it.copy(errorMessage = "Enter a valid 10-digit mobile number.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authService.requestOtp(digits).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            authState = AuthState.AwaitingOtp(digits),
                            otpCode = "",
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to continue.",
                        )
                    }
                },
            )
        }
    }

    fun verifyOtp(
        skipRoleForHome: Boolean = false,
        defaultHomeWorkspace: String = "My Home",
    ) {
        val awaiting = _uiState.value.authState as? AuthState.AwaitingOtp ?: return
        val code = _uiState.value.otpCode
        if (!PhoneValidation.isValidOtp(code)) {
            _uiState.update {
                it.copy(errorMessage = "Enter the 6-digit verification code.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authService.verifyOtp(awaiting.phoneNumber, code).fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        is OtpVerificationOutcome.RoleSelectionRequired -> {
                            if (skipRoleForHome) {
                                authService.completeSignIn(
                                    phoneNumber = outcome.phoneNumber,
                                    role = UserRole.MANAGER,
                                    name = defaultHomeWorkspace,
                                    shop = defaultHomeWorkspace,
                                ).fold(
                                    onSuccess = { profile ->
                                        _uiState.update {
                                            it.copy(
                                                isLoading = false,
                                                authState = AuthState.Authenticated(profile),
                                                errorMessage = null,
                                            )
                                        }
                                    },
                                    onFailure = { error ->
                                        _uiState.update {
                                            it.copy(
                                                isLoading = false,
                                                errorMessage = error.message ?: "Could not save local session.",
                                            )
                                        }
                                    },
                                )
                            } else {
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        authState = AuthState.SelectingRole(outcome.phoneNumber),
                                        errorMessage = null,
                                    )
                                }
                            }
                        }
                        is OtpVerificationOutcome.SignedIn -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    authState = AuthState.Authenticated(outcome.profile),
                                    errorMessage = null,
                                )
                            }
                        }
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            otpCode = "",
                            errorMessage = error.message ?: "Invalid code.",
                        )
                    }
                },
            )
        }
    }

    fun completeRoleSelection() {
        val selecting = _uiState.value.authState as? AuthState.SelectingRole ?: return
        val current = _uiState.value

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authService.completeSignIn(
                phoneNumber = selecting.phoneNumber,
                role = current.selectedRole,
                name = current.displayName,
                shop = current.shopName,
            ).fold(
                onSuccess = { profile ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            authState = AuthState.Authenticated(profile),
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Could not save local session.",
                        )
                    }
                },
            )
        }
    }

    fun changePhoneNumber() {
        _uiState.update {
            it.copy(
                authState = AuthState.Unauthenticated,
                otpCode = "",
                isLoading = false,
                errorMessage = null,
            )
        }
    }

    fun backToOtp() {
        val selecting = _uiState.value.authState as? AuthState.SelectingRole ?: return
        _uiState.update {
            it.copy(
                authState = AuthState.AwaitingOtp(selecting.phoneNumber),
                isLoading = false,
                errorMessage = null,
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authService.signOut()
            _uiState.update {
                AuthUiState(
                    authState = AuthState.Unauthenticated,
                    isDemoMode = authService.isDemoMode,
                )
            }
        }
    }

    class Factory(private val authService: AuthService) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                return AuthViewModel(authService) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
