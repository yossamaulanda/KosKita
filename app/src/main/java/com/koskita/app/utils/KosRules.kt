package com.koskita.app.utils

import com.koskita.app.data.model.Kos

/** Aturan bisnis kos yang dipakai bersama oleh repository lokal maupun Firebase. */
object KosRules {
    const val MAX_IMAGES = 5

    fun validate(kos: Kos, imageCount: Int): String? = listOfNotNull(
        Validators.required(kos.name, "Nama kos", min = 3, max = 60),
        Validators.required(kos.address, "Alamat", min = 10, max = 200),
        Validators.required(kos.area, "Area / kelurahan", min = 3, max = 40),
        Validators.required(kos.description, "Deskripsi", min = 20, max = 1000),
        if (kos.price < 100_000) "Harga minimal Rp100.000" else null,
        if (kos.totalRooms <= 0) "Jumlah kamar harus lebih dari 0" else null,
        if (kos.availableRooms !in 0..kos.totalRooms) "Kamar tersedia tidak valid" else null,
        if (kos.facilities.isEmpty()) "Pilih minimal satu fasilitas" else null,
        if (imageCount == 0) "Unggah minimal satu foto kos" else null,
        if (imageCount > MAX_IMAGES) "Maksimal $MAX_IMAGES foto" else null
    ).firstOrNull()

    /**
     * Perubahan pada identitas/lokasi/foto membuat kos harus diperiksa ulang admin,
     * agar pemilik tidak bisa mengganti isi iklan setelah lolos verifikasi.
     */
    fun needsReverification(old: Kos, new: Kos): Boolean =
        old.name != new.name || old.address != new.address || old.area != new.area ||
            old.latitude != new.latitude || old.longitude != new.longitude || old.images != new.images
}
