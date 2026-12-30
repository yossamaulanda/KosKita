package com.koskita.app.data.local

import com.koskita.app.data.model.AppNotification
import com.koskita.app.data.model.Facilities
import com.koskita.app.data.model.Favorite
import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.KosType
import com.koskita.app.data.model.OwnerProfile
import com.koskita.app.data.model.Report
import com.koskita.app.data.model.ReportCategory
import com.koskita.app.data.model.ReportStatus
import com.koskita.app.data.model.Review
import com.koskita.app.data.model.SurveyRequest
import com.koskita.app.data.model.SurveyStatus
import com.koskita.app.data.model.User
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.model.VerificationRequest
import com.koskita.app.data.model.VerificationStatus
import com.koskita.app.data.model.VerificationTarget
import java.time.LocalDate

/**
 * Data demo. Akun yang bisa dipakai login:
 *  - Mahasiswa : mahasiswa@koskita.id / mahasiswa123
 *  - Pemilik   : pemilik@koskita.id   / pemilik123   (sudah terverifikasi)
 *  - Pemilik 2 : pemilik2@koskita.id  / pemilik123   (menunggu verifikasi)
 *  - Admin     : admin@koskita.id     / admin12345
 */
object DummyData {
    const val STUDENT_ID = "u_student"
    const val OWNER_ID = "u_owner1"
    const val OWNER2_ID = "u_owner2"
    const val OWNER3_ID = "u_owner3"
    const val ADMIN_ID = "u_admin"

    private fun img(id: String) =
        "https://images.unsplash.com/photo-$id?w=1080&q=80&auto=format&fit=crop"

    private val bedroom1 = img("1505693416388-ac5ce068fe85")
    private val bedroom2 = img("1522771739844-6a9f6d5f14af")
    private val bedroom3 = img("1540518614846-7eded433c457")
    private val bedroom4 = img("1631049307264-da0ec9d70304")
    private val bedroom5 = img("1616594039964-ae9021a400a0")
    private val bathroom = img("1584622650111-993a426fbf0a")
    private val kitchen = img("1484154218962-a197022b5858")
    private val building = img("1600585154340-be6161a56a0c")
    private val livingRoom = img("1522708323590-d24dbb6b0267")
    private val workspace = img("1554995207-c18c203602cb")

    /** Daftar kos contoh di sekitar Kampus Terpadu UII (dipakai mode demo dan tombol isi data contoh). */
    fun sampleKos(now: Long = System.currentTimeMillis()): List<Kos> {
        val day = 24L * 60 * 60 * 1000
        return listOf(
            Kos(
                kosId = "kos_melati", ownerId = OWNER_ID, ownerName = "Siti Rahmawati", ownerVerified = true,
                name = "Kos Melati Putri",
                description = "Kos khusus putri yang tenang dan bersih, 5 menit jalan kaki ke Kampus Terpadu UII. Penjaga kos tinggal di lokasi, akses pintu utama memakai kartu, dan tamu pria hanya sampai ruang tamu.",
                address = "Jl. Kaliurang Km 14,5, Gg. Melati No. 7, Sardonoharjo, Ngaglik, Sleman", area = "Sardonoharjo", campusDistance = "300 m ke Kampus Terpadu UII",
                latitude = -7.6852, longitude = 110.4098, price = 1_300_000, type = KosType.PUTRI,
                facilities = listOf(Facilities.WIFI, Facilities.AC, Facilities.PRIVATE_BATH, Facilities.MOTOR_PARKING, Facilities.KITCHEN, Facilities.CCTV, Facilities.WARDROBE, Facilities.DESK),
                images = listOf(bedroom1, bathroom, building, workspace),
                availableRooms = 2, totalRooms = 12, verificationStatus = VerificationStatus.VERIFIED,
                isActive = true, rating = 4.8, reviewCount = 3, createdAt = now - 110 * day, updatedAt = now - 20 * day
            ),
            Kos(
                kosId = "kos_griya", ownerId = OWNER_ID, ownerName = "Siti Rahmawati", ownerVerified = true,
                name = "Griya Pandanaran",
                description = "Kos campur dengan lantai terpisah untuk putra dan putri. Ada ruang belajar bersama dan dapur lengkap.",
                address = "Jl. Pandanaran No. 21, Jakal Km 12,5, Sardonoharjo, Ngaglik, Sleman", area = "Pandanaran", campusDistance = "1,5 km ke Kampus Terpadu UII",
                latitude = -7.6960, longitude = 110.4135, price = 1_100_000, type = KosType.CAMPUR,
                facilities = listOf(Facilities.WIFI, Facilities.FAN, Facilities.MOTOR_PARKING, Facilities.KITCHEN, Facilities.LAUNDRY, Facilities.BED),
                images = listOf(bedroom2, kitchen, livingRoom),
                availableRooms = 4, totalRooms = 20, verificationStatus = VerificationStatus.VERIFIED,
                isActive = true, rating = 4.5, reviewCount = 2, createdAt = now - 100 * day, updatedAt = now - 15 * day
            ),
            Kos(
                kosId = "kos_cendana", ownerId = OWNER_ID, ownerName = "Siti Rahmawati", ownerVerified = true,
                name = "Kos Cendana Putra",
                description = "Kos putra hemat dengan kamar luas di daerah Besi. Cocok untuk mahasiswa yang membawa motor; 5 menit ke kampus lewat Jakal.",
                address = "Jl. Besi–Jangkang No. 12, Sukoharjo, Ngaglik, Sleman", area = "Besi", campusDistance = "2 km ke Kampus Terpadu UII",
                latitude = -7.6985, longitude = 110.4180, price = 750_000, type = KosType.PUTRA,
                facilities = listOf(Facilities.WIFI, Facilities.FAN, Facilities.MOTOR_PARKING, Facilities.CCTV, Facilities.BED, Facilities.WARDROBE),
                images = listOf(bedroom3, building),
                availableRooms = 0, totalRooms = 10, verificationStatus = VerificationStatus.VERIFIED,
                isActive = true, rating = 4.0, reviewCount = 1, createdAt = now - 95 * day, updatedAt = now - 30 * day
            ),
            Kos(
                kosId = "kos_sakura", ownerId = OWNER2_ID, ownerName = "Budi Santoso", ownerVerified = false,
                name = "Degolan Residence",
                description = "Kos eksklusif dengan AC, kamar mandi dalam, dan parkir mobil di Degolan, timur Kampus Terpadu UII. Baru dibuka tahun ini.",
                address = "Dusun Degolan RT 03, Umbulmartani, Ngemplak, Sleman", area = "Degolan", campusDistance = "1 km ke Kampus Terpadu UII",
                latitude = -7.6830, longitude = 110.4195, price = 1_650_000, type = KosType.CAMPUR,
                facilities = listOf(Facilities.WIFI, Facilities.AC, Facilities.PRIVATE_BATH, Facilities.CAR_PARKING, Facilities.MOTOR_PARKING, Facilities.CCTV, Facilities.LAUNDRY),
                images = listOf(bedroom4, bathroom),
                availableRooms = 6, totalRooms = 15, verificationStatus = VerificationStatus.PENDING,
                isActive = true, createdAt = now - 8 * day, updatedAt = now - 8 * day
            ),
            Kos(
                kosId = "kos_tubagus", ownerId = OWNER2_ID, ownerName = "Budi Santoso", ownerVerified = false,
                name = "Kos Lodadi Asri",
                description = "Kos putri dengan taman kecil dan suasana pedesaan yang asri di Lodadi.",
                address = "Dusun Lodadi No. 5, Umbulmartani, Ngemplak, Sleman", area = "Lodadi", campusDistance = "800 m ke Kampus Terpadu UII",
                latitude = -7.6800, longitude = 110.4150, price = 950_000, type = KosType.PUTRI,
                facilities = listOf(Facilities.WIFI, Facilities.FAN, Facilities.KITCHEN, Facilities.WARDROBE),
                images = listOf(bedroom5),
                availableRooms = 3, totalRooms = 8, verificationStatus = VerificationStatus.PENDING,
                isActive = true, createdAt = now - 7 * day, updatedAt = now - 7 * day
            ),
            Kos(
                kosId = "kos_murah", ownerId = OWNER3_ID, ownerName = "Andi Wijaya", ownerVerified = false,
                name = "Kos Murah Jakal 14",
                description = "Kamar luas full AC hanya 450 ribu! Transfer DP dulu untuk booking, kamar cepat habis.",
                address = "Jalan Kaliurang Km 14, Sleman", area = "Sardonoharjo", campusDistance = "500 m ke Kampus Terpadu UII",
                latitude = -7.6880, longitude = 110.4090, price = 400_000, type = KosType.CAMPUR,
                facilities = listOf(Facilities.WIFI, Facilities.AC, Facilities.PRIVATE_BATH),
                images = listOf(bedroom1),
                availableRooms = 5, totalRooms = 5, verificationStatus = VerificationStatus.PENDING,
                isActive = true, createdAt = now - 2 * day, updatedAt = now - 2 * day
            )
        )
    }

    fun seed(db: FakeDatabase) {
        val day = 24L * 60 * 60 * 1000
        val now = System.currentTimeMillis()

        // ---------- users ----------
        val users = listOf(
            User(STUDENT_ID, "Rina Lestari", "mahasiswa@koskita.id", "081234567890", UserRole.STUDENT, true, now - 40 * day, now - 40 * day),
            User("u_student2", "Dimas Pratama", "dimas@koskita.id", "081298765432", UserRole.STUDENT, true, now - 90 * day, now - 90 * day),
            User(OWNER_ID, "Siti Rahmawati", "pemilik@koskita.id", "081311112222", UserRole.OWNER, true, now - 120 * day, now - 120 * day),
            User(OWNER2_ID, "Budi Santoso", "pemilik2@koskita.id", "081322223333", UserRole.OWNER, true, now - 10 * day, now - 10 * day),
            User(OWNER3_ID, "Andi Wijaya", "andi.kos@koskita.id", "081344445555", UserRole.OWNER, true, now - 3 * day, now - 3 * day),
            User(ADMIN_ID, "Admin KosKita", "admin@koskita.id", "081200000000", UserRole.ADMIN, true, now - 200 * day, now - 200 * day)
        )
        db.users.value = users.associateBy { it.id }
        db.credentials["mahasiswa@koskita.id"] = FakeDatabase.Credential(STUDENT_ID, FakeDatabase.hash("mahasiswa@koskita.id", "mahasiswa123"))
        db.credentials["dimas@koskita.id"] = FakeDatabase.Credential("u_student2", FakeDatabase.hash("dimas@koskita.id", "mahasiswa123"))
        db.credentials["pemilik@koskita.id"] = FakeDatabase.Credential(OWNER_ID, FakeDatabase.hash("pemilik@koskita.id", "pemilik123"))
        db.credentials["pemilik2@koskita.id"] = FakeDatabase.Credential(OWNER2_ID, FakeDatabase.hash("pemilik2@koskita.id", "pemilik123"))
        db.credentials["andi.kos@koskita.id"] = FakeDatabase.Credential(OWNER3_ID, FakeDatabase.hash("andi.kos@koskita.id", "pemilik123"))
        db.credentials["admin@koskita.id"] = FakeDatabase.Credential(ADMIN_ID, FakeDatabase.hash("admin@koskita.id", "admin12345"))

        // ---------- owners ----------
        db.owners.value = listOf(
            OwnerProfile(OWNER_ID, "Siti Rahmawati", "081311112222", "Jl. Kaliurang Km 14,5, Ngaglik, Sleman", "4821", "demo/ktp_siti.jpg", true, VerificationStatus.VERIFIED, "", now - 120 * day, now - 100 * day),
            OwnerProfile(OWNER2_ID, "Budi Santoso", "081322223333", "Dusun Degolan, Umbulmartani, Ngemplak, Sleman", "1937", "demo/ktp_budi.jpg", true, VerificationStatus.PENDING, "", now - 9 * day, now - 9 * day),
            OwnerProfile(OWNER3_ID, "Andi Wijaya", "081344445555", "", "", "", false, VerificationStatus.PENDING, "", now - 3 * day, now - 3 * day)
        ).associateBy { it.ownerId }

        // ---------- kos ----------
        val kosList = sampleKos(now)
        db.kos.value = kosList.associateBy { it.kosId }

        // ---------- verification ----------
        db.verification.value = listOf(
            VerificationRequest("ver_owner1", VerificationTarget.OWNER, OWNER_ID, OWNER_ID, "Siti Rahmawati", VerificationStatus.VERIFIED, "", ADMIN_ID, now - 118 * day, now - 100 * day),
            VerificationRequest("ver_owner2", VerificationTarget.OWNER, OWNER2_ID, OWNER2_ID, "Budi Santoso", VerificationStatus.PENDING, "", "", now - 9 * day, now - 9 * day),
            VerificationRequest("ver_kos_sakura", VerificationTarget.KOS, "kos_sakura", OWNER2_ID, "Degolan Residence", VerificationStatus.PENDING, "", "", now - 8 * day, now - 8 * day),
            VerificationRequest("ver_kos_tubagus", VerificationTarget.KOS, "kos_tubagus", OWNER2_ID, "Kos Lodadi Asri", VerificationStatus.PENDING, "", "", now - 7 * day, now - 7 * day),
            VerificationRequest("ver_kos_murah", VerificationTarget.KOS, "kos_murah", OWNER3_ID, "Kos Murah Jakal 14", VerificationStatus.PENDING, "", "", now - 2 * day, now - 2 * day)
        ).associateBy { it.id }

        // ---------- survey_requests ----------
        val today = LocalDate.now()
        db.surveyRequests.value = listOf(
            SurveyRequest("sv_1", "kos_melati", "Kos Melati Putri", STUDENT_ID, OWNER_ID, "Rina Lestari", "081234567890", today.plusDays(2).toString(), "10:30", SurveyStatus.PENDING, "", false, now - 1 * day, now - 1 * day),
            SurveyRequest("sv_2", "kos_griya", "Griya Pandanaran", STUDENT_ID, OWNER_ID, "Rina Lestari", "081234567890", today.plusDays(1).toString(), "13:00", SurveyStatus.ACCEPTED, "Silakan datang, hubungi penjaga di pos depan.", false, now - 3 * day, now - 2 * day),
            SurveyRequest("sv_3", "kos_cendana", "Kos Cendana Putra", STUDENT_ID, OWNER_ID, "Rina Lestari", "081234567890", today.minusDays(30).toString(), "09:00", SurveyStatus.COMPLETED, "Survei selesai, sudah menjadi penghuni.", true, now - 35 * day, now - 29 * day),
            SurveyRequest("sv_4", "kos_melati", "Kos Melati Putri", "u_student2", OWNER_ID, "Dimas Pratama", "081298765432", today.plusDays(3).toString(), "15:00", SurveyStatus.PENDING, "", false, now - 6 * 3600_000L, now - 6 * 3600_000L)
        ).associateBy { it.id }

        // ---------- reviews ----------
        db.reviews.value = listOf(
            Review("kos_melati_u_r1", "kos_melati", "u_r1", "", "Nadia P.", 5, "Bersih, aman, dan ibu kos responsif. Foto di aplikasi sama persis dengan kondisi asli.", now - 60 * day),
            Review("kos_melati_u_r2", "kos_melati", "u_r2", "", "Aulia R.", 5, "Dekat kampus, WiFi kencang. Survei dulu sebelum bayar DP, prosesnya jelas.", now - 45 * day),
            Review("kos_melati_u_r3", "kos_melati", "u_r3", "", "Salsa M.", 4, "Nyaman, hanya dapur bersama agak ramai di jam makan malam.", now - 20 * day),
            Review("kos_griya_u_r4", "kos_griya", "u_r4", "", "Fajar H.", 5, "Ruang belajar bersama sangat membantu saat ujian.", now - 50 * day),
            Review("kos_griya_u_r5", "kos_griya", "u_r5", "", "Putri A.", 4, "Harga sesuai fasilitas. Parkir motor cukup luas.", now - 25 * day),
            Review("kos_cendana_u_r6", "kos_cendana", "u_r6", "", "Rizky S.", 4, "Kamar luas, cocok untuk yang hemat.", now - 70 * day)
        ).associateBy { it.id }

        // ---------- reports ----------
        db.reports.value = listOf(
            Report("rp_1", "kos_murah", "Kos Murah Jakal 14", "u_student2", ReportCategory.DP_BEFORE_SURVEY, "Pemilik meminta transfer DP Rp500.000 sebelum saya boleh melihat kamar. Alamat juga tidak jelas.", "", ReportStatus.PENDING, "", now - 1 * day, now - 1 * day)
        ).associateBy { it.id }

        // ---------- favorites ----------
        db.favorites.value = listOf(
            Favorite("${STUDENT_ID}_kos_melati", STUDENT_ID, "kos_melati", now - 5 * day)
        ).associateBy { it.id }

        // ---------- notifications ----------
        db.notifications.value = listOf(
            AppNotification("nt_1", STUDENT_ID, "Survei diterima", "Survei Griya Pandanaran telah diterima pemilik.", false, now - 2 * day),
            AppNotification("nt_2", OWNER_ID, "Permintaan survei baru", "Dimas Pratama ingin survei Kos Melati Putri.", false, now - 6 * 3600_000L)
        ).associateBy { it.id }
    }
}
