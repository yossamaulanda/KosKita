package com.koskita.app.data.repository

import com.koskita.app.data.model.User
import com.koskita.app.data.model.UserRole
import com.koskita.app.utils.AppException

/**
 * Pemeriksaan hak akses di lapisan data. Ini melengkapi (bukan menggantikan)
 * Firestore Security Rules. Menyembunyikan tombol di UI saja tidak cukup.
 */
fun AuthRepository.requireUser(): User {
    val user = currentUser.value ?: throw AppException("Sesi berakhir. Silakan login kembali.")
    if (!user.isActive) throw AppException("Akun Anda sedang dinonaktifkan admin.")
    return user
}

fun AuthRepository.requireRole(vararg roles: UserRole): User {
    val user = requireUser()
    if (user.role !in roles) throw AppException("Anda tidak memiliki akses untuk tindakan ini.")
    return user
}
