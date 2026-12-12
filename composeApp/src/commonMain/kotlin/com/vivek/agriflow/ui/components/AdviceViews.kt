package com.vivek.agriflow.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Coronavirus
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PestControl
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vivek.agriflow.advisor.Advice
import com.vivek.agriflow.advisor.AdviceKind
import com.vivek.agriflow.advisor.AdviceLevel
import com.vivek.agriflow.ui.theme.AgriTheme

fun AdviceKind.icon(): ImageVector = when (this) {
    AdviceKind.Irrigation -> Icons.Default.WaterDrop
    AdviceKind.Spray -> Icons.Default.PestControl
    AdviceKind.Fertilizer -> Icons.Default.Science
    AdviceKind.Harvest -> Icons.Default.Agriculture
    AdviceKind.Workers -> Icons.Default.Groups
    AdviceKind.Disease -> Icons.Default.Coronavirus
    AdviceKind.Pests -> Icons.Default.BugReport
    AdviceKind.General -> Icons.Default.CheckCircle
}

/** (accent, container) for an advice level. */
@Composable
fun AdviceLevel.colors(): Pair<Color, Color> {
    val c = AgriTheme.colors
    return when (this) {
        AdviceLevel.Critical -> c.negative to c.negativeContainer
        AdviceLevel.Warning -> c.warning to c.warningContainer
        AdviceLevel.Info -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.surfaceContainerHigh
        AdviceLevel.Good -> c.positive to c.positiveContainer
    }
}

/**
 * One decision: what to do, why, and the concrete next step.
 * [compact] trims the text for the dashboard preview.
 */
@Composable
fun AdviceCard(advice: Advice, modifier: Modifier = Modifier, compact: Boolean = false) {
    val (accent, container) = advice.level.colors()
    Surface(color = container, shape = MaterialTheme.shapes.medium, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = if (compact) Alignment.CenterVertically else Alignment.Top) {
            IconBadge(advice.kind.icon(), tint = accent, container = accent.copy(alpha = 0.14f), size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    advice.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (compact) 1 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    advice.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (compact) 2 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!compact && advice.action != null) {
                    Text(advice.action!!, style = MaterialTheme.typography.labelLarge, color = accent)
                }
            }
        }
    }
}
