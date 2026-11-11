package ai.nobodywho.starter.ui.screens

import android.util.Log
import ai.nobodywho.Prompt
import ai.nobodywho.starter.ai.AiService
import ai.nobodywho.starter.ui.components.StreamingMarkdownText
import ai.nobodywho.starter.ui.components.ModelLoadingContainer
import ai.nobodywho.starter.ui.components.ScreenScaffold
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VisionViewModel : ViewModel() {
    var result by mutableStateOf("")
        private set
    var isStreaming by mutableStateOf(false)
        private set

    fun analyse() {
        val chat = AiService.visionHearingChat ?: return

        result = ""
        isStreaming = true

        viewModelScope.launch {
            try {
                val stream = withContext(Dispatchers.IO) {
                    // Native code needs real file paths, so the bundled images are copied out of the APK.
                    val image1Path = AiService.assetPath("image-1.png")
                    val image2Path = AiService.assetPath("image-2.png")
                    chat.ask(
                        Prompt(
                            Prompt.Text("Tell me what you see in the first image."),
                            Prompt.Image(image1Path),
                            Prompt.Text("Also tell me what you see in the second image."),
                            Prompt.Image(image2Path),
                        )
                    )
                }
                stream.asFlow().flowOn(Dispatchers.IO).collect { token -> result += token }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AiService.TAG, "VisionScreen failed", e)
                result = "Error: ${e.message}"
            } finally {
                isStreaming = false
            }
        }
    }
}

@Composable
fun VisionScreen(viewModel: VisionViewModel = viewModel()) {
    ScreenScaffold(title = "Vision") { padding ->
        Box(Modifier.padding(padding)) {
            ModelLoadingContainer(
                state = AiService.visionHearingChatState,
                load = { AiService.loadVisionHearingChat() },
            ) {
                VisionContent(viewModel)
            }
        }
    }
}

@Composable
private fun VisionContent(viewModel: VisionViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            AssetImage("image-1.png", Modifier.weight(1f))
            AssetImage("image-2.png", Modifier.weight(1f))
        }

        Text("Analyze & Describe", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "Find out what the model can see in the images.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        OutlinedButton(onClick = viewModel::analyse, enabled = !viewModel.isStreaming) {
            Text(if (viewModel.isStreaming) "Analyzing..." else "Analyze")
        }

        if (viewModel.isStreaming && viewModel.result.isEmpty()) {
            CircularProgressIndicator()
        } else if (viewModel.result.isNotEmpty()) {
            StreamingMarkdownText(viewModel.result)
        }
    }
}

@Composable
private fun AssetImage(fileName: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember(fileName) {
        runCatching {
            context.assets.open(fileName).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
        }.getOrNull()
    } ?: return

    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp)),
    )
}
