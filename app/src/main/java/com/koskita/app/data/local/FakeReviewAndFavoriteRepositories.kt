package com.koskita.app.data.local

import com.koskita.app.data.model.Favorite
import com.koskita.app.data.model.Review
import com.koskita.app.data.model.ReviewEligibility
import com.koskita.app.data.model.SurveyStatus
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.FavoriteRepository
import com.koskita.app.data.repository.ReviewRepository
import com.koskita.app.data.repository.requireRole
import com.koskita.app.utils.AppException
import com.koskita.app.utils.Formatters
import com.koskita.app.utils.Validators
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeReviewRepository(
    private val db: FakeDatabase,
    private val auth: AuthRepository
) : ReviewRepository {

    override fun observeForKos(kosId: String): Flow<List<Review>> =
        db.reviews.map { map -> map.values.filter { it.kosId == kosId }.sortedByDescending { it.createdAt } }

    override suspend fun checkEligibility(kosId: String): ReviewEligibility {
        val user = auth.currentUser.value
            ?: return ReviewEligibility(false, "Login untuk memberi ulasan.")
        if (user.role != UserRole.STUDENT) return ReviewEligibility(false, "Hanya mahasiswa penghuni yang dapat memberi ulasan.")
        if (db.reviews.value.containsKey("${kosId}_${user.id}")) {
            return ReviewEligibility(false, "Anda sudah memberi ulasan untuk kos ini.")
        }
        val survey = db.surveyRequests.value.values.firstOrNull {
            it.studentId == user.id && it.kosId == kosId &&
                it.status == SurveyStatus.COMPLETED && it.becameTenant
        } ?: return ReviewEligibility(
            false,
            "Ulasan hanya dapat diberikan oleh penghuni yang sudah survei dan dikonfirmasi pemilik."
        )
        return ReviewEligibility(true, "Anda terkonfirmasi sebagai penghuni kos ini.", survey.id)
    }

    override suspend fun submit(kosId: String, rating: Int, comment: String): Result<Unit> = runCatching {
        delay(FAKE_DELAY)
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
            createdAt = db.now()
        )
        db.reviews.update { it + (review.id to review) }
        val all = db.reviews.value.values.filter { it.kosId == kosId }
        val kos = db.kos.value[kosId] ?: return@runCatching
        db.kos.update {
            it + (kosId to kos.copy(rating = all.map { r -> r.rating }.average(), reviewCount = all.size))
        }
    }
}

class FakeFavoriteRepository(
    private val db: FakeDatabase,
    private val auth: AuthRepository
) : FavoriteRepository {

    override fun observeFavoriteIds(userId: String): Flow<Set<String>> =
        db.favorites.map { map -> map.values.filter { it.userId == userId }.map { it.kosId }.toSet() }

    override suspend fun toggle(kosId: String): Result<Boolean> = runCatching {
        val user = auth.requireRole(UserRole.STUDENT)
        val id = "${user.id}_$kosId"
        if (db.favorites.value.containsKey(id)) {
            db.favorites.update { it - id }
            false
        } else {
            db.favorites.update { it + (id to Favorite(id, user.id, kosId, db.now())) }
            true
        }
    }
}
