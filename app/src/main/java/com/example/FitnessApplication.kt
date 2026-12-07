package com.example

import android.app.Application
import com.example.ads.StartIoAdManager
import com.example.ads.WortiseAdManager

class FitnessApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        StartIoAdManager.ensureInitialized(this)
        WortiseAdManager.ensureInitialized(this)
    }
}
