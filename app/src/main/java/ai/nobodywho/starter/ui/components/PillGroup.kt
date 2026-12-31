package ai.nobodywho.starter.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

val HighlightGreen = Color(0xFF34C759)

data class PillOption(val label: String, val probability: Double? = null)

/** A wrapping row of pills; the most probable option is highlighted. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PillGroup(options: List<PillOption>, modifier: Modifier = Modifier) {
    val best = options.mapNotNull { it.probability }.maxOrNull()

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            Pill(
                label = option.label,
                probability = option.probability,
                highlighted = best != null && option.probability == best,
            )
        }
    }
}

@Composable
fun Pill(label: String, probability: Double? = null, highlighted: Boolean = false) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = if (highlighted) HighlightGreen else MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = if (highlighted) Color.White else MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            if (probability != null) {
                Text(
                    text = String.format(Locale.getDefault(), "%.1f%%", probability * 100),
                    style = MaterialTheme.typography.labelSmall,
                    lineHeight = 12.sp,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PillGroupPreview() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PillGroup(
            listOf(
                PillOption("billing", 0.912),
                PillOption("shipping", 0.051),
                PillOption("technical", 0.037),
            )
        )
        PillGroup(listOf(PillOption("yes"), PillOption("no")))
    }
}
