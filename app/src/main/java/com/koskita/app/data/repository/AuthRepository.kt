package com.koskita.app.data.repository

import com.koskita.app.data.model.User
import com.koskita.app.data.model.UserRole
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    /** Pengguna yang sedang login (null bila belum login). */
    val currentUser: StateFlow<User?>

    /** true setelah sesi awal selesai dipulihkan. */
    val isReady: StateFlow<Boolean>

    suspend fun login(email: String, password: String): Result<User>

    /** Registrasi hanya untuk STUDENT atau OWNER. */
    suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: UserRole
    ): Result<User>

    suspend fun logout()

    suspend fun updateProfile(name: String, phone: String): Result<User>

    suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit>
}
