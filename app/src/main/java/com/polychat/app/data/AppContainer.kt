package com.polychat.app.data

import android.content.Context

class AppContainer(context: Context) {
    private val db = AppDatabase.build(context)
    val settingsStore = SettingsStore(context)
    private val api = ChatApiClient()
    val repository = ChatRepository(db, api, settingsStore)
}
