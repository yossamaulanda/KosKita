package com.koskita.app.di

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.koskita.app.data.local.AppPreferences
import com.koskita.app.data.remote.FirebaseAuthRepository
import com.koskita.app.data.remote.FirebaseFavoriteRepository
import com.koskita.app.data.remote.FirebaseKosRepository
import com.koskita.app.data.remote.FirebaseNotificationRepository
import com.koskita.app.data.remote.FirebaseOwnerRepository
import com.koskita.app.data.remote.FirebaseReportRepository
import com.koskita.app.data.remote.FirebaseReviewRepository
import com.koskita.app.data.remote.FirebaseSurveyRepository
import com.koskita.app.data.remote.FirebaseUserRepository
import com.koskita.app.data.remote.ImageEncoder
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.FavoriteRepository
import com.koskita.app.data.repository.KosRepository
import com.koskita.app.data.repository.NotificationRepository
import com.koskita.app.data.repository.OwnerRepository
import com.koskita.app.data.repository.ReportRepository
import com.koskita.app.data.repository.ReviewRepository
import com.koskita.app.data.repository.SurveyRepository
import com.koskita.app.data.repository.UserRepository

/**
 * Dependency injection sederhana (manual). Seluruh data memakai Firebase
 * (Authentication + Cloud Firestore).
 */
interface AppContainer {
    val preferences: AppPreferences
    val authRepository: AuthRepository
    val userRepository: UserRepository
    val kosRepository: KosRepository
    val ownerRepository: OwnerRepository
    val surveyRepository: SurveyRepository
    val reportRepository: ReportRepository
    val reviewRepository: ReviewRepository
    val favoriteRepository: FavoriteRepository
    val notificationRepository: NotificationRepository

    companion object {
        fun create(context: Context): AppContainer {
            // Firebase dikonfigurasi lewat app/google-services.json (project koskita-c4cb0).
            if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context)
            Log.i("KosKita", "Terhubung ke Firebase")
            return FirebaseAppContainer(context)
        }
    }
}

class FirebaseAppContainer(context: Context) : AppContainer {
    override val preferences = AppPreferences(context.applicationContext)
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val images = ImageEncoder(context.applicationContext.contentResolver)
    override val authRepository: AuthRepository = FirebaseAuthRepository(auth, firestore)
    override val notificationRepository: NotificationRepository = FirebaseNotificationRepository(firestore)
    override val userRepository: UserRepository = FirebaseUserRepository(firestore, authRepository)
    override val kosRepository: KosRepository = FirebaseKosRepository(firestore, images, authRepository, notificationRepository)
    override val ownerRepository: OwnerRepository = FirebaseOwnerRepository(firestore, images, authRepository, notificationRepository)
    override val surveyRepository: SurveyRepository = FirebaseSurveyRepository(firestore, authRepository, notificationRepository)
    override val reportRepository: ReportRepository = FirebaseReportRepository(firestore, images, authRepository, notificationRepository)
    override val reviewRepository: ReviewRepository = FirebaseReviewRepository(firestore, authRepository)
    override val favoriteRepository: FavoriteRepository = FirebaseFavoriteRepository(firestore, authRepository)
}
