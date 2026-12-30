package com.koskita.app.data.local

import com.koskita.app.data.model.OwnerProfile
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.model.VerificationRequest
import com.koskita.app.data.model.VerificationStatus
import com.koskita.app.data.model.VerificationTarget
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.NotificationRepository
import com.koskita.app.data.repository.OwnerRepository
import com.koskita.app.data.repository.requireRole
import com.koskita.app.utils.AppException
import com.koskita.app.utils.Validators
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeOwnerRepository(
    private val db: FakeDatabase,
    private val auth: AuthRepository,
    private val notifications: NotificationRepository
) : OwnerRepository {

    override fun observeOwner(ownerId: String): Flow<OwnerProfile?> = db.owners.map { it[ownerId] }

    override suspend fun submitVerification(
        fullName: String,
        phone: String,
        address: String,
        idNumber: String,
        idDocumentUri: String
    ): Result<Unit> = runCatching {
        delay(FAKE_DELAY)
        val owner = auth.requireRole(UserRole.OWNER)
        listOfNotNull(
            Validators.name(fullName), Validators.phone(phone),
            Validators.required(address, "Alamat", min = 10, max = 200),
            Validators.idNumber(idNumber),
            if (idDocumentUri.isBlank()) "Foto KTP wajib diunggah" else null
        ).firstOrNull()?.let { throw AppException(it) }

        val existing = db.owners.value[owner.id]
        if (existing?.verificationStatus == VerificationStatus.VERIFIED) {
            throw AppException("Identitas Anda sudah terverifikasi.")
        }
        val now = db.now()
        val profile = OwnerProfile(
            ownerId = owner.id, fullName = fullName.trim(), phone = phone.trim(), address = address.trim(),
            // NIK lengkap tidak disimpan; cukup 4 digit terakhir untuk pencocokan oleh admin.
            idNumberLast4 = idNumber.takeLast(4),
            idDocumentPath = idDocumentUri, submitted = true,
            verificationStatus = VerificationStatus.PENDING, rejectionReason = "",
            createdAt = existing?.createdAt ?: now, updatedAt = now
        )
        db.owners.update { it + (owner.id to profile) }
        val req = VerificationRequest(
            id = "ver_owner_${owner.id}_$now", targetType = VerificationTarget.OWNER, targetId = owner.id,
            ownerId = owner.id, title = profile.fullName, status = VerificationStatus.PENDING,
            createdAt = now, updatedAt = now
        )
        db.verification.update { it + (req.id to req) }
    }

    override fun observeAllOwners(): Flow<List<OwnerProfile>> =
        db.owners.map { map -> map.values.sortedByDescending { it.updatedAt } }

    override fun observeVerificationRequests(): Flow<List<VerificationRequest>> =
        db.verification.map { map -> map.values.sortedByDescending { it.createdAt } }

    override suspend fun setOwnerVerification(ownerId: String, status: VerificationStatus, reason: String): Result<Unit> = runCatching {
        delay(FAKE_DELAY)
        val admin = auth.requireRole(UserRole.ADMIN)
        if (ownerId == admin.id) throw AppException("Tidak dapat memverifikasi diri sendiri.")
        val profile = db.owners.value[ownerId] ?: throw AppException("Data pemilik tidak ditemukan.")
        if (!profile.submitted) throw AppException("Pemilik belum mengirim dokumen identitas.")
        if (status == VerificationStatus.REJECTED && reason.isBlank()) throw AppException("Alasan penolakan wajib diisi.")
        val now = db.now()
        db.owners.update { it + (ownerId to profile.copy(verificationStatus = status, rejectionReason = reason.trim(), updatedAt = now)) }
        db.verification.update { map ->
            map.mapValues { (_, r) ->
                if (r.targetType == VerificationTarget.OWNER && r.targetId == ownerId && r.status == VerificationStatus.PENDING)
                    r.copy(status = status, reason = reason.trim(), reviewerId = admin.id, updatedAt = now)
                else r
            }
        }
        // Salin status pemilik ke setiap kos miliknya (untuk ditampilkan di detail kos).
        val verified = status == VerificationStatus.VERIFIED
        db.kos.update { map ->
            map.mapValues { (_, k) -> if (k.ownerId == ownerId) k.copy(ownerVerified = verified) else k }
        }
        notifications.send(
            ownerId, "Hasil verifikasi identitas",
            if (verified) "Identitas Anda telah diverifikasi admin KosKita."
            else "Verifikasi identitas ditolak: ${reason.trim()}"
        )
    }

    override suspend fun getIdDocumentUrl(ownerId: String): Result<String> = runCatching {
        auth.requireRole(UserRole.ADMIN)
        db.owners.value[ownerId]?.idDocumentPath?.takeIf { it.isNotBlank() }
            ?: throw AppException("Dokumen belum diunggah.")
    }
}
