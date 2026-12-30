package com.koskita.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.koskita.app.data.model.SurveyRequest
import com.koskita.app.data.model.SurveyStatus
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.NotificationRepository
import com.koskita.app.data.repository.SurveyRepository
import com.koskita.app.data.repository.requireRole
import com.koskita.app.utils.AppException
import com.koskita.app.utils.Formatters
import com.koskita.app.utils.SurveyRules
import com.koskita.app.utils.Validators
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseSurveyRepository(
    private val firestore: FirebaseFirestore,
    private val auth: AuthRepository,
    private val notifications: NotificationRepository
) : SurveyRepository {

    private val ref get() = firestore.collection(Collections.SURVEY_REQUESTS)

    override fun observeForStudent(studentId: String): Flow<List<SurveyRequest>> =
        ref.whereEqualTo("studentId", studentId).asFlow()
            .map { s -> s.documents.map { it.toSurvey() }.sortedByDescending { it.createdAt } }

    override fun observeForOwner(ownerId: String): Flow<List<SurveyRequest>> =
        ref.whereEqualTo("ownerId", ownerId).asFlow()
            .map { s -> s.documents.map { it.toSurvey() }.sortedByDescending { it.createdAt } }

    override suspend fun create(
        kosId: String,
        visitorName: String,
        phone: String,
        date: String,
        time: String
    ): Result<String> = runCatching {
        val student = auth.requireRole(UserRole.STUDENT)
        listOfNotNull(
            Validators.name(visitorName), Validators.phone(phone),
            SurveyRules.validateDate(date), SurveyRules.validateTime(time)
        ).firstOrNull()?.let { throw AppException(it) }

        val kosDoc = firestore.collection(Collections.KOS).document(kosId).get().await()
        if (!kosDoc.exists()) throw AppException("Kos tidak ditemukan.")
        val kos = kosDoc.toKos()
        if (!kos.isActive) throw AppException("Iklan kos ini sudah tidak aktif.")

        val hasActive = ref.whereEqualTo("studentId", student.id).whereEqualTo("kosId", kosId)
            .get().await().documents.any {
                val s = it.getString("status")
                s == SurveyStatus.PENDING.name || s == SurveyStatus.ACCEPTED.name
            }
        if (hasActive) throw AppException("Anda masih memiliki jadwal survei aktif untuk kos ini.")

        val now = System.currentTimeMillis()
        val doc = ref.document()
        val request = SurveyRequest(
            id = doc.id, kosId = kosId, kosName = kos.name, studentId = student.id, ownerId = kos.ownerId,
            visitorName = visitorName.trim(), phone = phone.trim(), date = date, time = time,
            status = SurveyStatus.PENDING, createdAt = now, updatedAt = now
        )
        doc.set(request.toMap()).await()
        notifications.send(
            kos.ownerId, "Permintaan survei baru",
            "${request.visitorName} ingin survei ${kos.name} pada ${Formatters.surveyDate(date)} pukul $time."
        )
        doc.id
    }

    override suspend fun updateStatus(
        surveyId: String,
        status: SurveyStatus,
        note: String,
        becameTenant: Boolean
    ): Result<Unit> = runCatching {
        val owner = auth.requireRole(UserRole.OWNER)
        val doc = ref.document(surveyId).get().await()
        if (!doc.exists()) throw AppException("Permintaan survei tidak ditemukan.")
        val survey = doc.toSurvey()
        if (survey.ownerId != owner.id) throw AppException("Permintaan survei ini bukan untuk kos Anda.")
        if (!SurveyRules.canTransition(survey.status, status)) {
            throw AppException("Status tidak dapat diubah dari ${survey.status.label} ke ${status.label}.")
        }
        if (status == SurveyStatus.REJECTED && note.isBlank()) throw AppException("Tuliskan alasan penolakan.")
        ref.document(surveyId).update(
            mapOf(
                "status" to status.name,
                "ownerNote" to note.trim(),
                "becameTenant" to (status == SurveyStatus.COMPLETED && becameTenant),
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
        notifications.send(
            survey.studentId, "Status survei: ${status.label}",
            "Survei ${survey.kosName} kini berstatus ${status.label}."
        )
    }
}
