package com.vivek.agriflow

import androidx.compose.runtime.Composable
import com.vivek.agriflow.navigation.AppNavigation
import com.vivek.agriflow.ui.theme.AgriFlowTheme

@Composable
fun App() {
    AgriFlowTheme {
        AppNavigation()
    }
}
