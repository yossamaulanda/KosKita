package com.koskita.app.data.repository

import com.koskita.app.data.model.Review
import com.koskita.app.data.model.ReviewEligibility
import kotlinx.coroutines.flow.Flow

interface ReviewRepository {
    fun observeForKos(kosId: String): Flow<List<Review>>

    /**
     * Ulasan hanya boleh diberikan oleh mahasiswa yang survei-nya untuk kos ini
     * sudah SELESAI dan dikonfirmasi pemilik sebagai penghuni, serta belum pernah mengulas.
     */
    suspend fun checkEligibility(kosId: String): ReviewEligibility

    suspend fun submit(kosId: String, rating: Int, comment: String): Result<Unit>
}
