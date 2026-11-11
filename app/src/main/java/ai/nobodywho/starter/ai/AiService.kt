package ai.nobodywho.starter.ai

import ai.nobodywho.Chat
import ai.nobodywho.CrossEncoder
import ai.nobodywho.Encoder
import ai.nobodywho.Model
import ai.nobodywho.SamplerConfig
import ai.nobodywho.SpeechToText
import ai.nobodywho.TextToSpeech
import ai.nobodywho.Tool
import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

sealed interface ModelState {
    data object NotLoaded : ModelState
    data object Loading : ModelState
    data object Ready : ModelState
    data class Error(val message: String) : ModelState
}

/**
 * Owns every NobodyWho model used by the app and exposes their loading state to Compose.
 *
 * Each `load*` function is idempotent: calling it while the model is loading or ready
 * returns the in-flight (or completed) job instead of loading the model twice.
 */
@SuppressLint("StaticFieldLeak") // Only the application context is stored.
object AiService {

    private enum class Slot {
        Chat, ToolCallingChat, VisionHearingChat, Encoder, CrossEncoder, Tts, Stt, Decision
    }

    private object ModelFile {
        const val CHAT = "chat-model.gguf"
        const val PROJECTION = "projection-model.gguf"
        const val EMBEDDING = "embedding-model.gguf"
        const val RERANKER = "reranker-model.gguf"
    }

    const val TAG = "NobodyWhoStarter"

    lateinit var appContext: Context
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val states = mutableStateMapOf<Slot, ModelState>()
    private val jobs = mutableMapOf<Slot, Job>()

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    // region State

    val chatState: ModelState get() = state(Slot.Chat)
    val toolCallingChatState: ModelState get() = state(Slot.ToolCallingChat)
    val visionHearingChatState: ModelState get() = state(Slot.VisionHearingChat)
    val encoderState: ModelState get() = state(Slot.Encoder)
    val crossEncoderState: ModelState get() = state(Slot.CrossEncoder)
    val ttsState: ModelState get() = state(Slot.Tts)
    val sttState: ModelState get() = state(Slot.Stt)
    val decisionState: ModelState get() = state(Slot.Decision)

    @Volatile var chat: Chat? = null; private set
    @Volatile var toolCallingChat: Chat? = null; private set
    @Volatile var visionHearingChat: Chat? = null; private set
    @Volatile var encoder: Encoder? = null; private set
    @Volatile var crossEncoder: CrossEncoder? = null; private set
    @Volatile var tts: TextToSpeech? = null; private set
    @Volatile var stt: SpeechToText? = null; private set
    @Volatile var decision: DecisionCompat? = null; private set

    private fun state(slot: Slot): ModelState = states[slot] ?: ModelState.NotLoaded

    // endregion

    // region Chat

    fun loadChat(
        useGpu: Boolean = true,
        systemPrompt: String? = null,
        sampler: SamplerConfig? = null,
        contextSize: UInt = 4096u,
    ): Job = load(Slot.Chat) {
        chat = Chat.fromPath(
            modelPath = modelPath(ModelFile.CHAT),
            useGpu = useGpu,
            systemPrompt = systemPrompt,
            contextSize = contextSize,
            sampler = sampler,
        )
    }

    // endregion

    // region Tool-calling chat

    fun loadToolCallingChat(
        useGpu: Boolean = true,
        tools: List<Tool> = emptyList(),
        systemPrompt: String? = null,
        sampler: SamplerConfig? = null,
        contextSize: UInt = 4096u,
    ): Job = load(Slot.ToolCallingChat) {
        toolCallingChat = Chat.fromPath(
            modelPath = modelPath(ModelFile.CHAT),
            useGpu = useGpu,
            systemPrompt = systemPrompt,
            contextSize = contextSize,
            tools = tools,
            sampler = sampler,
        )
    }

    // endregion

    // region Vision + hearing chat

    /**
     * Runs on the CPU by default. With a projection model, NobodyWho sizes llama.cpp's batch to
     * the whole context, so a model with a large vocabulary like Gemma (262k tokens) needs a
     * multi-GB output buffer: more than a single GPU allocation allows on many Android GPUs
     * (e.g. Adreno through OpenCL fails above ~1k tokens, too small for two images or the audio
     * sample). The CPU backend has no such limit.
     */
    fun loadVisionHearingChat(
        useGpu: Boolean = false,
        systemPrompt: String? = null,
        contextSize: UInt = 4096u,
    ): Job = load(Slot.VisionHearingChat) {
        val model = Model.load(
            modelPath = modelPath(ModelFile.CHAT),
            useGpu = useGpu,
            projectionModelPath = modelPath(ModelFile.PROJECTION),
        )
        visionHearingChat = Chat(
            model = model,
            systemPrompt = systemPrompt,
            contextSize = contextSize,
        )
    }

    // endregion

    // region Encoder (embeddings)

    fun loadEncoder(
        useGpu: Boolean = true,
        contextSize: UInt? = null,
    ): Job = load(Slot.Encoder) {
        encoder = Encoder.fromPath(
            modelPath = modelPath(ModelFile.EMBEDDING),
            useGpu = useGpu,
            contextSize = contextSize,
        )
    }

    // endregion

    // region Cross-encoder (reranker)

    fun loadCrossEncoder(
        useGpu: Boolean = true,
        contextSize: UInt? = null,
    ): Job = load(Slot.CrossEncoder) {
        crossEncoder = CrossEncoder.fromPath(
            modelPath = modelPath(ModelFile.RERANKER),
            useGpu = useGpu,
            contextSize = contextSize,
        )
    }

    // endregion

    // region Text-to-speech

    fun loadTts(
        source: String = "hf://NobodyWho/Kokoro-82M",
        voice: String = "bf_emma",
        language: String = "en-gb",
    ): Job = load(Slot.Tts) {
        tts = TextToSpeech.load(
            source = source,
            voice = voice,
            language = language,
        )
    }

    // endregion

    // region Speech-to-text

    fun loadStt(
        source: String = "hf://onnx-community/whisper-base",
        language: String? = null,
        quantization: String? = null,
    ): Job = load(Slot.Stt) {
        stt = SpeechToText.load(
            source = source,
            language = language,
            quantization = quantization,
        )
    }

    // endregion

    // region Decision

    fun loadDecision(
        modelPath: String = "hf://ggml-org/Laya-GGUF/Laya-Q8_0.gguf",
        useGpu: Boolean = true,
        contextSize: UInt = 1024u,
    ): Job = load(Slot.Decision) {
        // DecisionCompat works around a crash of ai.nobodywho.Decision on Android (see its docs).
        decision = DecisionCompat.fromPath(
            modelPath = modelPath,
            useGpu = useGpu,
            contextSize = contextSize,
        )
    }

    // endregion

    // region Dispose

    fun dispose() {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        listOfNotNull(chat, toolCallingChat, visionHearingChat, encoder, crossEncoder, tts, stt, decision)
            .forEach { it.close() }
        chat = null
        toolCallingChat = null
        visionHearingChat = null
        encoder = null
        crossEncoder = null
        tts = null
        stt = null
        decision = null
        states.clear()
    }

    // endregion

    // region Helpers

    private val completedJob: Job = Job().apply { complete() }

    private fun load(slot: Slot, block: suspend () -> Unit): Job {
        jobs[slot]?.takeIf { it.isActive }?.let { return it }
        if (state(slot) == ModelState.Ready) return completedJob

        states[slot] = ModelState.Loading
        val job = scope.launch {
            states[slot] = try {
                withContext(Dispatchers.IO) { block() }
                ModelState.Ready
            } catch (e: CancellationException) {
                states[slot] = ModelState.NotLoaded
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Failed to load $slot", e)
                ModelState.Error(e.message ?: e.toString())
            }
        }
        jobs[slot] = job
        return job
    }

    /** Directory where `scripts/download_*.sh` push models with `adb`. */
    val modelsDir: File get() = File(appContext.getExternalFilesDir(null), "models")

    /**
     * Resolves a model file to an absolute path the native library can read.
     *
     * Models are looked up in [modelsDir] first (pushed with `adb` by the download scripts),
     * then in `src/main/assets` (copied once to internal storage, since native code
     * cannot read files packed inside the APK).
     */
    private fun modelPath(fileName: String): String =
        findModel(fileName) ?: throw IOException(
            "Model file '$fileName' not found. Run the download scripts in ./scripts " +
                "(see README) or add it to app/src/main/assets."
        )

    /** Like [modelPath], but returns null when the model is missing. */
    private fun findModel(fileName: String): String? {
        val pushed = File(modelsDir, fileName)
        if (pushed.isFile) return pushed.absolutePath
        return try {
            assetPath(fileName)
        } catch (_: IOException) {
            null
        }
    }

    /** Copies an asset to internal storage (once) and returns its absolute path. */
    fun assetPath(fileName: String): String {
        val target = File(appContext.filesDir, "assets/$fileName")
        if (target.isFile) return target.absolutePath

        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "$fileName.tmp")
        appContext.assets.open(fileName).use { input ->
            tmp.outputStream().use { output -> input.copyTo(output, bufferSize = 1 shl 20) }
        }
        if (!tmp.renameTo(target)) throw IOException("Could not copy asset '$fileName'.")
        return target.absolutePath
    }

    // endregion
}
