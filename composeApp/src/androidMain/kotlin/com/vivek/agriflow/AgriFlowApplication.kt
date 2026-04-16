package com.vivek.agriflow

import android.app.Application
import com.vivek.agriflow.di.initKoin

class AgriFlowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin()
    }
}
