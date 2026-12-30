package com.koskita.app.data.repository

import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.VerificationStatus
import kotlinx.coroutines.flow.Flow

interface KosRepository {
    /** Kos aktif yang boleh tampil ke publik. */
    fun observeActiveKos(): Flow<List<Kos>>

    fun observeKos(kosId: String): Flow<Kos?>

    fun observeKosByOwner(ownerId: String): Flow<List<Kos>>

    /** Seluruh kos termasuk nonaktif (khusus admin). */
    fun observeAllKos(): Flow<List<Kos>>

    /**
     * Membuat atau memperbarui kos milik pemilik yang sedang login.
     * [newImageUris] adalah foto baru dari galeri yang akan diunggah.
     * Mengembalikan kosId.
     */
    suspend fun saveKos(kos: Kos, newImageUris: List<String>): Result<String>

    /** Khusus admin. */
    suspend fun setVerification(kosId: String, status: VerificationStatus, reason: String): Result<Unit>

    /** Khusus admin: menonaktifkan / mengaktifkan iklan. */
    suspend fun setActive(kosId: String, active: Boolean, reason: String): Result<Unit>
}
