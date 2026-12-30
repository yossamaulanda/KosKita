package com.koskita.app.data.local

import android.content.Context

/** Preferensi ringan yang tidak sensitif (mis. onboarding sudah dilihat). */
class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("koskita_prefs", Context.MODE_PRIVATE)

    var onboardingSeen: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()

    private companion object {
        const val KEY_ONBOARDING = "onboarding_seen"
    }
}
