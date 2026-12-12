package com.vivek.agriflow

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.vivek.agriflow.di.initKoin
import kotlinx.browser.document

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    initKoin()
    document.title = PlatformRuntimeConfig.current.appDisplayName
    ComposeViewport {
        App()
    }
}
