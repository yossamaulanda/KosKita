package com.koskita.app.data.repository

import kotlinx.coroutines.flow.Flow

interface FavoriteRepository {
    fun observeFavoriteIds(userId: String): Flow<Set<String>>
    suspend fun toggle(kosId: String): Result<Boolean>
}
