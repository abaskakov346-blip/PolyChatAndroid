package com.polychat.app

import android.app.Application
import com.polychat.app.data.AppContainer

class PolyChatApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
