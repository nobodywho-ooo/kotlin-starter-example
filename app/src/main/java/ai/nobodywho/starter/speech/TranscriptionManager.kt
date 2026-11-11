package ai.nobodywho.starter.speech

import android.util.Log
import ai.nobodywho.SpeechToText
import ai.nobodywho.starter.ai.AiService
import android.Manifest
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.annotation.RequiresPermission
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Records speech from the microphone and transcribes it with the NobodyWho
 * speech-to-text (Whisper) model.
 */
object TranscriptionManager {

    enum class Phase { Idle, Recording, Transcribing }

    // Mono 16 kHz 16-bit PCM — the format Whisper expects.
    private const val SAMPLE_RATE = 16_000

    var phase by mutableStateOf(Phase.Idle)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recorder: AudioRecord? = null
    private var readJob: Job? = null
    private var samples = ShortArray(0)
    private var sampleCount = 0

    /** Call only once the RECORD_AUDIO permission has been granted. */
    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun startRecording() {
        if (phase != Phase.Idle) return
        errorMessage = null

        // Start loading the model while the user is speaking.
        AiService.loadStt()

        try {
            val minBuffer = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuffer * 2,
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                throw IllegalStateException("Could not start recording from the microphone.")
            }

            samples = ShortArray(SAMPLE_RATE * 10)
            sampleCount = 0
            recorder.startRecording()
            this.recorder = recorder
            phase = Phase.Recording

            readJob = scope.launch(Dispatchers.IO) {
                val buffer = ShortArray(minBuffer)
                while (isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read <= 0) break
                    append(buffer, read)
                }
            }
        } catch (e: Exception) {
            Log.e(AiService.TAG, "TranscriptionManager failed", e)
            errorMessage = e.message
            teardownRecording()
            phase = Phase.Idle
        }
    }

    suspend fun stopAndTranscribe(): String? {
        val recorder = recorder ?: return null
        if (phase != Phase.Recording) return null

        recorder.stop()
        readJob?.join()
        teardownRecording()
        phase = Phase.Transcribing

        return try {
            val stt = loadStt()
            val pcm = synchronized(this) { samples.copyOf(sampleCount) }.toList()
            val text = withContext(Dispatchers.IO) {
                stt.transcribePcm(pcm, SAMPLE_RATE.toUInt()).completed()
            }
            sanitize(text).ifEmpty { null }
        } catch (e: Exception) {
            Log.e(AiService.TAG, "TranscriptionManager failed", e)
            errorMessage = e.message
            null
        } finally {
            samples = ShortArray(0)
            sampleCount = 0
            phase = Phase.Idle
        }
    }

    fun cancel() {
        if (phase != Phase.Recording) return
        teardownRecording()
        phase = Phase.Idle
    }

    fun clearError() {
        errorMessage = null
    }

    @Synchronized
    private fun append(buffer: ShortArray, count: Int) {
        if (sampleCount + count > samples.size) {
            samples = samples.copyOf(maxOf(samples.size * 2, sampleCount + count))
        }
        buffer.copyInto(samples, destinationOffset = sampleCount, endIndex = count)
        sampleCount += count
    }

    private fun teardownRecording() {
        readJob?.cancel()
        readJob = null
        recorder?.run {
            if (recordingState == AudioRecord.RECORDSTATE_RECORDING) stop()
            release()
        }
        recorder = null
    }

    private suspend fun loadStt(): SpeechToText {
        AiService.stt?.let { return it }
        AiService.loadStt().join()
        return AiService.stt ?: error("The speech-to-text model could not be loaded.")
    }

    /**
     * Strips Whisper's non-speech markers (e.g. `[BLANK_AUDIO]`, `[MUSIC]`,
     * `[ Silence ]`) and normalizes the whitespace they leave behind.
     */
    private fun sanitize(raw: String): String =
        raw.replace(Regex("""\[[^\]]*\]"""), " ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
}
