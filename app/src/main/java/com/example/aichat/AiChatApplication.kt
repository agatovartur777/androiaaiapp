package com.example.aichat

import android.app.Application

class AiChatApplication : Application() {
    val container by lazy { AppContainer.create(this) }

    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
    }
}
