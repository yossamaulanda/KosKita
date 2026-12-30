package com.koskita.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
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
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseOwnerRepository(
    private val firestore: FirebaseFirestore,
    private val images: ImageEncoder,
    private val auth: AuthRepository,
    private val notifications: NotificationRepository
) : OwnerRepository {

    private val ownersRef get() = firestore.collection(Collections.OWNERS)

    override fun observeOwner(ownerId: String): Flow<OwnerProfile?> = callbackFlow {
        val reg = ownersRef.document(ownerId).addSnapshotListener { snap, _ ->
            trySend(snap?.takeIf { it.exists() }?.toOwner())
        }
        awaitClose { reg.remove() }
    }

    override suspend fun submitVerification(
        fullName: String,
        phone: String,
        address: String,
        idNumber: String,
        idDocumentUri: String
    ): Result<Unit> = runCatching {
        val owner = auth.requireRole(UserRole.OWNER)
        listOfNotNull(
            Validators.name(fullName), Validators.phone(phone),
            Validators.required(address, "Alamat", min = 10, max = 200),
            Validators.idNumber(idNumber),
            if (idDocumentUri.isBlank()) "Foto KTP wajib diunggah" else null
        ).firstOrNull()?.let { throw AppException(it) }

        val existing = ownersRef.document(owner.id).get().await().takeIf { it.exists() }?.toOwner()
        if (existing?.verificationStatus == VerificationStatus.VERIFIED) throw AppException("Identitas Anda sudah terverifikasi.")

        val now = System.currentTimeMillis()
        // Foto KTP disimpan di koleksi privat id_documents/{ownerId}:
        // hanya pemilik (tulis) dan admin (baca) — lihat firestore.rules.
        val docData = images.toDataUrl(idDocumentUri, maxSize = 1000, quality = 70)
        val path = "${Collections.ID_DOCUMENTS}/${owner.id}"

        val profile = OwnerProfile(
            ownerId = owner.id, fullName = fullName.trim(), phone = phone.trim(), address = address.trim(),
            idNumberLast4 = idNumber.takeLast(4), idDocumentPath = path, submitted = true,
            verificationStatus = VerificationStatus.PENDING, rejectionReason = "",
            createdAt = existing?.createdAt ?: now, updatedAt = now
        )
        val verRef = firestore.collection(Collections.VERIFICATION).document()
        val req = VerificationRequest(
            id = verRef.id, targetType = VerificationTarget.OWNER, targetId = owner.id, ownerId = owner.id,
            title = profile.fullName, status = VerificationStatus.PENDING, createdAt = now, updatedAt = now
        )
        val batch = firestore.batch()
        batch.set(
            firestore.collection(Collections.ID_DOCUMENTS).document(owner.id),
            mapOf("ownerId" to owner.id, "image" to docData, "updatedAt" to now)
        )
        batch.set(ownersRef.document(owner.id), profile.toMap())
        batch.set(verRef, req.toMap())
        batch.commit().await()
    }

    override fun observeAllOwners(): Flow<List<OwnerProfile>> =
        ownersRef.asFlow().map { s -> s.documents.map { it.toOwner() }.sortedByDescending { it.updatedAt } }

    override fun observeVerificationRequests(): Flow<List<VerificationRequest>> =
        firestore.collection(Collections.VERIFICATION).asFlow()
            .map { s -> s.documents.map { it.toVerification() }.sortedByDescending { it.createdAt } }

    override suspend fun setOwnerVerification(ownerId: String, status: VerificationStatus, reason: String): Result<Unit> = runCatching {
        val admin = auth.requireRole(UserRole.ADMIN)
        if (ownerId == admin.id) throw AppException("Tidak dapat memverifikasi diri sendiri.")
        if (status == VerificationStatus.REJECTED && reason.isBlank()) throw AppException("Alasan penolakan wajib diisi.")
        val profile = ownersRef.document(ownerId).get().await().takeIf { it.exists() }?.toOwner()
            ?: throw AppException("Data pemilik tidak ditemukan.")
        if (!profile.submitted) throw AppException("Pemilik belum mengirim dokumen identitas.")

        val now = System.currentTimeMillis()
        val verified = status == VerificationStatus.VERIFIED
        val pending = firestore.collection(Collections.VERIFICATION).whereEqualTo("targetId", ownerId)
            .get().await().documents.filter { it.getString("status") == VerificationStatus.PENDING.name }
        val ownedKos = firestore.collection(Collections.KOS).whereEqualTo("ownerId", ownerId).get().await().documents

        val batch = firestore.batch()
        batch.update(
            ownersRef.document(ownerId),
            mapOf("verificationStatus" to status.name, "rejectionReason" to reason.trim(), "updatedAt" to now)
        )
        pending.forEach {
            batch.update(it.reference, mapOf("status" to status.name, "reason" to reason.trim(), "reviewerId" to admin.id, "updatedAt" to now))
        }
        ownedKos.forEach { batch.update(it.reference, mapOf("ownerVerified" to verified)) }
        batch.commit().await()
        notifications.send(
            ownerId, "Hasil verifikasi identitas",
            if (verified) "Identitas Anda telah diverifikasi admin KosKita."
            else "Verifikasi identitas ditolak: ${reason.trim()}"
        )
    }

    override suspend fun getIdDocumentUrl(ownerId: String): Result<String> = runCatching {
        auth.requireRole(UserRole.ADMIN)
        val image = firestore.collection(Collections.ID_DOCUMENTS).document(ownerId).get().await().getString("image")
        if (image.isNullOrBlank()) throw AppException("Dokumen belum diunggah.")
        image
    }
}
