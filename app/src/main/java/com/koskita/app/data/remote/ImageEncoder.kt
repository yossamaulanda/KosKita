package com.koskita.app.data.remote

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.koskita.app.utils.AppException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Mengecilkan foto dari galeri lalu mengubahnya menjadi data URL (base64 JPEG)
 * agar bisa disimpan langsung di Firestore.
 *
 * Alasan: sejak Oktober 2024 Cloud Storage for Firebase mewajibkan paket Blaze
 * (berbayar/butuh kartu kredit). Dengan cara ini KosKita tetap berjalan di paket
 * gratis Spark. Foto dibatasi ±720 px dan kualitas JPEG 60 (±50–90 KB per foto),
 * sehingga satu dokumen kos dengan maks. 5 foto tetap di bawah batas 1 MiB Firestore.
 */
class ImageEncoder(private val resolver: ContentResolver) {

    suspend fun toDataUrl(uri: String, maxSize: Int = 720, quality: Int = 60): String =
        withContext(Dispatchers.IO) {
            // Sudah berupa data URL / URL internet: tidak perlu diproses lagi.
            if (uri.startsWith("data:") || uri.startsWith("http")) return@withContext uri
            val source = Uri.parse(uri)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw AppException("Gambar tidak dapat dibaca.")

            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxSize && bounds.outHeight / (sample * 2) >= maxSize) sample *= 2
            val decoded = resolver.openInputStream(source)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: throw AppException("Gambar tidak dapat dibaca.")

            val scale = min(1f, maxSize.toFloat() / max(decoded.width, decoded.height))
            val bitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt(), (decoded.height * scale).toInt(), true)
            } else decoded

            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }
}
