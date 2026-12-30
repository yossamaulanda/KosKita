package com.koskita.app.data.local

import com.koskita.app.data.model.User
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.model.VerificationStatus
import com.koskita.app.data.model.OwnerProfile
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.requireUser
import com.koskita.app.utils.AppException
import com.koskita.app.utils.Validators
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal const val FAKE_DELAY = 350L

class FakeAuthRepository(private val db: FakeDatabase) : AuthRepository {

    private val _currentUser = MutableStateFlow<User?>(null)
    override val currentUser: StateFlow<User?> = _currentUser.asStateFlow()
    override val isReady: StateFlow<Boolean> = MutableStateFlow(true)

    override suspend fun login(email: String, password: String): Result<User> = runCatching {
        delay(FAKE_DELAY)
        Validators.email(email)?.let { throw AppException(it) }
        val key = email.trim().lowercase()
        val credential = db.credentials[key]
        if (credential == null || credential.passwordHash != FakeDatabase.hash(key, password)) {
            throw AppException("Email atau password salah.")
        }
        val user = db.users.value[credential.userId] ?: throw AppException("Akun tidak ditemukan.")
        if (!user.isActive) throw AppException("Akun Anda dinonaktifkan. Hubungi admin KosKita.")
        _currentUser.value = user
        user
    }

    override suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: UserRole
    ): Result<User> = runCatching {
        delay(FAKE_DELAY)
        if (role == UserRole.ADMIN) throw AppException("Akun admin tidak dapat dibuat melalui registrasi.")
        listOfNotNull(
            Validators.name(name), Validators.email(email),
            Validators.phone(phone), Validators.password(password)
        ).firstOrNull()?.let { throw AppException(it) }

        val key = email.trim().lowercase()
        if (db.credentials.containsKey(key)) throw AppException("Email sudah terdaftar.")
        val now = db.now()
        val user = User(
            id = db.newId("u"), name = name.trim(), email = key, phone = phone.trim(),
            role = role, isActive = true, createdAt = now, updatedAt = now
        )
        db.users.update { it + (user.id to user) }
        db.credentials[key] = FakeDatabase.Credential(user.id, FakeDatabase.hash(key, password))
        if (role == UserRole.OWNER) {
            val profile = OwnerProfile(
                ownerId = user.id, fullName = user.name, phone = user.phone,
                submitted = false, verificationStatus = VerificationStatus.PENDING,
                createdAt = now, updatedAt = now
            )
            db.owners.update { it + (user.id to profile) }
        }
        _currentUser.value = user
        user
    }

    override suspend fun logout() {
        _currentUser.value = null
    }

    override suspend fun updateProfile(name: String, phone: String): Result<User> = runCatching {
        delay(FAKE_DELAY)
        val current = requireUser()
        listOfNotNull(Validators.name(name), Validators.phone(phone)).firstOrNull()
            ?.let { throw AppException(it) }
        val updated = current.copy(name = name.trim(), phone = phone.trim(), updatedAt = db.now())
        db.users.update { it + (updated.id to updated) }
        _currentUser.value = updated
        updated
    }

    override suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit> = runCatching {
        delay(FAKE_DELAY)
        val current = requireUser()
        val credential = db.credentials[current.email] ?: throw AppException("Akun tidak ditemukan.")
        if (credential.passwordHash != FakeDatabase.hash(current.email, oldPassword)) {
            throw AppException("Password lama salah.")
        }
        Validators.password(newPassword)?.let { throw AppException(it) }
        if (oldPassword == newPassword) throw AppException("Password baru harus berbeda dari password lama.")
        db.credentials[current.email] = credential.copy(passwordHash = FakeDatabase.hash(current.email, newPassword))
    }

    /** Dipanggil repository lain saat admin mengubah data pengguna yang sedang login. */
    internal fun refreshFromDb() {
        val id = _currentUser.value?.id ?: return
        _currentUser.value = db.users.value[id]
    }
}
