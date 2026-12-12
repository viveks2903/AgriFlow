package com.vivek.agriflow

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.vivek.agriflow.di.initKoin

fun main() {
    initKoin()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = PlatformRuntimeConfig.current.appDisplayName,
        ) {
            App()
        }
    }
}
