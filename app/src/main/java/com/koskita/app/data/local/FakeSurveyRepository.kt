package com.koskita.app.data.local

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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeSurveyRepository(
    private val db: FakeDatabase,
    private val auth: AuthRepository,
    private val notifications: NotificationRepository
) : SurveyRepository {

    override fun observeForStudent(studentId: String): Flow<List<SurveyRequest>> =
        db.surveyRequests.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.createdAt } }

    override fun observeForOwner(ownerId: String): Flow<List<SurveyRequest>> =
        db.surveyRequests.map { map -> map.values.filter { it.ownerId == ownerId }.sortedByDescending { it.createdAt } }

    override suspend fun create(
        kosId: String,
        visitorName: String,
        phone: String,
        date: String,
        time: String
    ): Result<String> = runCatching {
        delay(FAKE_DELAY)
        val student = auth.requireRole(UserRole.STUDENT)
        listOfNotNull(
            Validators.name(visitorName), Validators.phone(phone),
            SurveyRules.validateDate(date), SurveyRules.validateTime(time)
        ).firstOrNull()?.let { throw AppException(it) }

        val kos = db.kos.value[kosId] ?: throw AppException("Kos tidak ditemukan.")
        if (!kos.isActive) throw AppException("Iklan kos ini sudah tidak aktif.")
        val hasActive = db.surveyRequests.value.values.any {
            it.studentId == student.id && it.kosId == kosId &&
                (it.status == SurveyStatus.PENDING || it.status == SurveyStatus.ACCEPTED)
        }
        if (hasActive) throw AppException("Anda masih memiliki jadwal survei aktif untuk kos ini.")

        val now = db.now()
        val request = SurveyRequest(
            id = db.newId("sv"), kosId = kosId, kosName = kos.name, studentId = student.id,
            ownerId = kos.ownerId, visitorName = visitorName.trim(), phone = phone.trim(),
            date = date, time = time, status = SurveyStatus.PENDING, createdAt = now, updatedAt = now
        )
        db.surveyRequests.update { it + (request.id to request) }
        notifications.send(
            kos.ownerId, "Permintaan survei baru",
            "${request.visitorName} ingin survei ${kos.name} pada ${Formatters.surveyDate(date)} pukul $time."
        )
        request.id
    }

    override suspend fun updateStatus(
        surveyId: String,
        status: SurveyStatus,
        note: String,
        becameTenant: Boolean
    ): Result<Unit> = runCatching {
        delay(FAKE_DELAY)
        val owner = auth.requireRole(UserRole.OWNER)
        val survey = db.surveyRequests.value[surveyId] ?: throw AppException("Permintaan survei tidak ditemukan.")
        if (survey.ownerId != owner.id) throw AppException("Permintaan survei ini bukan untuk kos Anda.")
        if (!SurveyRules.canTransition(survey.status, status)) {
            throw AppException("Status tidak dapat diubah dari ${survey.status.label} ke ${status.label}.")
        }
        if (status == SurveyStatus.REJECTED && note.isBlank()) throw AppException("Tuliskan alasan penolakan.")
        val updated = survey.copy(
            status = status, ownerNote = note.trim(),
            becameTenant = status == SurveyStatus.COMPLETED && becameTenant,
            updatedAt = db.now()
        )
        db.surveyRequests.update { it + (surveyId to updated) }
        notifications.send(
            survey.studentId, "Status survei: ${status.label}",
            "Survei ${survey.kosName} kini berstatus ${status.label}."
        )
    }
}
