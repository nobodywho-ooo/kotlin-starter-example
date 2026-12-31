package ai.nobodywho.starter.ui.screens

import android.util.Log
import ai.nobodywho.DecisionAnswer
import ai.nobodywho.DecisionQuestion
import ai.nobodywho.starter.ai.AiService
import ai.nobodywho.starter.ui.components.ModelLoadingContainer
import ai.nobodywho.starter.ui.components.PillGroup
import ai.nobodywho.starter.ui.components.PillOption
import ai.nobodywho.starter.ui.components.ScoreAxis
import ai.nobodywho.starter.ui.components.ScreenScaffold
import ai.nobodywho.starter.ui.theme.NobodyWhoStarterTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit
import kotlin.time.measureTimedValue

private const val DEFAULT_DIARY_ENTRY =
    "What a lovely Saturday! Went for a long bike ride along the river with " +
        "Sam, then we had a picnic in the park and the sun came out just in time. " +
        "Finished the evening baking a lemon cake with mum."

// Ordered map: the pills are displayed in this order.
private val topicCriteria = linkedMapOf(
    "work" to "job, colleagues, deadlines, career",
    "relationships" to "family, friends, partner",
    "health" to "sleep, exercise, food, illness",
    "leisure" to "hobbies, travel, going out",
)

private val moodCriteria = listOf("bad", "okay", "great")

data class DecisionResult(
    val topics: Map<String, Double>,
    val stressed: Double,
    val moodScore: Double,
    val duration: Duration,
)

class DecisionViewModel : ViewModel() {
    var diaryEntry by mutableStateOf(DEFAULT_DIARY_ENTRY)
    var isProcessing by mutableStateOf(false)
        private set
    var result by mutableStateOf<DecisionResult?>(null)
        private set
    var hasResults by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun classify() {
        val decision = AiService.decision ?: return

        result = null
        errorMessage = null
        isProcessing = true

        viewModelScope.launch {
            try {
                val (response, duration) = withContext(Dispatchers.Default) {
                    measureTimedValue {
                        decision.decide(
                            state = mapOf("message" to "Diary entry: $diaryEntry"),
                            questions = mapOf(
                                "topics" to DecisionQuestion.Choice(
                                    instructions = "Choose the main topic of this diary entry",
                                    criteria = topicCriteria,
                                ),
                                "stressed" to DecisionQuestion.Noul(
                                    instructions = "Does the writer sound stressed?",
                                ),
                                "mood" to DecisionQuestion.Score(
                                    instructions = "How is the writer's overall mood?",
                                    criteria = moodCriteria,
                                ),
                            ),
                        )
                    }
                }

                val topics = response.answers["topics"] as? DecisionAnswer.Choice
                val stressed = response.answers["stressed"] as? DecisionAnswer.Noul
                val mood = response.answers["mood"] as? DecisionAnswer.Score
                if (topics == null || stressed == null || mood == null) {
                    error("The decision model returned a malformed response.")
                }

                result = DecisionResult(
                    topics = topics.probabilities,
                    stressed = stressed.noul,
                    moodScore = mood.score,
                    duration = duration,
                )
                hasResults = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AiService.TAG, "DecisionScreen failed", e)
                errorMessage = e.message
            } finally {
                isProcessing = false
            }
        }
    }
}

@Composable
fun DecisionScreen(onBack: () -> Unit, viewModel: DecisionViewModel = viewModel()) {
    ScreenScaffold(title = "Decision", onBack = onBack) { padding ->
        Box(Modifier.padding(padding)) {
            ModelLoadingContainer(
                state = AiService.decisionState,
                load = { AiService.loadDecision() },
            ) {
                DecisionContent(
                    diaryEntry = viewModel.diaryEntry,
                    onDiaryEntryChange = { viewModel.diaryEntry = it },
                    isProcessing = viewModel.isProcessing,
                    result = viewModel.result,
                    hasResults = viewModel.hasResults,
                    errorMessage = viewModel.errorMessage,
                    onClassify = viewModel::classify,
                )
            }
        }
    }
}

@Composable
private fun DecisionContent(
    diaryEntry: String,
    onDiaryEntryChange: (String) -> Unit,
    isProcessing: Boolean,
    result: DecisionResult?,
    hasResults: Boolean,
    errorMessage: String?,
    onClassify: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("This example simulates a diary app.", color = MaterialTheme.colorScheme.onSurfaceVariant)

        SectionTitle("Diary entry")
        OutlinedTextField(
            value = diaryEntry,
            onValueChange = onDiaryEntryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Write an entry...") },
            enabled = !isProcessing,
            minLines = 3,
            maxLines = 8,
            shape = RoundedCornerShape(12.dp),
        )

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Button(
                onClick = onClassify,
                enabled = diaryEntry.isNotBlank() && !isProcessing,
                modifier = Modifier.alpha(if (isProcessing) 0f else 1f),
            ) {
                Text(if (hasResults) "Get insights again" else "Get insights")
            }
            if (isProcessing) {
                CircularProgressIndicator(Modifier.size(28.dp))
            }
        }

        if (errorMessage != null) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error)
        }

        SectionTitle("What is the entry about?")
        PillGroup(topicCriteria.keys.map { topic -> PillOption(topic, result?.topics?.get(topic)) })

        SectionTitle("Is the user stressed?")
        PillGroup(
            listOf(
                PillOption("yes", result?.stressed),
                PillOption("no", result?.let { 1 - it.stressed }),
            )
        )

        SectionTitle("Mood")
        ScoreAxis(levels = moodCriteria, score = result?.moodScore)

        if (result != null) {
            Text(
                text = "Decided in ${String.format(Locale.getDefault(), "%.2f", result.duration.toDouble(DurationUnit.SECONDS))} s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Preview(showBackground = true, name = "Empty")
@Composable
private fun DecisionContentEmptyPreview() {
    NobodyWhoStarterTheme {
        DecisionContent(DEFAULT_DIARY_ENTRY, {}, false, null, false, null, {})
    }
}

@Preview(showBackground = true, name = "With results")
@Composable
private fun DecisionContentResultsPreview() {
    NobodyWhoStarterTheme {
        DecisionContent(
            diaryEntry = DEFAULT_DIARY_ENTRY,
            onDiaryEntryChange = {},
            isProcessing = false,
            result = DecisionResult(
                topics = mapOf("work" to 0.02, "relationships" to 0.31, "health" to 0.05, "leisure" to 0.62),
                stressed = 0.04,
                moodScore = 1.91,
                duration = 840.milliseconds,
            ),
            hasResults = true,
            errorMessage = null,
            onClassify = {},
        )
    }
}
