package com.koskita.app.data.local

import com.koskita.app.data.model.AppNotification
import com.koskita.app.data.model.Favorite
import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.OwnerProfile
import com.koskita.app.data.model.Report
import com.koskita.app.data.model.Review
import com.koskita.app.data.model.SurveyRequest
import com.koskita.app.data.model.User
import com.koskita.app.data.model.VerificationRequest
import kotlinx.coroutines.flow.MutableStateFlow
import java.security.MessageDigest
import java.util.UUID

/**
 * Basis data dalam memori untuk mode demo (tanpa Firebase).
 * Struktur koleksinya sama dengan Firestore. Data kembali ke kondisi awal saat aplikasi ditutup.
 */
class FakeDatabase {
    val users = MutableStateFlow<Map<String, User>>(emptyMap())
    val owners = MutableStateFlow<Map<String, OwnerProfile>>(emptyMap())
    val kos = MutableStateFlow<Map<String, Kos>>(emptyMap())
    val verification = MutableStateFlow<Map<String, VerificationRequest>>(emptyMap())
    val surveyRequests = MutableStateFlow<Map<String, SurveyRequest>>(emptyMap())
    val reports = MutableStateFlow<Map<String, Report>>(emptyMap())
    val reviews = MutableStateFlow<Map<String, Review>>(emptyMap())
    val favorites = MutableStateFlow<Map<String, Favorite>>(emptyMap())
    val notifications = MutableStateFlow<Map<String, AppNotification>>(emptyMap())

    /**
     * Pengganti Firebase Auth pada mode demo: menyimpan HASH password (bukan teks asli).
     * Pada mode Firebase, password sepenuhnya dikelola Firebase Authentication.
     */
    val credentials = mutableMapOf<String, Credential>()

    data class Credential(val userId: String, val passwordHash: String)

    init {
        DummyData.seed(this)
    }

    fun newId(prefix: String): String = prefix + "_" + UUID.randomUUID().toString().take(8)

    fun now(): Long = System.currentTimeMillis()

    companion object {
        fun hash(email: String, password: String): String {
            val bytes = MessageDigest.getInstance("SHA-256")
                .digest("${email.lowercase()}::$password".toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
