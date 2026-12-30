package com.koskita.app.utils

/** Kesalahan yang pesannya aman ditampilkan langsung ke pengguna. */
class AppException(message: String) : Exception(message)

/** Pesan error yang ramah pengguna. */
fun Throwable.userMessage(): String = when (this) {
    is AppException -> message ?: "Terjadi kesalahan."
    else -> message?.takeIf { it.isNotBlank() } ?: "Terjadi kesalahan. Coba lagi."
}
