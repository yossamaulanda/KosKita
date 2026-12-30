package com.koskita.app.data.model

/** Koleksi: users */
data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: UserRole = UserRole.STUDENT,
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/**
 * Koleksi: owners (ID dokumen = userId pemilik).
 * Hanya pemilik terkait dan admin yang boleh membaca dokumen ini.
 * Dokumen identitas disimpan sebagai path Storage privat, bukan URL publik.
 */
data class OwnerProfile(
    val ownerId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val address: String = "",
    val idNumberLast4: String = "",
    val idDocumentPath: String = "",
    val submitted: Boolean = false,
    val verificationStatus: VerificationStatus = VerificationStatus.PENDING,
    val rejectionReason: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/** Koleksi: kos */
data class Kos(
    val kosId: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerVerified: Boolean = false,
    val name: String = "",
    val description: String = "",
    val address: String = "",
    val area: String = "",
    val campusDistance: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val price: Long = 0L,
    val type: KosType = KosType.CAMPUR,
    val facilities: List<String> = emptyList(),
    val images: List<String> = emptyList(),
    val availableRooms: Int = 0,
    val totalRooms: Int = 0,
    val verificationStatus: VerificationStatus = VerificationStatus.PENDING,
    val rejectionReason: String = "",
    val isActive: Boolean = true,
    val rating: Double = 0.0,
    val reviewCount: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    /** Lencana Terverifikasi hanya tampil untuk kos aktif yang telah diverifikasi admin. */
    val showVerifiedBadge: Boolean
        get() = isActive && verificationStatus == VerificationStatus.VERIFIED
}

/** Koleksi: verification — riwayat pengajuan & keputusan verifikasi. */
data class VerificationRequest(
    val id: String = "",
    val targetType: VerificationTarget = VerificationTarget.OWNER,
    val targetId: String = "",
    val ownerId: String = "",
    val title: String = "",
    val status: VerificationStatus = VerificationStatus.PENDING,
    val reason: String = "",
    val reviewerId: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/** Koleksi: survey_requests */
data class SurveyRequest(
    val id: String = "",
    val kosId: String = "",
    val kosName: String = "",
    val studentId: String = "",
    val ownerId: String = "",
    val visitorName: String = "",
    val phone: String = "",
    /** Format yyyy-MM-dd */
    val date: String = "",
    /** Format HH:mm */
    val time: String = "",
    val status: SurveyStatus = SurveyStatus.PENDING,
    val ownerNote: String = "",
    /** Diisi pemilik saat menandai survei selesai dan calon menjadi penghuni. */
    val becameTenant: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/** Koleksi: reports */
data class Report(
    val id: String = "",
    val kosId: String = "",
    val kosName: String = "",
    val reporterId: String = "",
    val category: ReportCategory = ReportCategory.OTHER,
    val description: String = "",
    val evidenceUrl: String = "",
    val status: ReportStatus = ReportStatus.PENDING,
    val adminNote: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/** Koleksi: reviews (ID dokumen = "{kosId}_{userId}" → satu ulasan per pengguna per kos) */
data class Review(
    val id: String = "",
    val kosId: String = "",
    val userId: String = "",
    val surveyId: String = "",
    /** Nama yang disamarkan, mis. "Yossa Y." */
    val authorName: String = "",
    val rating: Int = 0,
    val comment: String = "",
    val createdAt: Long = 0L
)

/** Koleksi: favorites (ID dokumen = "{userId}_{kosId}") */
data class Favorite(
    val id: String = "",
    val userId: String = "",
    val kosId: String = "",
    val createdAt: Long = 0L
)

/** Koleksi: notifications */
data class AppNotification(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val isRead: Boolean = false,
    val createdAt: Long = 0L
)

/** Hasil pemeriksaan kelayakan memberi ulasan. */
data class ReviewEligibility(
    val canReview: Boolean,
    val reason: String,
    val surveyId: String = ""
)

/** Daftar fasilitas standar yang dapat dipilih. */
object Facilities {
    const val WIFI = "WiFi"
    const val AC = "AC"
    const val FAN = "Kipas Angin"
    const val PRIVATE_BATH = "K. Mandi Dalam"
    const val MOTOR_PARKING = "Parkir Motor"
    const val CAR_PARKING = "Parkir Mobil"
    const val KITCHEN = "Dapur Bersama"
    const val CCTV = "CCTV 24 Jam"
    const val LAUNDRY = "Laundry"
    const val WARDROBE = "Lemari"
    const val BED = "Kasur"
    const val DESK = "Meja Belajar"

    val all = listOf(
        WIFI, AC, FAN, PRIVATE_BATH, MOTOR_PARKING, CAR_PARKING,
        KITCHEN, CCTV, LAUNDRY, WARDROBE, BED, DESK
    )
}
