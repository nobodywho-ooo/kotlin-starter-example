package ai.nobodywho.starter.ui.screens

import ai.nobodywho.starter.ai.AiService
import ai.nobodywho.starter.ai.ModelState
import ai.nobodywho.starter.ui.components.ListItem
import ai.nobodywho.starter.ui.components.ScreenScaffold
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Blue = Color(0xFF007AFF)
private val Teal = Color(0xFF30B0C7)
private val Indigo = Color(0xFF5856D6)

@Composable
fun MoreScreen(
    onOpenEmbeddings: () -> Unit,
    onOpenRag: () -> Unit,
    onOpenDecision: () -> Unit,
) {
    val encoderState = AiService.encoderState
    val crossEncoderState = AiService.crossEncoderState

    LaunchedEffect(Unit) {
        AiService.loadEncoder()
        AiService.loadCrossEncoder()
    }

    ScreenScaffold(title = "More") { padding ->
        Column(Modifier.padding(padding)) {
            ListItem(
                title = "Embeddings",
                subtitle = "Use embeddings to find the relevant documents",
                icon = Icons.Filled.Description,
                iconBackgroundColor = Blue,
                disabled = encoderState != ModelState.Ready,
                isLoading = encoderState == ModelState.Loading,
                onClick = onOpenEmbeddings,
            )
            HorizontalDivider(Modifier.padding(start = 60.dp))
            ListItem(
                title = "RAG",
                subtitle = "Demonstrate a two-stage retrieval system using RAG",
                icon = Icons.Filled.Search,
                iconBackgroundColor = Teal,
                disabled = crossEncoderState != ModelState.Ready || encoderState != ModelState.Ready,
                isLoading = crossEncoderState == ModelState.Loading || encoderState == ModelState.Loading,
                onClick = onOpenRag,
            )
            HorizontalDivider(Modifier.padding(start = 60.dp))
            ListItem(
                title = "Decision",
                subtitle = "Get insights from a diary entry with a decision model",
                icon = Icons.AutoMirrored.Filled.CallSplit,
                iconBackgroundColor = Indigo,
                onClick = onOpenDecision,
            )
        }
    }
}
