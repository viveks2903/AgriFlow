package com.vivek.agriflow

import android.app.Application
import com.vivek.agriflow.data.local.AndroidPlatformContext
import com.vivek.agriflow.di.initKoin

class AgriFlowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidPlatformContext.initialize(this)
        initKoin()
    }
}
