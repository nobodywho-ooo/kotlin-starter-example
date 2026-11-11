package ai.nobodywho.starter.ui.screens

import android.util.Log
import ai.nobodywho.Prompt
import ai.nobodywho.starter.ai.AiService
import ai.nobodywho.starter.ui.components.StreamingMarkdownText
import ai.nobodywho.starter.ui.components.ModelLoadingContainer
import ai.nobodywho.starter.ui.components.ScreenScaffold
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AudioViewModel : ViewModel() {
    var result by mutableStateOf("")
        private set
    var isStreaming by mutableStateOf(false)
        private set

    fun transcribe() {
        val chat = AiService.visionHearingChat ?: return

        result = ""
        isStreaming = true

        viewModelScope.launch {
            try {
                val stream = withContext(Dispatchers.IO) {
                    // Native code needs a real file path, so the bundled audio is copied out of the APK.
                    val audioPath = AiService.assetPath("audio.mp3")
                    chat.ask(
                        Prompt(
                            Prompt.Text("Tell me what you hear in the audio. Transcribe"),
                            Prompt.Audio(audioPath),
                        )
                    )
                }
                stream.asFlow().flowOn(Dispatchers.IO).collect { token -> result += token }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AiService.TAG, "AudioScreen failed", e)
                result = "Error: ${e.message}"
            } finally {
                isStreaming = false
            }
        }
    }
}

@Composable
fun AudioScreen(viewModel: AudioViewModel = viewModel()) {
    ScreenScaffold(title = "Audio") { padding ->
        Box(Modifier.padding(padding)) {
            ModelLoadingContainer(
                state = AiService.visionHearingChatState,
                load = { AiService.loadVisionHearingChat() },
            ) {
                AudioContent(viewModel)
            }
        }
    }
}

@Composable
private fun AudioContent(viewModel: AudioViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Transcribe audio.mp3", color = MaterialTheme.colorScheme.onSurfaceVariant)

        OutlinedButton(onClick = viewModel::transcribe, enabled = !viewModel.isStreaming) {
            Text(if (viewModel.isStreaming) "Getting speech..." else "Get speech")
        }

        if (viewModel.isStreaming && viewModel.result.isEmpty()) {
            CircularProgressIndicator(Modifier.fillMaxWidth().wrapContentWidth())
        } else if (viewModel.result.isNotEmpty()) {
            StreamingMarkdownText(viewModel.result)
        }
    }
}
