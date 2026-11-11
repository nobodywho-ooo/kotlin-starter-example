package ai.nobodywho.starter.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * A horizontal axis with one label per level and a marker at [score]
 * (a zero-based, possibly fractional, level index).
 */
@Composable
fun ScoreAxis(levels: List<String>, modifier: Modifier = Modifier, score: Double? = null) {
    val closest = score?.roundToInt()

    fun fraction(value: Double): Float =
        if (levels.size > 1) (value / (levels.size - 1)).coerceIn(0.0, 1.0).toFloat() else 0f

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Track, filled portion and marker.
        CenteredAt(
            positions = listOfNotNull(score?.let(::fraction)),
            modifier = Modifier.height(18.dp),
            background = {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
            },
            filled = score?.let(::fraction),
        ) {
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(HighlightGreen)
                    .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }

        // Level labels.
        CenteredAt(
            positions = levels.indices.map { fraction(it.toDouble()) },
            modifier = Modifier.height(20.dp),
        ) {
            levels.forEachIndexed { index, level ->
                val isClosest = index == closest
                Text(
                    text = level.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isClosest) FontWeight.Bold else FontWeight.Normal,
                    color = if (isClosest) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Places each child horizontally centered at the matching fraction of the available width,
 * clamped so it never overflows the edges. Optionally draws a [background] and a green bar
 * [filled] up to a fraction of the width.
 */
@Composable
private fun CenteredAt(
    positions: List<Float>,
    modifier: Modifier = Modifier,
    background: @Composable () -> Unit = {},
    filled: Float? = null,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier.fillMaxWidth(),
        contents = listOf(
            background,
            {
                if (filled != null) {
                    Box(
                        Modifier
                            .padding(vertical = 6.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(HighlightGreen)
                    )
                }
            },
            content,
        ),
    ) { (backgroundMeasurables, filledMeasurables, contentMeasurables), constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val backgroundPlaceables = backgroundMeasurables.map { it.measure(loose) }
        val filledWidth = ((filled ?: 0f) * width).roundToInt()
        val filledPlaceables = filledMeasurables.map {
            it.measure(loose.copy(minWidth = filledWidth, maxWidth = filledWidth))
        }
        val placeables = contentMeasurables.map { it.measure(loose) }
        val height = (backgroundPlaceables + filledPlaceables + placeables).maxOfOrNull { it.height }
            ?: constraints.minHeight

        layout(width, height.coerceAtLeast(constraints.minHeight)) {
            backgroundPlaceables.forEach { it.placeRelative(0, 0) }
            filledPlaceables.forEach { it.placeRelative(0, 0) }
            placeables.forEachIndexed { index, placeable ->
                val center = (positions.getOrElse(index) { 0f } * width).roundToInt()
                val x = (center - placeable.width / 2).coerceIn(0, (width - placeable.width).coerceAtLeast(0))
                placeable.placeRelative(x, 0)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ScoreAxisPreview() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        ScoreAxis(levels = listOf("bad", "okay", "great"))
        ScoreAxis(levels = listOf("bad", "okay", "great"), score = 1.62)
    }
}
