package com.koskita.app.data.repository

import com.koskita.app.data.model.AppNotification
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    fun observe(userId: String): Flow<List<AppNotification>>
    suspend fun send(userId: String, title: String, message: String)
    suspend fun markAllRead(userId: String)
}
