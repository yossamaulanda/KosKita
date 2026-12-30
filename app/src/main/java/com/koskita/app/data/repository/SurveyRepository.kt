package com.koskita.app.data.repository

import com.koskita.app.data.model.SurveyRequest
import com.koskita.app.data.model.SurveyStatus
import kotlinx.coroutines.flow.Flow

interface SurveyRepository {
    fun observeForStudent(studentId: String): Flow<List<SurveyRequest>>
    fun observeForOwner(ownerId: String): Flow<List<SurveyRequest>>

    /** Mahasiswa mengajukan survei. */
    suspend fun create(
        kosId: String,
        visitorName: String,
        phone: String,
        date: String,
        time: String
    ): Result<String>

    /**
     * Pemilik memperbarui status: PENDING → ACCEPTED/REJECTED, ACCEPTED → COMPLETED.
     * [becameTenant] dipakai saat COMPLETED bila calon menjadi penghuni.
     */
    suspend fun updateStatus(
        surveyId: String,
        status: SurveyStatus,
        note: String,
        becameTenant: Boolean = false
    ): Result<Unit>
}
