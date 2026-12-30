package com.koskita.app.data.remote

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.koskita.app.data.model.OwnerProfile
import com.koskita.app.data.model.User
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.model.VerificationStatus
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.requireUser
import com.koskita.app.utils.AppException
import com.koskita.app.utils.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Password dikelola sepenuhnya oleh Firebase Authentication — aplikasi tidak menyimpan password.
 * Peran (role) disimpan di users/{uid}. Security Rules mencegah pengguna menjadikan dirinya ADMIN.
 */
class FirebaseAuthRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    private val _currentUser = MutableStateFlow<User?>(null)
    override val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    override val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private var userListener: ListenerRegistration? = null

    init {
        auth.addAuthStateListener { firebaseAuth ->
            userListener?.remove()
            userListener = null
            val firebaseUser = firebaseAuth.currentUser
            if (firebaseUser == null) {
                _currentUser.value = null
                _isReady.value = true
            } else {
                userListener = firestore.collection(Collections.USERS).document(firebaseUser.uid)
                    .addSnapshotListener { snapshot, _ ->
                        if (snapshot != null && snapshot.exists()) _currentUser.value = snapshot.toUser()
                        _isReady.value = true
                    }
            }
        }
    }

    override suspend fun login(email: String, password: String): Result<User> = runCatching {
        Validators.email(email)?.let { throw AppException(it) }
        try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val uid = result.user?.uid ?: throw AppException("Login gagal.")
            val doc = firestore.collection(Collections.USERS).document(uid).get().await()
            if (!doc.exists()) {
                auth.signOut()
                throw AppException("Data akun tidak ditemukan.")
            }
            val user = doc.toUser()
            if (!user.isActive) {
                auth.signOut()
                throw AppException("Akun Anda dinonaktifkan. Hubungi admin KosKita.")
            }
            _currentUser.value = user
            user
        } catch (e: Exception) {
            throw mapAuthError(e)
        }
    }

    override suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: UserRole
    ): Result<User> = runCatching {
        if (role == UserRole.ADMIN) throw AppException("Akun admin tidak dapat dibuat melalui registrasi.")
        listOfNotNull(
            Validators.name(name), Validators.email(email),
            Validators.phone(phone), Validators.password(password)
        ).firstOrNull()?.let { throw AppException(it) }
        try {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val uid = result.user?.uid ?: throw AppException("Registrasi gagal.")
            val now = System.currentTimeMillis()
            val user = User(uid, name.trim(), email.trim().lowercase(), phone.trim(), role, true, now, now)
            val batch = firestore.batch()
            batch.set(firestore.collection(Collections.USERS).document(uid), user.toMap())
            if (role == UserRole.OWNER) {
                val profile = OwnerProfile(
                    ownerId = uid, fullName = user.name, phone = user.phone, submitted = false,
                    verificationStatus = VerificationStatus.PENDING, createdAt = now, updatedAt = now
                )
                batch.set(firestore.collection(Collections.OWNERS).document(uid), profile.toMap())
            }
            batch.commit().await()
            _currentUser.value = user
            user
        } catch (e: Exception) {
            throw mapAuthError(e)
        }
    }

    override suspend fun logout() {
        auth.signOut()
        _currentUser.value = null
    }

    override suspend fun updateProfile(name: String, phone: String): Result<User> = runCatching {
        val current = requireUser()
        listOfNotNull(Validators.name(name), Validators.phone(phone)).firstOrNull()
            ?.let { throw AppException(it) }
        val now = System.currentTimeMillis()
        firestore.collection(Collections.USERS).document(current.id)
            .update(mapOf("name" to name.trim(), "phone" to phone.trim(), "updatedAt" to now)).await()
        val updated = current.copy(name = name.trim(), phone = phone.trim(), updatedAt = now)
        _currentUser.value = updated
        updated
    }

    override suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit> = runCatching {
        val firebaseUser = auth.currentUser ?: throw AppException("Sesi berakhir. Silakan login kembali.")
        val email = firebaseUser.email ?: throw AppException("Email akun tidak ditemukan.")
        Validators.password(newPassword)?.let { throw AppException(it) }
        try {
            firebaseUser.reauthenticate(EmailAuthProvider.getCredential(email, oldPassword)).await()
            firebaseUser.updatePassword(newPassword).await()
        } catch (e: Exception) {
            throw mapAuthError(e)
        }
    }

    private fun mapAuthError(e: Exception): Exception = when (e) {
        is AppException -> e
        is FirebaseAuthWeakPasswordException -> AppException("Password terlalu lemah.")
        is FirebaseAuthUserCollisionException -> AppException("Email sudah terdaftar.")
        is FirebaseAuthInvalidUserException -> AppException("Akun tidak ditemukan atau dinonaktifkan.")
        is FirebaseAuthInvalidCredentialsException -> AppException("Email atau password salah.")
        else -> AppException(e.message ?: "Gagal terhubung ke server.")
    }
}
