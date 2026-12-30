package com.koskita.app.data.local

import com.koskita.app.data.model.AppNotification
import com.koskita.app.data.model.User
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.NotificationRepository
import com.koskita.app.data.repository.UserRepository
import com.koskita.app.data.repository.requireRole
import com.koskita.app.utils.AppException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeUserRepository(
    private val db: FakeDatabase,
    private val auth: AuthRepository
) : UserRepository {

    override fun observeUsers(): Flow<List<User>> =
        db.users.map { map -> map.values.sortedByDescending { it.createdAt } }

    override suspend fun setUserActive(userId: String, active: Boolean): Result<Unit> = runCatching {
        delay(FAKE_DELAY)
        val admin = auth.requireRole(UserRole.ADMIN)
        if (userId == admin.id) throw AppException("Admin tidak dapat menonaktifkan akunnya sendiri.")
        val user = db.users.value[userId] ?: throw AppException("Pengguna tidak ditemukan.")
        if (user.role == UserRole.ADMIN) throw AppException("Akun admin lain tidak dapat dinonaktifkan dari aplikasi.")
        db.users.update { it + (userId to user.copy(isActive = active, updatedAt = db.now())) }
    }
}

class FakeNotificationRepository(private val db: FakeDatabase) : NotificationRepository {

    override fun observe(userId: String): Flow<List<AppNotification>> =
        db.notifications.map { map ->
            map.values.filter { it.userId == userId }.sortedByDescending { it.createdAt }
        }

    override suspend fun send(userId: String, title: String, message: String) {
        val n = AppNotification(db.newId("nt"), userId, title, message, false, db.now())
        db.notifications.update { it + (n.id to n) }
    }

    override suspend fun markAllRead(userId: String) {
        db.notifications.update { map ->
            map.mapValues { (_, n) -> if (n.userId == userId) n.copy(isRead = true) else n }
        }
    }
}
