package com.example.auth

import com.example.data.local.SecureSessionStorage
import com.example.data.local.StoredSession
import com.example.data.local.db.UserDao
import com.example.data.local.db.UserEntity
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.util.PhoneValidation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Isolated Demo-mode authentication implementation.
 * - Accepts any 10-digit mobile number without sending any SMS.
 * - Accepts only the fixed test OTP code "123456".
 * - Lets the user choose Manager or Staff and persists the session locally on device.
 *
 * Replace this implementation with a real AuthService when production auth is ready.
 */
class DemoAuthService(
    private val sessionStorage: SecureSessionStorage,
    private val userDao: UserDao,
) : AuthService {

    override val isDemoMode: Boolean = true

    override suspend fun restoreSession(): Result<UserProfile?> = withContext(Dispatchers.IO) {
        runCatching {
            val stored = sessionStorage.readSession() ?: return@runCatching null
            val profile = stored.profile ?: return@runCatching null

            // Ensure the signed-in user record exists in the local Room database.
            val dbUser = userDao.getById(profile.id)
            if (dbUser == null) {
                userDao.upsert(
                    UserEntity(
                        id = profile.id,
                        name = profile.name,
                        phoneNumber = profile.phoneNumber,
                        role = profile.role,
                        shop = profile.shop,
                    )
                )
            }
            profile
        }
    }

    override suspend fun requestOtp(phoneNumber: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!PhoneValidation.isValidTenDigitPhone(phoneNumber)) {
                throw IllegalArgumentException("Enter a valid 10-digit mobile number.")
            }
            // Demo mode: intentionally sends no SMS.
        }
    }

    override suspend fun verifyOtp(
        phoneNumber: String,
        code: String,
    ): Result<OtpVerificationOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            if (!PhoneValidation.isValidTenDigitPhone(phoneNumber)) {
                throw IllegalArgumentException("Enter a valid 10-digit mobile number.")
            }
            if (code != DEMO_OTP_CODE) {
                throw IllegalArgumentException("Invalid code. In Demo mode, use test code $DEMO_OTP_CODE.")
            }
            OtpVerificationOutcome.RoleSelectionRequired(phoneNumber = phoneNumber)
        }
    }

    override suspend fun completeSignIn(
        phoneNumber: String,
        role: UserRole,
        name: String,
        shop: String,
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val digits = PhoneValidation.digitsOnly(phoneNumber)
            if (!PhoneValidation.isValidTenDigitPhone(digits)) {
                throw IllegalArgumentException("Enter a valid 10-digit mobile number.")
            }

            val resolvedName = name.trim().ifEmpty {
                if (role == UserRole.MANAGER) DEFAULT_MANAGER_NAME else DEFAULT_STAFF_NAME
            }
            val resolvedShop = shop.trim().ifEmpty { DEFAULT_SHOP_NAME }

            val existing = userDao.getByPhone(digits)
            val userId = existing?.id ?: UUID.randomUUID().toString()
            val now = System.currentTimeMillis()

            val entity = UserEntity(
                id = userId,
                name = resolvedName,
                phoneNumber = digits,
                role = role.wireValue,
                shop = resolvedShop,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            )
            userDao.upsert(entity)

            val profile = UserProfile(
                id = entity.id,
                name = entity.name,
                phoneNumber = entity.phoneNumber,
                role = entity.role,
                shop = entity.shop,
            )

            sessionStorage.saveSession(
                StoredSession(
                    accessToken = DEMO_SESSION_MARKER,
                    refreshToken = DEMO_SESSION_MARKER,
                    expiresAtEpochSeconds = Long.MAX_VALUE / 2,
                    userId = profile.id,
                    phoneNumber = profile.phoneNumber,
                    profile = profile,
                )
            )

            profile
        }
    }

    override suspend fun signOut() {
        withContext(Dispatchers.IO) {
            sessionStorage.clear()
        }
    }

    companion object {
        const val DEMO_OTP_CODE = "123456"
        private const val DEMO_SESSION_MARKER = "local-demo-session"
        private const val DEFAULT_MANAGER_NAME = "Demo Manager"
        private const val DEFAULT_STAFF_NAME = "Demo Staff"
        private const val DEFAULT_SHOP_NAME = "Corner Fresh Mart"
    }
}
