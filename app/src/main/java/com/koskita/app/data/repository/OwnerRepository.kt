package com.koskita.app.data.repository

import com.koskita.app.data.model.OwnerProfile
import com.koskita.app.data.model.VerificationRequest
import com.koskita.app.data.model.VerificationStatus
import kotlinx.coroutines.flow.Flow

interface OwnerRepository {
    fun observeOwner(ownerId: String): Flow<OwnerProfile?>

    /** Pemilik mengirim data diri + foto KTP untuk diverifikasi admin. */
    suspend fun submitVerification(
        fullName: String,
        phone: String,
        address: String,
        idNumber: String,
        idDocumentUri: String
    ): Result<Unit>

    /** Khusus admin. */
    fun observeAllOwners(): Flow<List<OwnerProfile>>

    /** Khusus admin. */
    fun observeVerificationRequests(): Flow<List<VerificationRequest>>

    /** Khusus admin. */
    suspend fun setOwnerVerification(ownerId: String, status: VerificationStatus, reason: String): Result<Unit>

    /** Khusus admin: mengambil tautan sementara ke dokumen identitas privat. */
    suspend fun getIdDocumentUrl(ownerId: String): Result<String>
}
