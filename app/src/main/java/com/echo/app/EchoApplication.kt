package com.echo.app

import android.app.Application

class EchoApplication : Application() {
    lateinit var container: EchoContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = EchoContainer(this)
    }
}
