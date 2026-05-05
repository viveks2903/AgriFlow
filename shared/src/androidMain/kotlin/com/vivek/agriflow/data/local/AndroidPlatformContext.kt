package com.vivek.agriflow.data.local

import android.content.Context

object AndroidPlatformContext {
    private var applicationContext: Context? = null

    fun initialize(context: Context) {
        applicationContext = context.applicationContext
    }

    fun requireContext(): Context =
        checkNotNull(applicationContext) {
            "AndroidPlatformContext.initialize must be called before shared services are created."
        }
}
