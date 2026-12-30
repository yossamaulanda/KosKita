package com.koskita.app.data.remote

import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.koskita.app.data.model.AppNotification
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
import com.koskita.app.data.model.enumOrDefault
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Nama koleksi Firestore. */
object Collections {
    const val USERS = "users"
    const val KOS = "kos"
    const val OWNERS = "owners"
    const val VERIFICATION = "verification"
    const val SURVEY_REQUESTS = "survey_requests"
    const val REPORTS = "reports"
    const val REVIEWS = "reviews"
    const val FAVORITES = "favorites"
    const val NOTIFICATIONS = "notifications"
    const val ID_DOCUMENTS = "id_documents"
}

private const val TAG = "KosKitaFirestore"

/** Mendengarkan perubahan query sebagai Flow. Error (mis. izin ditolak) dicatat, bukan membuat crash. */
fun Query.asFlow(): Flow<QuerySnapshot> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            Log.w(TAG, "Listener error: ${error.message}")
            return@addSnapshotListener
        }
        if (snapshot != null) trySend(snapshot)
    }
    awaitClose { registration.remove() }
}

private fun DocumentSnapshot.long(field: String): Long = getLong(field) ?: 0L
private fun DocumentSnapshot.str(field: String): String = getString(field).orEmpty()
private fun DocumentSnapshot.strings(field: String): List<String> =
    (get(field) as? List<*>)?.filterIsInstance<String>().orEmpty()

// ---------------- users ----------------
fun DocumentSnapshot.toUser() = User(
    id = id, name = str("name"), email = str("email"), phone = str("phone"),
    role = enumOrDefault(getString("role"), UserRole.STUDENT),
    isActive = getBoolean("isActive") ?: true,
    createdAt = long("createdAt"), updatedAt = long("updatedAt")
)

fun User.toMap(): Map<String, Any> = mapOf(
    "name" to name, "email" to email, "phone" to phone, "role" to role.name,
    "isActive" to isActive, "createdAt" to createdAt, "updatedAt" to updatedAt
)

// ---------------- owners ----------------
fun DocumentSnapshot.toOwner() = OwnerProfile(
    ownerId = id, fullName = str("fullName"), phone = str("phone"), address = str("address"),
    idNumberLast4 = str("idNumberLast4"), idDocumentPath = str("idDocumentPath"),
    submitted = getBoolean("submitted") ?: false,
    verificationStatus = enumOrDefault(getString("verificationStatus"), VerificationStatus.PENDING),
    rejectionReason = str("rejectionReason"),
    createdAt = long("createdAt"), updatedAt = long("updatedAt")
)

fun OwnerProfile.toMap(): Map<String, Any> = mapOf(
    "fullName" to fullName, "phone" to phone, "address" to address,
    "idNumberLast4" to idNumberLast4, "idDocumentPath" to idDocumentPath,
    "submitted" to submitted, "verificationStatus" to verificationStatus.name,
    "rejectionReason" to rejectionReason, "createdAt" to createdAt, "updatedAt" to updatedAt
)

// ---------------- kos ----------------
fun DocumentSnapshot.toKos(): Kos {
    val geo = getGeoPoint("location")
    return Kos(
        kosId = id, ownerId = str("ownerId"), ownerName = str("ownerName"),
        ownerVerified = getBoolean("ownerVerified") ?: false,
        name = str("name"), description = str("description"), address = str("address"),
        area = str("area"), campusDistance = str("campusDistance"),
        latitude = geo?.latitude ?: 0.0, longitude = geo?.longitude ?: 0.0,
        price = long("price"), type = enumOrDefault(getString("type"), KosType.CAMPUR),
        facilities = strings("facilities"), images = strings("images"),
        availableRooms = long("availableRooms").toInt(), totalRooms = long("totalRooms").toInt(),
        verificationStatus = enumOrDefault(getString("verificationStatus"), VerificationStatus.PENDING),
        rejectionReason = str("rejectionReason"), isActive = getBoolean("isActive") ?: true,
        rating = getDouble("rating") ?: 0.0, reviewCount = long("reviewCount").toInt(),
        createdAt = long("createdAt"), updatedAt = long("updatedAt")
    )
}

fun Kos.toMap(): Map<String, Any> = mapOf(
    "ownerId" to ownerId, "ownerName" to ownerName, "ownerVerified" to ownerVerified,
    "name" to name, "description" to description, "address" to address, "area" to area,
    "campusDistance" to campusDistance, "location" to GeoPoint(latitude, longitude),
    "price" to price, "type" to type.name, "facilities" to facilities, "images" to images,
    "availableRooms" to availableRooms, "totalRooms" to totalRooms,
    "verificationStatus" to verificationStatus.name, "rejectionReason" to rejectionReason,
    "isActive" to isActive, "rating" to rating, "reviewCount" to reviewCount,
    "createdAt" to createdAt, "updatedAt" to updatedAt
)

// ---------------- verification ----------------
fun DocumentSnapshot.toVerification() = VerificationRequest(
    id = id, targetType = enumOrDefault(getString("targetType"), VerificationTarget.OWNER),
    targetId = str("targetId"), ownerId = str("ownerId"), title = str("title"),
    status = enumOrDefault(getString("status"), VerificationStatus.PENDING),
    reason = str("reason"), reviewerId = str("reviewerId"),
    createdAt = long("createdAt"), updatedAt = long("updatedAt")
)

fun VerificationRequest.toMap(): Map<String, Any> = mapOf(
    "targetType" to targetType.name, "targetId" to targetId, "ownerId" to ownerId, "title" to title,
    "status" to status.name, "reason" to reason, "reviewerId" to reviewerId,
    "createdAt" to createdAt, "updatedAt" to updatedAt
)

// ---------------- survey_requests ----------------
fun DocumentSnapshot.toSurvey() = SurveyRequest(
    id = id, kosId = str("kosId"), kosName = str("kosName"), studentId = str("studentId"),
    ownerId = str("ownerId"), visitorName = str("visitorName"), phone = str("phone"),
    date = str("date"), time = str("time"),
    status = enumOrDefault(getString("status"), SurveyStatus.PENDING),
    ownerNote = str("ownerNote"), becameTenant = getBoolean("becameTenant") ?: false,
    createdAt = long("createdAt"), updatedAt = long("updatedAt")
)

fun SurveyRequest.toMap(): Map<String, Any> = mapOf(
    "kosId" to kosId, "kosName" to kosName, "studentId" to studentId, "ownerId" to ownerId,
    "visitorName" to visitorName, "phone" to phone, "date" to date, "time" to time,
    "status" to status.name, "ownerNote" to ownerNote, "becameTenant" to becameTenant,
    "createdAt" to createdAt, "updatedAt" to updatedAt
)

// ---------------- reports ----------------
fun DocumentSnapshot.toReport() = Report(
    id = id, kosId = str("kosId"), kosName = str("kosName"), reporterId = str("reporterId"),
    category = enumOrDefault(getString("category"), ReportCategory.OTHER),
    description = str("description"), evidenceUrl = str("evidenceUrl"),
    status = enumOrDefault(getString("status"), ReportStatus.PENDING),
    adminNote = str("adminNote"), createdAt = long("createdAt"), updatedAt = long("updatedAt")
)

fun Report.toMap(): Map<String, Any> = mapOf(
    "kosId" to kosId, "kosName" to kosName, "reporterId" to reporterId, "category" to category.name,
    "description" to description, "evidenceUrl" to evidenceUrl, "status" to status.name,
    "adminNote" to adminNote, "createdAt" to createdAt, "updatedAt" to updatedAt
)

// ---------------- reviews ----------------
fun DocumentSnapshot.toReview() = Review(
    id = id, kosId = str("kosId"), userId = str("userId"), surveyId = str("surveyId"),
    authorName = str("authorName"), rating = long("rating").toInt(), comment = str("comment"),
    createdAt = long("createdAt")
)

fun Review.toMap(): Map<String, Any> = mapOf(
    "kosId" to kosId, "userId" to userId, "surveyId" to surveyId, "authorName" to authorName,
    "rating" to rating, "comment" to comment, "createdAt" to createdAt
)

// ---------------- notifications ----------------
fun DocumentSnapshot.toNotification() = AppNotification(
    id = id, userId = str("userId"), title = str("title"), message = str("message"),
    isRead = getBoolean("isRead") ?: false, createdAt = long("createdAt")
)
