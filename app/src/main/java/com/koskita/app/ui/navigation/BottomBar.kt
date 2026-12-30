package com.koskita.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import com.koskita.app.data.model.UserRole
import com.koskita.app.ui.theme.KosGreenLight
import com.koskita.app.ui.theme.KosWhite

/** [route] = pola rute untuk mendeteksi tab aktif; [target] = rute tujuan saat tab ditekan. */
data class BottomTab(val route: String, val target: String, val label: String, val icon: ImageVector)

fun tabsFor(role: UserRole): List<BottomTab> = when (role) {
    UserRole.STUDENT -> listOf(
        BottomTab(Routes.HOME, Routes.HOME, "Beranda", Icons.Filled.Home),
        BottomTab(Routes.SEARCH, Routes.SEARCH_BASE, "Cari Kos", Icons.Filled.Search),
        BottomTab(Routes.FAVORITES, Routes.FAVORITES, "Favorit", Icons.Filled.Favorite),
        BottomTab(Routes.SURVEYS, Routes.SURVEYS, "Survei", Icons.Filled.EventNote),
        BottomTab(Routes.PROFILE, Routes.PROFILE, "Profil", Icons.Filled.Person)
    )
    UserRole.OWNER -> listOf(
        BottomTab(Routes.OWNER_DASHBOARD, Routes.OWNER_DASHBOARD, "Dashboard", Icons.Filled.Dashboard),
        BottomTab(Routes.OWNER_SURVEYS, Routes.OWNER_SURVEYS, "Survei", Icons.Filled.EventNote),
        BottomTab(Routes.PROFILE, Routes.PROFILE, "Profil", Icons.Filled.Person)
    )
    UserRole.ADMIN -> listOf(
        BottomTab(Routes.ADMIN_DASHBOARD, Routes.ADMIN_DASHBOARD, "Dashboard", Icons.Filled.Dashboard),
        BottomTab(Routes.ADMIN_VERIFICATION, Routes.ADMIN_VERIFICATION, "Verifikasi", Icons.Filled.VerifiedUser),
        BottomTab(Routes.ADMIN_REPORTS, Routes.ADMIN_REPORTS, "Laporan", Icons.Filled.Flag),
        BottomTab(Routes.ADMIN_MANAGE, Routes.ADMIN_MANAGE, "Kelola", Icons.Filled.ManageAccounts),
        BottomTab(Routes.PROFILE, Routes.PROFILE, "Profil", Icons.Filled.Person)
    )
}

fun NavDestination?.isTab(tab: BottomTab): Boolean =
    this?.hierarchy?.any { it.route == tab.route } == true

@Composable
fun KosBottomBar(
    tabs: List<BottomTab>,
    currentDestination: NavDestination?,
    onSelect: (BottomTab) -> Unit
) {
    NavigationBar(containerColor = KosWhite) {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = currentDestination.isTab(tab),
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = KosGreenLight
                )
            )
        }
    }
}
