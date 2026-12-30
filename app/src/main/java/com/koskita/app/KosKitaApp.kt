package com.koskita.app

import android.app.Application
import com.koskita.app.di.AppContainer

class KosKitaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer.create(this)
    }
}
