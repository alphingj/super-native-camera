package com.supernativecamera

import android.app.Application

class SuperCameraApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: SuperCameraApp
            private set
    }
}
