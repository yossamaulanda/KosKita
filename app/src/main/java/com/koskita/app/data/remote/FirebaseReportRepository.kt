package com.koskita.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseReportRepository(
    private val firestore: FirebaseFirestore,
    private val images: ImageEncoder,
    private val auth: AuthRepository,
    private val notifications: NotificationRepository
) : ReportRepository {

    private val ref get() = firestore.collection(Collections.REPORTS)

    override fun observeByReporter(userId: String): Flow<List<Report>> =
        ref.whereEqualTo("reporterId", userId).asFlow()
            .map { s -> s.documents.map { it.toReport() }.sortedByDescending { it.createdAt } }

    override fun observeAll(): Flow<List<Report>> =
        ref.asFlow().map { s -> s.documents.map { it.toReport() }.sortedByDescending { it.createdAt } }

    override suspend fun create(
        kosId: String,
        category: ReportCategory,
        description: String,
        evidenceUri: String?
    ): Result<String> = runCatching {
        val user = auth.requireRole(UserRole.STUDENT)
        Validators.required(description, "Deskripsi laporan", min = 20, max = 1000)?.let { throw AppException(it) }
        val kosDoc = firestore.collection(Collections.KOS).document(kosId).get().await()
        if (!kosDoc.exists()) throw AppException("Pilih kos yang ingin dilaporkan.")
        val duplicate = ref.whereEqualTo("reporterId", user.id).whereEqualTo("kosId", kosId)
            .get().await().documents.any { it.getString("status") == ReportStatus.PENDING.name }
        if (duplicate) throw AppException("Laporan Anda untuk kos ini masih diproses admin.")

        val doc = ref.document()
        val evidencePath = if (!evidenceUri.isNullOrBlank()) images.toDataUrl(evidenceUri) else ""
        val now = System.currentTimeMillis()
        val report = Report(
            id = doc.id, kosId = kosId, kosName = kosDoc.getString("name").orEmpty(), reporterId = user.id,
            category = category, description = description.trim(), evidenceUrl = evidencePath,
            status = ReportStatus.PENDING, createdAt = now, updatedAt = now
        )
        doc.set(report.toMap()).await()
        doc.id
    }

    override suspend fun updateStatus(reportId: String, status: ReportStatus, adminNote: String): Result<Unit> = runCatching {
        auth.requireRole(UserRole.ADMIN)
        if (status == ReportStatus.PENDING) throw AppException("Status tidak valid.")
        if ((status == ReportStatus.REJECTED || status == ReportStatus.RESOLVED) && adminNote.isBlank()) {
            throw AppException("Tuliskan catatan tindak lanjut.")
        }
        val doc = ref.document(reportId).get().await()
        if (!doc.exists()) throw AppException("Laporan tidak ditemukan.")
        val report = doc.toReport()
        ref.document(reportId).update(
            mapOf("status" to status.name, "adminNote" to adminNote.trim(), "updatedAt" to System.currentTimeMillis())
        ).await()
        notifications.send(
            report.reporterId, "Laporan ${status.label.lowercase()}",
            "Laporan Anda tentang ${report.kosName} berstatus ${status.label}."
        )
    }
}
