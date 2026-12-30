package com.koskita.app

import com.koskita.app.data.local.DummyData
import com.koskita.app.data.local.FakeAuthRepository
import com.koskita.app.data.local.FakeDatabase
import com.koskita.app.data.local.FakeKosRepository
import com.koskita.app.data.local.FakeNotificationRepository
import com.koskita.app.data.local.FakeOwnerRepository
import com.koskita.app.data.local.FakeReportRepository
import com.koskita.app.data.local.FakeReviewRepository
import com.koskita.app.data.local.FakeSurveyRepository
import com.koskita.app.data.model.ReportCategory
import com.koskita.app.data.model.ReportStatus
import com.koskita.app.data.model.SurveyStatus
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.model.VerificationStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Menguji aturan hak akses di lapisan data (mode demo). */
class AccessControlTest {
    private lateinit var db: FakeDatabase
    private lateinit var auth: FakeAuthRepository
    private lateinit var kos: FakeKosRepository
    private lateinit var owners: FakeOwnerRepository
    private lateinit var surveys: FakeSurveyRepository
    private lateinit var reports: FakeReportRepository
    private lateinit var reviews: FakeReviewRepository

    @Before fun setUp() {
        db = FakeDatabase()
        auth = FakeAuthRepository(db)
        val notif = FakeNotificationRepository(db)
        kos = FakeKosRepository(db, auth, notif)
        owners = FakeOwnerRepository(db, auth, notif)
        surveys = FakeSurveyRepository(db, auth, notif)
        reports = FakeReportRepository(db, auth, notif)
        reviews = FakeReviewRepository(db, auth)
    }

    private suspend fun loginStudent() = auth.login("mahasiswa@koskita.id", "mahasiswa123").getOrThrow()
    private suspend fun loginOwner() = auth.login("pemilik@koskita.id", "pemilik123").getOrThrow()
    private suspend fun loginOwner2() = auth.login("pemilik2@koskita.id", "pemilik123").getOrThrow()
    private suspend fun loginAdmin() = auth.login("admin@koskita.id", "admin12345").getOrThrow()

    @Test fun wrongPasswordFails() = runTest {
        assertTrue(auth.login("mahasiswa@koskita.id", "salah12345").isFailure)
    }

    @Test fun cannotRegisterAsAdmin() = runTest {
        val r = auth.register("Penyusup", "x@koskita.id", "081234567890", "rahasia123", UserRole.ADMIN)
        assertTrue(r.isFailure)
    }

    @Test fun studentCannotVerifyKos() = runTest {
        loginStudent()
        assertTrue(kos.setVerification("kos_sakura", VerificationStatus.VERIFIED, "").isFailure)
    }

    @Test fun ownerCannotVerifyOwnKos() = runTest {
        loginOwner2()
        assertTrue(kos.setVerification("kos_sakura", VerificationStatus.VERIFIED, "").isFailure)
        assertEquals(VerificationStatus.PENDING, db.kos.value["kos_sakura"]!!.verificationStatus)
    }

    @Test fun ownerCannotEditOthersKos() = runTest {
        loginOwner()
        val other = db.kos.value["kos_sakura"]!!
        assertTrue(kos.saveKos(other.copy(price = 500_000), emptyList()).isFailure)
    }

    @Test fun ownerEditKeepsVerificationButAddressChangeResetsIt() = runTest {
        loginOwner()
        val melati = db.kos.value["kos_melati"]!!
        kos.saveKos(melati.copy(availableRooms = 1), emptyList()).getOrThrow()
        assertEquals(VerificationStatus.VERIFIED, db.kos.value["kos_melati"]!!.verificationStatus)
        kos.saveKos(db.kos.value["kos_melati"]!!.copy(address = "Jl. Kaliurang Km 13, Sleman"), emptyList()).getOrThrow()
        assertEquals(VerificationStatus.PENDING, db.kos.value["kos_melati"]!!.verificationStatus)
    }

    @Test fun adminCannotVerifyKosBeforeOwnerVerified() = runTest {
        loginAdmin()
        assertTrue(kos.setVerification("kos_sakura", VerificationStatus.VERIFIED, "").isFailure)
        owners.setOwnerVerification(DummyData.OWNER2_ID, VerificationStatus.VERIFIED, "").getOrThrow()
        kos.setVerification("kos_sakura", VerificationStatus.VERIFIED, "").getOrThrow()
        assertTrue(db.kos.value["kos_sakura"]!!.showVerifiedBadge)
    }

    @Test fun onlyAdminCanUpdateReport() = runTest {
        loginStudent()
        assertTrue(reports.updateStatus("rp_1", ReportStatus.RESOLVED, "ok").isFailure)
        loginAdmin()
        assertTrue(reports.updateStatus("rp_1", ReportStatus.RESOLVED, "Iklan diperiksa").isSuccess)
    }

    @Test fun studentCanReport() = runTest {
        loginStudent()
        val r = reports.create("kos_murah", ReportCategory.DP_BEFORE_SURVEY, "Diminta transfer DP sebelum survei kamar.", null)
        assertTrue(r.isSuccess)
    }

    @Test fun ownerCannotProcessSurveyOfOtherOwner() = runTest {
        loginOwner2()
        assertTrue(surveys.updateStatus("sv_1", SurveyStatus.ACCEPTED, "").isFailure)
    }

    @Test fun surveyTransitionEnforced() = runTest {
        loginOwner()
        assertTrue(surveys.updateStatus("sv_1", SurveyStatus.COMPLETED, "").isFailure)
        assertTrue(surveys.updateStatus("sv_1", SurveyStatus.ACCEPTED, "").isSuccess)
    }

    @Test fun reviewRequiresCompletedTenantSurvey() = runTest {
        loginStudent()
        assertFalse(reviews.checkEligibility("kos_melati").canReview)
        assertTrue(reviews.submit("kos_melati", 5, "Bagus sekali kosnya!").isFailure)
        assertTrue(reviews.checkEligibility("kos_cendana").canReview)
        assertTrue(reviews.submit("kos_cendana", 5, "Kamar luas dan bersih.").isSuccess)
        // Tidak boleh mengulas dua kali.
        assertTrue(reviews.submit("kos_cendana", 4, "Ulasan kedua yang sama.").isFailure)
    }

    @Test fun inactiveKosHiddenFromPublicList() = runTest {
        loginAdmin()
        kos.setActive("kos_murah", false, "Iklan palsu").getOrThrow()
        assertFalse(db.kos.value["kos_murah"]!!.isActive)
    }
}
