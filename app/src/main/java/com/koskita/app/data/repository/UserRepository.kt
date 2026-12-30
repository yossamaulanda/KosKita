package com.koskita.app.data.repository

import com.koskita.app.data.model.User
import kotlinx.coroutines.flow.Flow

/** Pengelolaan data pengguna oleh admin. */
interface UserRepository {
    fun observeUsers(): Flow<List<User>>
    suspend fun setUserActive(userId: String, active: Boolean): Result<Unit>
}
