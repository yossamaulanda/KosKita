package com.koskita.app.ui.navigation

import android.net.Uri
import com.koskita.app.data.model.UserRole

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"

    // Mahasiswa
    const val HOME = "home"
    const val SEARCH = "search?query={query}&area={area}&maxPrice={maxPrice}&facility={facility}&verified={verified}"
    const val SEARCH_BASE = "search"
    const val FAVORITES = "favorites"
    const val SURVEYS = "surveys"
    const val KOS_DETAIL = "kos/{kosId}"
    const val SURVEY_FORM = "survey/new/{kosId}"
    const val REPORT_FORM = "report/new?kosId={kosId}"
    const val REPORT_HISTORY = "reports/mine"
    const val REVIEWS = "reviews/{kosId}"

    // Pemilik
    const val OWNER_DASHBOARD = "owner/dashboard"
    const val OWNER_SURVEYS = "owner/surveys"
    const val OWNER_KOS_FORM = "owner/kos/form?kosId={kosId}"
    const val OWNER_VERIFICATION = "owner/verification"

    // Admin
    const val ADMIN_DASHBOARD = "admin/dashboard"
    const val ADMIN_VERIFICATION = "admin/verification"
    const val ADMIN_REPORTS = "admin/reports"
    const val ADMIN_MANAGE = "admin/manage"

    // Bersama
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "profile/edit"
    const val CHANGE_PASSWORD = "profile/password"
    const val NOTIFICATIONS = "notifications"

    fun search(
        query: String? = null,
        area: String? = null,
        maxPrice: Long? = null,
        facility: String? = null,
        verified: Boolean = false
    ): String {
        val params = buildList {
            query?.let { add("query=" + Uri.encode(it)) }
            area?.let { add("area=" + Uri.encode(it)) }
            maxPrice?.let { add("maxPrice=$it") }
            facility?.let { add("facility=" + Uri.encode(it)) }
            if (verified) add("verified=true")
        }
        return if (params.isEmpty()) SEARCH_BASE else SEARCH_BASE + "?" + params.joinToString("&")
    }

    fun kosDetail(kosId: String) = "kos/$kosId"
    fun surveyForm(kosId: String) = "survey/new/$kosId"
    fun reportForm(kosId: String? = null) = if (kosId == null) "report/new" else "report/new?kosId=$kosId"
    fun reviews(kosId: String) = "reviews/$kosId"
    fun ownerKosForm(kosId: String? = null) = if (kosId == null) "owner/kos/form" else "owner/kos/form?kosId=$kosId"

    /** Halaman awal setiap peran setelah login. */
    fun homeFor(role: UserRole): String = when (role) {
        UserRole.STUDENT -> HOME
        UserRole.OWNER -> OWNER_DASHBOARD
        UserRole.ADMIN -> ADMIN_DASHBOARD
    }
}
