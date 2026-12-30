package com.koskita.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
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
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseKosRepository(
    private val firestore: FirebaseFirestore,
    private val images: ImageEncoder,
    private val auth: AuthRepository,
    private val notifications: NotificationRepository
) : KosRepository {

    private val kosRef get() = firestore.collection(Collections.KOS)

    override fun observeActiveKos(): Flow<List<Kos>> =
        kosRef.whereEqualTo("isActive", true).asFlow().map { snap ->
            snap.documents.map { it.toKos() }
                .filter { it.verificationStatus != VerificationStatus.REJECTED }
                .sortedByDescending { it.createdAt }
        }

    override fun observeKos(kosId: String): Flow<Kos?> = callbackFlow {
        val reg = kosRef.document(kosId).addSnapshotListener { snap, _ ->
            trySend(snap?.takeIf { it.exists() }?.toKos())
        }
        awaitClose { reg.remove() }
    }

    override fun observeKosByOwner(ownerId: String): Flow<List<Kos>> =
        kosRef.whereEqualTo("ownerId", ownerId).asFlow()
            .map { snap -> snap.documents.map { it.toKos() }.sortedByDescending { it.createdAt } }

    override fun observeAllKos(): Flow<List<Kos>> =
        kosRef.asFlow().map { snap -> snap.documents.map { it.toKos() }.sortedByDescending { it.createdAt } }

    override suspend fun saveKos(kos: Kos, newImageUris: List<String>): Result<String> = runCatching {
        val owner = auth.requireRole(UserRole.OWNER)
        KosRules.validate(kos, kos.images.size + newImageUris.size)?.let { throw AppException(it) }
        val now = System.currentTimeMillis()
        val ownerDoc = firestore.collection(Collections.OWNERS).document(owner.id).get().await()
        val ownerVerified = ownerDoc.getString("verificationStatus") == VerificationStatus.VERIFIED.name

        val isNew = kos.kosId.isBlank()
        val docRef = if (isNew) kosRef.document() else kosRef.document(kos.kosId)
        val existing = if (isNew) null else docRef.get().await().takeIf { it.exists() }?.toKos()
            ?: throw AppException("Kos tidak ditemukan.")
        if (existing != null && existing.ownerId != owner.id) {
            throw AppException("Anda hanya dapat mengedit kos milik Anda sendiri.")
        }

        val uploaded = newImageUris.map { images.toDataUrl(it) }
        val merged = kos.copy(images = kos.images + uploaded)
        val needsReverify = existing == null || KosRules.needsReverification(existing, merged)

        val toSave = merged.copy(
            kosId = docRef.id,
            ownerId = owner.id,
            ownerName = existing?.ownerName ?: owner.name,
            ownerVerified = existing?.ownerVerified ?: ownerVerified,
            verificationStatus = if (needsReverify) VerificationStatus.PENDING else existing!!.verificationStatus,
            rejectionReason = if (needsReverify) "" else existing!!.rejectionReason,
            isActive = existing?.isActive ?: true,
            rating = existing?.rating ?: 0.0,
            reviewCount = existing?.reviewCount ?: 0,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        val batch = firestore.batch()
        batch.set(docRef, toSave.toMap())
        if (needsReverify) {
            val verRef = firestore.collection(Collections.VERIFICATION).document()
            val req = VerificationRequest(
                id = verRef.id, targetType = VerificationTarget.KOS, targetId = docRef.id,
                ownerId = owner.id, title = toSave.name, status = VerificationStatus.PENDING,
                createdAt = now, updatedAt = now
            )
            batch.set(verRef, req.toMap())
        }
        batch.commit().await()
        docRef.id
    }

    override suspend fun setVerification(kosId: String, status: VerificationStatus, reason: String): Result<Unit> = runCatching {
        val admin = auth.requireRole(UserRole.ADMIN)
        if (status == VerificationStatus.REJECTED && reason.isBlank()) throw AppException("Alasan penolakan wajib diisi.")
        val kos = kosRef.document(kosId).get().await().takeIf { it.exists() }?.toKos()
            ?: throw AppException("Kos tidak ditemukan.")
        if (kos.ownerId == admin.id) throw AppException("Tidak dapat memverifikasi kos milik sendiri.")
        if (status == VerificationStatus.VERIFIED) {
            val owner = firestore.collection(Collections.OWNERS).document(kos.ownerId).get().await()
            if (owner.getString("verificationStatus") != VerificationStatus.VERIFIED.name) {
                throw AppException("Verifikasi identitas pemilik terlebih dahulu sebelum memverifikasi kos.")
            }
        }
        val now = System.currentTimeMillis()
        val pending = firestore.collection(Collections.VERIFICATION)
            .whereEqualTo("targetId", kosId).get().await().documents
            .filter { it.getString("status") == VerificationStatus.PENDING.name }
        val batch = firestore.batch()
        batch.update(
            kosRef.document(kosId),
            mapOf("verificationStatus" to status.name, "rejectionReason" to reason.trim(), "updatedAt" to now)
        )
        pending.forEach {
            batch.update(it.reference, mapOf("status" to status.name, "reason" to reason.trim(), "reviewerId" to admin.id, "updatedAt" to now))
        }
        batch.commit().await()
        notifications.send(
            kos.ownerId, "Hasil verifikasi kos",
            if (status == VerificationStatus.VERIFIED) "${kos.name} lolos pemeriksaan dan mendapat lencana Terverifikasi."
            else "${kos.name} ditolak: ${reason.trim()}"
        )
    }

    override suspend fun setActive(kosId: String, active: Boolean, reason: String): Result<Unit> = runCatching {
        auth.requireRole(UserRole.ADMIN)
        if (!active && reason.isBlank()) throw AppException("Alasan penonaktifan wajib diisi.")
        val doc = kosRef.document(kosId).get().await()
        if (!doc.exists()) throw AppException("Kos tidak ditemukan.")
        val kos = doc.toKos()
        val update = mutableMapOf<String, Any>("isActive" to active, "updatedAt" to System.currentTimeMillis())
        if (!active) update["rejectionReason"] = reason.trim()
        kosRef.document(kosId).update(update).await()
        notifications.send(
            kos.ownerId,
            if (active) "Iklan diaktifkan kembali" else "Iklan dinonaktifkan",
            if (active) "${kos.name} kembali tampil di KosKita." else "${kos.name} dinonaktifkan admin: ${reason.trim()}"
        )
    }
}
