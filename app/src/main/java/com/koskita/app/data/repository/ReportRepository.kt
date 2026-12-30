package com.koskita.app.data.repository

import com.koskita.app.data.model.Report
import com.koskita.app.data.model.ReportCategory
import com.koskita.app.data.model.ReportStatus
import kotlinx.coroutines.flow.Flow

interface ReportRepository {
    fun observeByReporter(userId: String): Flow<List<Report>>

    /** Khusus admin. */
    fun observeAll(): Flow<List<Report>>

    suspend fun create(
        kosId: String,
        category: ReportCategory,
        description: String,
        evidenceUri: String?
    ): Result<String>

    /** Khusus admin. */
    suspend fun updateStatus(reportId: String, status: ReportStatus, adminNote: String): Result<Unit>
}
