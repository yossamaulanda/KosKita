package com.koskita.app.data.local

import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.model.VerificationRequest
import com.koskita.app.data.model.VerificationStatus
import com.koskita.app.data.model.VerificationTarget
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.KosRepository
import com.koskita.app.data.repository.NotificationRepository
import com.koskita.app.data.repository.requireRole
import com.koskita.app.utils.AppException
import com.koskita.app.utils.KosRules
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeKosRepository(
    private val db: FakeDatabase,
    private val auth: AuthRepository,
    private val notifications: NotificationRepository
) : KosRepository {

    override fun observeActiveKos(): Flow<List<Kos>> =
        db.kos.map { map ->
            map.values.filter { it.isActive && it.verificationStatus != VerificationStatus.REJECTED }
                .sortedByDescending { it.createdAt }
        }

    override fun observeKos(kosId: String): Flow<Kos?> = db.kos.map { it[kosId] }

    override fun observeKosByOwner(ownerId: String): Flow<List<Kos>> =
        db.kos.map { map -> map.values.filter { it.ownerId == ownerId }.sortedByDescending { it.createdAt } }

    override fun observeAllKos(): Flow<List<Kos>> =
        db.kos.map { map -> map.values.sortedByDescending { it.createdAt } }

    override suspend fun saveKos(kos: Kos, newImageUris: List<String>): Result<String> = runCatching {
        delay(FAKE_DELAY)
        val owner = auth.requireRole(UserRole.OWNER)
        KosRules.validate(kos, kos.images.size + newImageUris.size)?.let { throw AppException(it) }
        val now = db.now()
        val ownerProfile = db.owners.value[owner.id]
        val ownerVerified = ownerProfile?.verificationStatus == VerificationStatus.VERIFIED

        if (kos.kosId.isBlank()) {
            val id = db.newId("kos")
            val created = kos.copy(
                kosId = id, ownerId = owner.id, ownerName = owner.name, ownerVerified = ownerVerified,
                images = kos.images + newImageUris,
                verificationStatus = VerificationStatus.PENDING, rejectionReason = "",
                isActive = true, rating = 0.0, reviewCount = 0, createdAt = now, updatedAt = now
            )
            db.kos.update { it + (id to created) }
            addKosVerificationRequest(created, now)
            id
        } else {
            val existing = db.kos.value[kos.kosId] ?: throw AppException("Kos tidak ditemukan.")
            // Hanya pemilik terkait yang boleh mengedit kos.
            if (existing.ownerId != owner.id) throw AppException("Anda hanya dapat mengedit kos milik Anda sendiri.")
            val merged = kos.copy(images = kos.images + newImageUris)
            val needsReverify = KosRules.needsReverification(existing, merged)
            val updated = merged.copy(
                ownerId = existing.ownerId, ownerName = existing.ownerName, ownerVerified = existing.ownerVerified,
                // Pemilik tidak bisa mengubah status verifikasi sendiri.
                verificationStatus = if (needsReverify) VerificationStatus.PENDING else existing.verificationStatus,
                rejectionReason = if (needsReverify) "" else existing.rejectionReason,
                isActive = existing.isActive, rating = existing.rating, reviewCount = existing.reviewCount,
                createdAt = existing.createdAt, updatedAt = now
            )
            db.kos.update { it + (updated.kosId to updated) }
            if (needsReverify) addKosVerificationRequest(updated, now)
            updated.kosId
        }
    }

    private fun addKosVerificationRequest(kos: Kos, now: Long) {
        val req = VerificationRequest(
            id = "ver_${kos.kosId}_$now", targetType = VerificationTarget.KOS, targetId = kos.kosId,
            ownerId = kos.ownerId, title = kos.name, status = VerificationStatus.PENDING,
            createdAt = now, updatedAt = now
        )
        db.verification.update { it + (req.id to req) }
    }

    override suspend fun setVerification(kosId: String, status: VerificationStatus, reason: String): Result<Unit> = runCatching {
        delay(FAKE_DELAY)
        val admin = auth.requireRole(UserRole.ADMIN)
        val kos = db.kos.value[kosId] ?: throw AppException("Kos tidak ditemukan.")
        if (kos.ownerId == admin.id) throw AppException("Tidak dapat memverifikasi kos milik sendiri.")
        if (status == VerificationStatus.REJECTED && reason.isBlank()) throw AppException("Alasan penolakan wajib diisi.")
        if (status == VerificationStatus.VERIFIED) {
            val owner = db.owners.value[kos.ownerId]
            if (owner?.verificationStatus != VerificationStatus.VERIFIED) {
                throw AppException("Verifikasi identitas pemilik terlebih dahulu sebelum memverifikasi kos.")
            }
        }
        val now = db.now()
        db.kos.update { it + (kosId to kos.copy(verificationStatus = status, rejectionReason = reason.trim(), updatedAt = now)) }
        db.verification.update { map ->
            map.mapValues { (_, r) ->
                if (r.targetType == VerificationTarget.KOS && r.targetId == kosId && r.status == VerificationStatus.PENDING)
                    r.copy(status = status, reason = reason.trim(), reviewerId = admin.id, updatedAt = now)
                else r
            }
        }
        val message = if (status == VerificationStatus.VERIFIED) "${kos.name} lolos pemeriksaan dan mendapat lencana Terverifikasi."
        else "${kos.name} ditolak: ${reason.trim()}"
        notifications.send(kos.ownerId, "Hasil verifikasi kos", message)
    }

    override suspend fun setActive(kosId: String, active: Boolean, reason: String): Result<Unit> = runCatching {
        delay(FAKE_DELAY)
        auth.requireRole(UserRole.ADMIN)
        val kos = db.kos.value[kosId] ?: throw AppException("Kos tidak ditemukan.")
        if (!active && reason.isBlank()) throw AppException("Alasan penonaktifan wajib diisi.")
        db.kos.update { it + (kosId to kos.copy(isActive = active, rejectionReason = if (!active) reason.trim() else kos.rejectionReason, updatedAt = db.now())) }
        notifications.send(
            kos.ownerId,
            if (active) "Iklan diaktifkan kembali" else "Iklan dinonaktifkan",
            if (active) "${kos.name} kembali tampil di KosKita." else "${kos.name} dinonaktifkan admin: ${reason.trim()}"
        )
    }
}
