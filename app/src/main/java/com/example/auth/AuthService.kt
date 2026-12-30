package com.example.auth

import com.example.data.model.UserProfile
import com.example.data.model.UserRole

/**
 * Provider-agnostic authentication contract so DemoAuthService can be swapped
 * for a real backend (e.g., Supabase Auth or Firebase Auth) without changing UI screens.
 */
interface AuthService {
    val isDemoMode: Boolean

    suspend fun restoreSession(): Result<UserProfile?>

    suspend fun requestOtp(phoneNumber: String): Result<Unit>

    /**
     * Verifies the entered OTP code.
     * Implementations that collect role on device return a pending state via [OtpVerificationOutcome.RoleSelectionRequired];
     * real server-backed implementations can return [OtpVerificationOutcome.SignedIn] directly.
     */
    suspend fun verifyOtp(phoneNumber: String, code: String): Result<OtpVerificationOutcome>

    suspend fun completeSignIn(
        phoneNumber: String,
        role: UserRole,
        name: String,
        shop: String,
    ): Result<UserProfile>

    suspend fun signOut()
}

sealed interface OtpVerificationOutcome {
    data class RoleSelectionRequired(val phoneNumber: String) : OtpVerificationOutcome
    data class SignedIn(val profile: UserProfile) : OtpVerificationOutcome
}
