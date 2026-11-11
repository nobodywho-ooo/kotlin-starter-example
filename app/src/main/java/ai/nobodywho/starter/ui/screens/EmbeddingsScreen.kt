package ai.nobodywho.starter.ui.screens

import android.util.Log
import ai.nobodywho.cosineSimilarity
import ai.nobodywho.starter.ai.AiService
import ai.nobodywho.starter.ui.components.ScreenScaffold
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val documents = listOf(
    "Python supports multiple programming paradigms including object-oriented and functional",
    "JavaScript is primarily used for web development and runs in browsers",
    "SQL is a domain-specific language for managing relational databases",
    "Git is a version control system for tracking changes in source code",
)

private const val QUERY = "What language should I use for database queries?"

class EmbeddingsViewModel : ViewModel() {
    var isProcessing by mutableStateOf(false)
        private set
    var bestMatch by mutableStateOf("")
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun runEmbeddings() {
        val encoder = AiService.encoder ?: return

        bestMatch = ""
        errorMessage = null
        isProcessing = true

        viewModelScope.launch {
            try {
                bestMatch = withContext(Dispatchers.Default) {
                    val docEmbeddings = documents.map { encoder.encode(it) }
                    val queryEmbedding = encoder.encode(QUERY)

                    val bestIndex = docEmbeddings.indices.maxBy { i ->
                        cosineSimilarity(queryEmbedding, docEmbeddings[i])
                    }
                    documents[bestIndex]
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AiService.TAG, "EmbeddingsScreen failed", e)
                errorMessage = e.message
            } finally {
                isProcessing = false
            }
        }
    }
}

@Composable
fun EmbeddingsScreen(onBack: () -> Unit, viewModel: EmbeddingsViewModel = viewModel()) {
    ScreenScaffold(title = "Embeddings", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Example", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            documents.forEach { doc ->
                Text(doc, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            OutlinedButton(onClick = viewModel::runEmbeddings, enabled = !viewModel.isProcessing) {
                Text(if (viewModel.isProcessing) "Running..." else "Run Embeddings")
            }

            val error = viewModel.errorMessage
            when {
                viewModel.isProcessing && viewModel.bestMatch.isEmpty() ->
                    CircularProgressIndicator(Modifier.fillMaxWidth().wrapContentWidth())
                error != null -> Text(error, color = MaterialTheme.colorScheme.error)
                viewModel.bestMatch.isNotEmpty() -> {
                    Text("Query: $QUERY", fontStyle = FontStyle.Italic)
                    Text("Best match: ${viewModel.bestMatch}")
                }
            }
        }
    }
}
