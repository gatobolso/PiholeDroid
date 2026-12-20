package com.gatobolso.piholedroid

import android.app.Application
import com.gatobolso.piholedroid.di.AppContainer

class PiHoleApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }
}
