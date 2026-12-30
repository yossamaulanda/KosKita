package com.koskita.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.koskita.app.data.model.Review
import com.koskita.app.data.model.ReviewEligibility
import com.koskita.app.data.model.SurveyStatus
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.ReviewRepository
import com.koskita.app.data.repository.requireRole
import com.koskita.app.utils.AppException
import com.koskita.app.utils.Formatters
import com.koskita.app.utils.Validators
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseReviewRepository(
    private val firestore: FirebaseFirestore,
    private val auth: AuthRepository
) : ReviewRepository {

    private val ref get() = firestore.collection(Collections.REVIEWS)

    override fun observeForKos(kosId: String): Flow<List<Review>> =
        ref.whereEqualTo("kosId", kosId).asFlow()
            .map { s -> s.documents.map { it.toReview() }.sortedByDescending { it.createdAt } }

    override suspend fun checkEligibility(kosId: String): ReviewEligibility {
        val user = auth.currentUser.value ?: return ReviewEligibility(false, "Login untuk memberi ulasan.")
        if (user.role != UserRole.STUDENT) {
            return ReviewEligibility(false, "Hanya mahasiswa penghuni yang dapat memberi ulasan.")
        }
        return try {
            if (ref.document("${kosId}_${user.id}").get().await().exists()) {
                return ReviewEligibility(false, "Anda sudah memberi ulasan untuk kos ini.")
            }
            val survey = firestore.collection(Collections.SURVEY_REQUESTS)
                .whereEqualTo("studentId", user.id).whereEqualTo("kosId", kosId)
                .get().await().documents.map { it.toSurvey() }
                .firstOrNull { it.status == SurveyStatus.COMPLETED && it.becameTenant }
            if (survey == null) {
                ReviewEligibility(false, "Ulasan hanya dapat diberikan oleh penghuni yang sudah survei dan dikonfirmasi pemilik.")
            } else {
                ReviewEligibility(true, "Anda terkonfirmasi sebagai penghuni kos ini.", survey.id)
            }
        } catch (e: Exception) {
            ReviewEligibility(false, "Gagal memeriksa kelayakan ulasan.")
        }
    }

    override suspend fun submit(kosId: String, rating: Int, comment: String): Result<Unit> = runCatching {
        val user = auth.requireRole(UserRole.STUDENT)
        listOfNotNull(
            Validators.rating(rating),
            Validators.required(comment, "Komentar", min = 10, max = 500)
        ).firstOrNull()?.let { throw AppException(it) }
        val eligibility = checkEligibility(kosId)
        if (!eligibility.canReview) throw AppException(eligibility.reason)

        val review = Review(
            id = "${kosId}_${user.id}", kosId = kosId, userId = user.id, surveyId = eligibility.surveyId,
            authorName = Formatters.maskName(user.name), rating = rating, comment = comment.trim(),
            createdAt = System.currentTimeMillis()
        )
        val kosRef = firestore.collection(Collections.KOS).document(kosId)
        firestore.runTransaction { tx ->
            val kos = tx.get(kosRef)
            val count = (kos.getLong("reviewCount") ?: 0L).toInt()
            val avg = kos.getDouble("rating") ?: 0.0
            val newCount = count + 1
            val newAvg = (avg * count + rating) / newCount
            tx.set(ref.document(review.id), review.toMap())
            tx.update(kosRef, mapOf("rating" to newAvg, "reviewCount" to newCount))
            Unit
        }.await()
    }
}
