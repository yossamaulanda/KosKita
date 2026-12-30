package com.koskita.app.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.koskita.app.KosKitaApp
import com.koskita.app.di.AppContainer

/** Factory untuk seluruh ViewModel; dependensi diambil dari [AppContainer]. */
object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { SessionViewModel(container()) }
        initializer { LoginViewModel(container().authRepository) }
        initializer { RegisterViewModel(container().authRepository) }

        initializer {
            val c = container()
            HomeViewModel(c.authRepository, c.kosRepository, c.favoriteRepository, c.notificationRepository)
        }
        initializer {
            val c = container()
            SearchViewModel(createSavedStateHandle(), c.authRepository, c.kosRepository, c.favoriteRepository)
        }
        initializer {
            val c = container()
            FavoritesViewModel(c.authRepository, c.kosRepository, c.favoriteRepository)
        }
        initializer {
            val c = container()
            KosDetailViewModel(createSavedStateHandle(), c.authRepository, c.kosRepository, c.reviewRepository, c.favoriteRepository)
        }
        initializer { StudentSurveysViewModel(container().authRepository, container().surveyRepository) }
        initializer {
            val c = container()
            ReviewViewModel(createSavedStateHandle(), c.kosRepository, c.reviewRepository)
        }
        initializer {
            val c = container()
            SurveyFormViewModel(createSavedStateHandle(), c.authRepository, c.kosRepository, c.surveyRepository)
        }
        initializer {
            val c = container()
            ReportViewModel(createSavedStateHandle(), c.authRepository, c.kosRepository, c.reportRepository)
        }

        initializer {
            val c = container()
            OwnerDashboardViewModel(c.authRepository, c.ownerRepository, c.kosRepository, c.surveyRepository, canSeedSample = true)
        }
        initializer { KosFormViewModel(createSavedStateHandle(), container().kosRepository) }
        initializer { OwnerVerificationViewModel(container().authRepository, container().ownerRepository) }

        initializer {
            val c = container()
            AdminDashboardViewModel(c.userRepository, c.kosRepository, c.ownerRepository, c.reportRepository)
        }
        initializer { AdminVerificationViewModel(container().ownerRepository, container().kosRepository) }
        initializer { AdminReportsViewModel(container().reportRepository, container().kosRepository) }
        initializer { AdminManageViewModel(container().userRepository, container().kosRepository) }

        initializer { ProfileViewModel(container().authRepository, container().notificationRepository) }
    }
}

private fun CreationExtras.container(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KosKitaApp).container
