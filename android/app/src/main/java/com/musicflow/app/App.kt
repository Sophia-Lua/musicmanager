package com.musicflow.app

import android.app.Application
import com.musicflow.app.network.RetrofitClient

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        RetrofitClient.init(this)
    }
}