package com.koskita.app.data.local

import com.koskita.app.data.model.Report
import com.koskita.app.data.model.ReportCategory
import com.koskita.app.data.model.ReportStatus
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.NotificationRepository
import com.koskita.app.data.repository.ReportRepository
import com.koskita.app.data.repository.requireRole
import com.koskita.app.utils.AppException
import com.koskita.app.utils.Validators
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeReportRepository(
    private val db: FakeDatabase,
    private val auth: AuthRepository,
    private val notifications: NotificationRepository
) : ReportRepository {

    override fun observeByReporter(userId: String): Flow<List<Report>> =
        db.reports.map { map -> map.values.filter { it.reporterId == userId }.sortedByDescending { it.createdAt } }

    override fun observeAll(): Flow<List<Report>> =
        db.reports.map { map -> map.values.sortedByDescending { it.createdAt } }

    override suspend fun create(
        kosId: String,
        category: ReportCategory,
        description: String,
        evidenceUri: String?
    ): Result<String> = runCatching {
        delay(FAKE_DELAY)
        val user = auth.requireRole(UserRole.STUDENT)
        Validators.required(description, "Deskripsi laporan", min = 20, max = 1000)?.let { throw AppException(it) }
        val kos = db.kos.value[kosId] ?: throw AppException("Pilih kos yang ingin dilaporkan.")
        val duplicate = db.reports.value.values.any {
            it.reporterId == user.id && it.kosId == kosId && it.status == ReportStatus.PENDING
        }
        if (duplicate) throw AppException("Laporan Anda untuk kos ini masih diproses admin.")
        val now = db.now()
        val report = Report(
            id = db.newId("rp"), kosId = kosId, kosName = kos.name, reporterId = user.id,
            category = category, description = description.trim(), evidenceUrl = evidenceUri.orEmpty(),
            status = ReportStatus.PENDING, createdAt = now, updatedAt = now
        )
        db.reports.update { it + (report.id to report) }
        report.id
    }

    override suspend fun updateStatus(reportId: String, status: ReportStatus, adminNote: String): Result<Unit> = runCatching {
        delay(FAKE_DELAY)
        auth.requireRole(UserRole.ADMIN)
        val report = db.reports.value[reportId] ?: throw AppException("Laporan tidak ditemukan.")
        if (status == ReportStatus.PENDING) throw AppException("Status tidak valid.")
        if ((status == ReportStatus.REJECTED || status == ReportStatus.RESOLVED) && adminNote.isBlank()) {
            throw AppException("Tuliskan catatan tindak lanjut.")
        }
        db.reports.update { it + (reportId to report.copy(status = status, adminNote = adminNote.trim(), updatedAt = db.now())) }
        notifications.send(
            report.reporterId, "Laporan ${status.label.lowercase()}",
            "Laporan Anda tentang ${report.kosName} berstatus ${status.label}."
        )
    }
}
