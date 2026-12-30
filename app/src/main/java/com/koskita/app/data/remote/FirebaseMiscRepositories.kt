package com.koskita.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.koskita.app.data.model.AppNotification
import com.koskita.app.data.model.User
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.FavoriteRepository
import com.koskita.app.data.repository.NotificationRepository
import com.koskita.app.data.repository.UserRepository
import com.koskita.app.data.repository.requireRole
import com.koskita.app.utils.AppException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseFavoriteRepository(
    private val firestore: FirebaseFirestore,
    private val auth: AuthRepository
) : FavoriteRepository {

    private val ref get() = firestore.collection(Collections.FAVORITES)

    override fun observeFavoriteIds(userId: String): Flow<Set<String>> =
        ref.whereEqualTo("userId", userId).asFlow()
            .map { s -> s.documents.mapNotNull { it.getString("kosId") }.toSet() }

    override suspend fun toggle(kosId: String): Result<Boolean> = runCatching {
        val user = auth.requireRole(UserRole.STUDENT)
        val doc = ref.document("${user.id}_$kosId")
        if (doc.get().await().exists()) {
            doc.delete().await()
            false
        } else {
            doc.set(mapOf("userId" to user.id, "kosId" to kosId, "createdAt" to System.currentTimeMillis())).await()
            true
        }
    }
}

class FirebaseNotificationRepository(
    private val firestore: FirebaseFirestore
) : NotificationRepository {

    private val ref get() = firestore.collection(Collections.NOTIFICATIONS)

    override fun observe(userId: String): Flow<List<AppNotification>> =
        ref.whereEqualTo("userId", userId).asFlow()
            .map { s -> s.documents.map { it.toNotification() }.sortedByDescending { it.createdAt } }

    /** Notifikasi bersifat pelengkap: kegagalan mengirim tidak membatalkan aksi utama. */
    override suspend fun send(userId: String, title: String, message: String) {
        runCatching {
            ref.document().set(
                mapOf(
                    "userId" to userId, "title" to title, "message" to message,
                    "isRead" to false, "createdAt" to System.currentTimeMillis()
                )
            ).await()
        }
    }

    override suspend fun markAllRead(userId: String) {
        runCatching {
            val unread = ref.whereEqualTo("userId", userId).whereEqualTo("isRead", false).get().await()
            if (unread.isEmpty) return@runCatching
            val batch = firestore.batch()
            unread.documents.forEach { batch.update(it.reference, "isRead", true) }
            batch.commit().await()
        }
    }
}

class FirebaseUserRepository(
    private val firestore: FirebaseFirestore,
    private val auth: AuthRepository
) : UserRepository {

    override fun observeUsers(): Flow<List<User>> =
        firestore.collection(Collections.USERS).asFlow()
            .map { s -> s.documents.map { it.toUser() }.sortedByDescending { it.createdAt } }

    override suspend fun setUserActive(userId: String, active: Boolean): Result<Unit> = runCatching {
        val admin = auth.requireRole(UserRole.ADMIN)
        if (userId == admin.id) throw AppException("Admin tidak dapat menonaktifkan akunnya sendiri.")
        val doc = firestore.collection(Collections.USERS).document(userId).get().await()
        if (!doc.exists()) throw AppException("Pengguna tidak ditemukan.")
        if (doc.getString("role") == UserRole.ADMIN.name) throw AppException("Akun admin lain tidak dapat dinonaktifkan dari aplikasi.")
        firestore.collection(Collections.USERS).document(userId)
            .update(mapOf("isActive" to active, "updatedAt" to System.currentTimeMillis())).await()
    }
}
