package com.vivek.agriflow.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

/** Picks an icon from a free-text weather description ("light rain", "overcast clouds"…). */
fun weatherIcon(description: String): ImageVector {
    val d = description.lowercase()
    return when {
        "thunder" in d || "storm" in d -> Icons.Default.Thunderstorm
        "rain" in d || "drizzle" in d || "shower" in d -> Icons.Default.Umbrella
        "cloud" in d || "overcast" in d || "fog" in d || "mist" in d || "haze" in d -> Icons.Default.Cloud
        else -> Icons.Default.WbSunny
    }
}
