package com.koskita.app.utils

/**
 * Validasi input. Setiap fungsi mengembalikan pesan error, atau null bila valid.
 * Validasi yang sama dipakai di UI dan di repository (sisi data).
 */
object Validators {
    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val phoneRegex = Regex("^(\\+62|62|0)8[0-9]{7,12}$")

    fun name(value: String): String? = when {
        value.isBlank() -> "Nama wajib diisi"
        value.trim().length < 3 -> "Nama minimal 3 karakter"
        value.trim().length > 60 -> "Nama maksimal 60 karakter"
        else -> null
    }

    fun email(value: String): String? = when {
        value.isBlank() -> "Email wajib diisi"
        !emailRegex.matches(value.trim()) -> "Format email tidak valid"
        else -> null
    }

    fun phone(value: String): String? {
        val clean = value.replace(" ", "").replace("-", "")
        return when {
            clean.isBlank() -> "Nomor telepon wajib diisi"
            !phoneRegex.matches(clean) -> "Nomor telepon tidak valid (contoh: 081234567890)"
            else -> null
        }
    }

    fun password(value: String): String? = when {
        value.isEmpty() -> "Password wajib diisi"
        value.length < 8 -> "Password minimal 8 karakter"
        !value.any { it.isDigit() } || !value.any { it.isLetter() } ->
            "Password harus mengandung huruf dan angka"
        else -> null
    }

    fun loginPassword(value: String): String? =
        if (value.isEmpty()) "Password wajib diisi" else null

    fun confirmPassword(password: String, confirm: String): String? = when {
        confirm.isEmpty() -> "Konfirmasi password wajib diisi"
        password != confirm -> "Konfirmasi password tidak sama"
        else -> null
    }

    fun required(value: String, field: String, min: Int = 1, max: Int = 1000): String? = when {
        value.isBlank() -> "$field wajib diisi"
        value.trim().length < min -> "$field minimal $min karakter"
        value.trim().length > max -> "$field maksimal $max karakter"
        else -> null
    }

    fun price(value: String): String? {
        val number = value.filter { it.isDigit() }.toLongOrNull()
        return when {
            value.isBlank() -> "Harga wajib diisi"
            number == null -> "Harga harus berupa angka"
            number < 100_000 -> "Harga minimal Rp100.000"
            number > 50_000_000 -> "Harga terlalu besar"
            else -> null
        }
    }

    fun rooms(total: String, available: String): String? {
        val t = total.toIntOrNull()
        val a = available.toIntOrNull()
        return when {
            t == null || t <= 0 -> "Jumlah kamar harus lebih dari 0"
            t > 500 -> "Jumlah kamar terlalu besar"
            a == null || a < 0 -> "Kamar tersedia tidak valid"
            a > t -> "Kamar tersedia tidak boleh melebihi jumlah kamar"
            else -> null
        }
    }

    fun latitude(value: String): String? {
        if (value.isBlank()) return null
        val v = value.toDoubleOrNull() ?: return "Latitude tidak valid"
        return if (v < -90 || v > 90) "Latitude harus di antara -90 dan 90" else null
    }

    fun longitude(value: String): String? {
        if (value.isBlank()) return null
        val v = value.toDoubleOrNull() ?: return "Longitude tidak valid"
        return if (v < -180 || v > 180) "Longitude harus di antara -180 dan 180" else null
    }

    fun idNumber(value: String): String? = when {
        value.isBlank() -> "NIK wajib diisi"
        value.length != 16 || !value.all { it.isDigit() } -> "NIK harus 16 digit angka"
        else -> null
    }

    fun rating(value: Int): String? = if (value !in 1..5) "Pilih rating 1 sampai 5 bintang" else null
}
