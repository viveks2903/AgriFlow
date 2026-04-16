package com.vivek.agriflow

import androidx.compose.ui.window.ComposeUIViewController
import com.vivek.agriflow.di.initKoin

fun MainViewController() = ComposeUIViewController {
    initKoin()
    App()
}
