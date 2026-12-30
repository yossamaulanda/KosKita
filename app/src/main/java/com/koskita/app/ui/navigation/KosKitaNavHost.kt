package com.koskita.app.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.koskita.app.data.model.User
import com.koskita.app.data.model.UserRole
import com.koskita.app.ui.components.EmptyState
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.screens.admin.AdminDashboardScreen
import com.koskita.app.ui.screens.admin.AdminManageScreen
import com.koskita.app.ui.screens.admin.AdminReportsScreen
import com.koskita.app.ui.screens.admin.AdminVerificationScreen
import com.koskita.app.ui.screens.auth.LoginScreen
import com.koskita.app.ui.screens.auth.OnboardingScreen
import com.koskita.app.ui.screens.auth.RegisterScreen
import com.koskita.app.ui.screens.auth.SplashScreen
import com.koskita.app.ui.screens.detail.KosDetailScreen
import com.koskita.app.ui.screens.home.FavoritesScreen
import com.koskita.app.ui.screens.home.HomeScreen
import com.koskita.app.ui.screens.owner.KosFormScreen
import com.koskita.app.ui.screens.owner.OwnerDashboardScreen
import com.koskita.app.ui.screens.owner.OwnerSurveysScreen
import com.koskita.app.ui.screens.owner.OwnerVerificationScreen
import com.koskita.app.ui.screens.profile.ChangePasswordScreen
import com.koskita.app.ui.screens.profile.EditProfileScreen
import com.koskita.app.ui.screens.profile.NotificationsScreen
import com.koskita.app.ui.screens.profile.ProfileScreen
import com.koskita.app.ui.screens.report.ReportFormScreen
import com.koskita.app.ui.screens.report.ReportHistoryScreen
import com.koskita.app.ui.screens.review.ReviewsScreen
import com.koskita.app.ui.screens.search.SearchScreen
import com.koskita.app.ui.screens.survey.StudentSurveysScreen
import com.koskita.app.ui.screens.survey.SurveyFormScreen
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.ProfileViewModel
import com.koskita.app.viewmodel.SessionViewModel

/** Rute yang boleh dibuka tanpa login. */
private val publicRoutes = setOf(Routes.SPLASH, Routes.ONBOARDING, Routes.LOGIN, Routes.REGISTER)

@Composable
fun KosKitaNavHost(
    session: SessionViewModel = viewModel(factory = AppViewModelProvider.Factory),
    profileViewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val navController = rememberNavController()
    val user by session.currentUser.collectAsStateWithLifecycle()
    val notifications by profileViewModel.notifications.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val tabs = user?.let { tabsFor(it.role) }.orEmpty()
    val showBottomBar = tabs.any { currentDestination.isTab(it) }

    // Bila sesi berakhir (logout / akun dinonaktifkan), kembali ke halaman login.
    LaunchedEffect(user) {
        val route = navController.currentDestination?.route
        if (user == null && route != null && route !in publicRoutes) {
            navController.goToRoot(Routes.LOGIN)
        }
    }

    val navigate: (String) -> Unit = { navController.navigate(it) }
    val back: () -> Unit = { navController.popBackStack() }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                KosBottomBar(tabs, currentDestination) { tab ->
                    val role = user?.role ?: return@KosBottomBar
                    navController.navigate(tab.target) {
                        popUpTo(Routes.homeFor(role)) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets(0)
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            // ---------------- Autentikasi ----------------
            composable(Routes.SPLASH) {
                SplashScreen(isReady = session.isReady) {
                    val current = session.currentUser.value
                    val destination = when {
                        !session.onboardingSeen -> Routes.ONBOARDING
                        current == null -> Routes.LOGIN
                        else -> Routes.homeFor(current.role)
                    }
                    navController.goToRoot(destination)
                }
            }
            composable(Routes.ONBOARDING) {
                OnboardingScreen {
                    session.completeOnboarding()
                    val current = session.currentUser.value
                    navController.goToRoot(if (current == null) Routes.LOGIN else Routes.homeFor(current.role))
                }
            }
            composable(Routes.LOGIN) {
                LoginScreen(
                    onLoggedIn = { navController.goToRoot(Routes.homeFor(it.role)) },
                    onRegister = { navController.navigate(Routes.REGISTER) }
                )
            }
            composable(Routes.REGISTER) {
                RegisterScreen(
                    onRegistered = { navController.goToRoot(Routes.homeFor(it.role)) },
                    onBack = back
                )
            }

            // ---------------- Mahasiswa ----------------
            composable(Routes.HOME) {
                RoleGate(user, UserRole.STUDENT) { HomeScreen(onNavigate = navigate) }
            }
            composable(
                Routes.SEARCH,
                arguments = listOf("query", "area", "maxPrice", "facility", "verified").map { name ->
                    navArgument(name) { type = NavType.StringType; nullable = true; defaultValue = null }
                }
            ) {
                RoleGate(user, UserRole.STUDENT) { SearchScreen(onNavigate = navigate) }
            }
            composable(Routes.FAVORITES) {
                RoleGate(user, UserRole.STUDENT) { FavoritesScreen(onNavigate = navigate) }
            }
            composable(Routes.SURVEYS) {
                RoleGate(user, UserRole.STUDENT) { StudentSurveysScreen(onNavigate = navigate) }
            }
            composable(Routes.KOS_DETAIL, arguments = listOf(navArgument("kosId") { type = NavType.StringType })) {
                RoleGate(user, UserRole.STUDENT, UserRole.OWNER, UserRole.ADMIN) {
                    KosDetailScreen(onBack = back, onNavigate = navigate)
                }
            }
            composable(Routes.SURVEY_FORM, arguments = listOf(navArgument("kosId") { type = NavType.StringType })) {
                RoleGate(user, UserRole.STUDENT) {
                    SurveyFormScreen(
                        onBack = back,
                        onSubmitted = {
                            navController.navigate(Routes.SURVEYS) {
                                popUpTo(Routes.HOME)
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }
            composable(
                Routes.REPORT_FORM,
                arguments = listOf(navArgument("kosId") { type = NavType.StringType; nullable = true; defaultValue = null })
            ) {
                RoleGate(user, UserRole.STUDENT) {
                    ReportFormScreen(
                        onBack = back,
                        onOpenHistory = {
                            navController.navigate(Routes.REPORT_HISTORY) {
                                popUpTo(Routes.REPORT_FORM) { inclusive = true }
                            }
                        }
                    )
                }
            }
            composable(Routes.REPORT_HISTORY) {
                RoleGate(user, UserRole.STUDENT) {
                    ReportHistoryScreen(onBack = back, onNewReport = { navController.navigate(Routes.reportForm()) })
                }
            }
            composable(Routes.REVIEWS, arguments = listOf(navArgument("kosId") { type = NavType.StringType })) {
                RoleGate(user, UserRole.STUDENT, UserRole.OWNER, UserRole.ADMIN) { ReviewsScreen(onBack = back) }
            }

            // ---------------- Pemilik kos ----------------
            composable(Routes.OWNER_DASHBOARD) {
                RoleGate(user, UserRole.OWNER) {
                    OwnerDashboardScreen(onNavigate = navigate, unreadCount = notifications.count { !it.isRead })
                }
            }
            composable(Routes.OWNER_SURVEYS) {
                RoleGate(user, UserRole.OWNER) { OwnerSurveysScreen() }
            }
            composable(
                Routes.OWNER_KOS_FORM,
                arguments = listOf(navArgument("kosId") { type = NavType.StringType; nullable = true; defaultValue = null })
            ) {
                RoleGate(user, UserRole.OWNER) { KosFormScreen(onBack = back, onSaved = back) }
            }
            composable(Routes.OWNER_VERIFICATION) {
                RoleGate(user, UserRole.OWNER) { OwnerVerificationScreen(onBack = back) }
            }

            // ---------------- Admin ----------------
            composable(Routes.ADMIN_DASHBOARD) {
                RoleGate(user, UserRole.ADMIN) { AdminDashboardScreen(onNavigate = navigate) }
            }
            composable(Routes.ADMIN_VERIFICATION) {
                RoleGate(user, UserRole.ADMIN) { AdminVerificationScreen(onNavigate = navigate) }
            }
            composable(Routes.ADMIN_REPORTS) {
                RoleGate(user, UserRole.ADMIN) { AdminReportsScreen(onNavigate = navigate) }
            }
            composable(Routes.ADMIN_MANAGE) {
                RoleGate(user, UserRole.ADMIN) { AdminManageScreen(onNavigate = navigate) }
            }

            // ---------------- Bersama ----------------
            composable(Routes.PROFILE) {
                RoleGate(user, UserRole.STUDENT, UserRole.OWNER, UserRole.ADMIN) {
                    ProfileScreen(
                        onNavigate = navigate,
                        onLoggedOut = { navController.goToRoot(Routes.LOGIN) }
                    )
                }
            }
            composable(Routes.EDIT_PROFILE) {
                RoleGate(user, UserRole.STUDENT, UserRole.OWNER, UserRole.ADMIN) { EditProfileScreen(onBack = back) }
            }
            composable(Routes.CHANGE_PASSWORD) {
                RoleGate(user, UserRole.STUDENT, UserRole.OWNER, UserRole.ADMIN) { ChangePasswordScreen(onBack = back) }
            }
            composable(Routes.NOTIFICATIONS) {
                RoleGate(user, UserRole.STUDENT, UserRole.OWNER, UserRole.ADMIN) { NotificationsScreen(onBack = back) }
            }
        }
    }
}

/** Navigasi ke [route] sekaligus mengosongkan back stack. */
private fun NavHostController.goToRoot(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * Lapisan kedua pemisahan akses di UI: halaman hanya dirender untuk peran yang diizinkan.
 * Pengamanan utama tetap berada di repository dan Firestore Security Rules.
 */
@Composable
private fun RoleGate(user: User?, vararg allowed: UserRole, content: @Composable () -> Unit) {
    when {
        user == null -> LoadingBox()
        user.role in allowed -> content()
        else -> EmptyState(
            icon = Icons.Filled.Lock,
            title = "Akses ditolak",
            message = "Halaman ini tidak tersedia untuk akun ${user.role.label}."
        )
    }
}
