package com.example.myttrpgapp

import android.app.Application
import com.example.myttrpgapp.data.auth.AndroidHost
import com.example.myttrpgapp.di.initKoin

class TtrpgApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidHost.appContext = applicationContext
        initKoin()
    }
}
