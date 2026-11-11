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

private val knowledgeBase = listOf(
    "Python supports multiple programming paradigms including object-oriented and functional",
    "JavaScript is primarily used for web development and runs in browsers",
    "SQL is a domain-specific language for managing relational databases",
    "Git is a version control system for tracking changes in source code",
    "NumPy is a Python library for numerical computing and array operations",
    "Pandas is a Python library for data manipulation and analysis",
    "Matplotlib is a Python plotting library for creating static visualizations",
    "Seaborn builds on Matplotlib for statistical data visualization in Python",
    "scikit-learn is a Python library for classical machine learning algorithms",
    "TensorFlow is an end-to-end open-source platform for machine learning",
    "PyTorch is a deep learning framework widely used in research",
    "React is a JavaScript library for building user interfaces",
    "Node.js lets developers run JavaScript on the server side",
    "TypeScript adds optional static typing to JavaScript",
    "Docker packages applications and dependencies into portable containers",
    "Kubernetes orchestrates containerized applications at scale",
    "PostgreSQL is a powerful open-source relational database",
    "Redis is an in-memory data store used as a cache and message broker",
    "GraphQL is a query language for APIs that lets clients request exact data",
    "Rust is a systems programming language focused on safety and performance",
    "Go is a compiled language designed for concurrent network services",
    "Linux is an open-source operating system kernel used across servers",
)

private const val QUERY = "What Python libraries are best for data analysis?"

class RagViewModel : ViewModel() {
    var isProcessing by mutableStateOf(false)
        private set
    var topResults by mutableStateOf<List<String>>(emptyList())
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun runRag() {
        val encoder = AiService.encoder ?: return
        val crossEncoder = AiService.crossEncoder ?: return

        topResults = emptyList()
        errorMessage = null
        isProcessing = true

        viewModelScope.launch {
            try {
                topResults = withContext(Dispatchers.Default) {
                    // Stage 1: fast semantic filtering with embeddings.
                    val docEmbeddings = knowledgeBase.map { encoder.encode(it) }
                    val queryEmbedding = encoder.encode(QUERY)
                    val candidateDocs = knowledgeBase.indices
                        .sortedByDescending { i -> cosineSimilarity(queryEmbedding, docEmbeddings[i]) }
                        .take(20)
                        .map { knowledgeBase[it] }

                    // Stage 2: precise reranking with the cross-encoder.
                    crossEncoder.rankAndSort(QUERY, candidateDocs)
                        .take(3)
                        .map { (doc, _) -> doc }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AiService.TAG, "RagScreen failed", e)
                errorMessage = e.message
            } finally {
                isProcessing = false
            }
        }
    }
}

@Composable
fun RagScreen(onBack: () -> Unit, viewModel: RagViewModel = viewModel()) {
    ScreenScaffold(title = "RAG", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Query: $QUERY", fontStyle = FontStyle.Italic)

            OutlinedButton(onClick = viewModel::runRag, enabled = !viewModel.isProcessing) {
                Text(if (viewModel.isProcessing) "Running..." else "Run RAG")
            }

            val error = viewModel.errorMessage
            when {
                viewModel.isProcessing && viewModel.topResults.isEmpty() ->
                    CircularProgressIndicator(Modifier.fillMaxWidth().wrapContentWidth())
                error != null -> Text(error, color = MaterialTheme.colorScheme.error)
                viewModel.topResults.isNotEmpty() -> {
                    Text("Top matches:", fontWeight = FontWeight.Bold)
                    viewModel.topResults.forEachIndexed { index, doc ->
                        Text("${index + 1}. $doc")
                    }
                }
            }
        }
    }
}
