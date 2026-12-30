package com.koskita.app.data.model

/** Peran pengguna. ADMIN tidak bisa dipilih saat registrasi. */
enum class UserRole(val label: String) {
    STUDENT("Mahasiswa"),
    OWNER("Pemilik Kos"),
    ADMIN("Admin")
}

enum class VerificationStatus(val label: String) {
    PENDING("Menunggu Verifikasi"),
    VERIFIED("Terverifikasi"),
    REJECTED("Ditolak")
}

enum class SurveyStatus(val label: String) {
    PENDING("Menunggu"),
    ACCEPTED("Diterima"),
    REJECTED("Ditolak"),
    COMPLETED("Selesai")
}

enum class ReportStatus(val label: String) {
    PENDING("Menunggu"),
    REVIEWED("Ditinjau"),
    RESOLVED("Selesai"),
    REJECTED("Ditolak")
}

enum class KosType(val label: String) {
    PUTRA("Putra"),
    PUTRI("Putri"),
    CAMPUR("Campur")
}

enum class VerificationTarget(val label: String) {
    OWNER("Pemilik"),
    KOS("Kos")
}

enum class ReportCategory(val label: String) {
    FAKE_PHOTO("Foto palsu / tidak sesuai"),
    WRONG_ADDRESS("Alamat tidak sesuai"),
    DP_BEFORE_SURVEY("Meminta DP sebelum survei"),
    PRICE_MISMATCH("Harga tidak sesuai"),
    OWNER_UNREACHABLE("Pemilik tidak dapat dihubungi"),
    OTHER("Lainnya")
}

/** Mengubah string menjadi enum dengan nilai cadangan bila tidak dikenal. */
inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == value } ?: default
