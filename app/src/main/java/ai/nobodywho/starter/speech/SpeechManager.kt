package ai.nobodywho.starter.speech

import android.util.Log
import ai.nobodywho.TextToSpeech
import ai.nobodywho.starter.ai.AiService
import ai.nobodywho.starter.ui.components.ChatMessage
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Speaks chat messages out loud with the NobodyWho text-to-speech model. */
object SpeechManager {

    /** Message currently being prepared (model loading + synthesizing). */
    var preparingMessageId by mutableStateOf<String?>(null)
        private set

    /** Message currently playing back. */
    var playingMessageId by mutableStateOf<String?>(null)
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null
    private var player: MediaPlayer? = null

    fun isPreparing(id: String) = preparingMessageId == id
    fun isPlaying(id: String) = playingMessageId == id

    /** Speaks the message, or stops if it is already the active one. */
    fun toggle(message: ChatMessage) {
        if (preparingMessageId == message.id || playingMessageId == message.id) {
            stop()
        } else {
            speak(message)
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        player?.release()
        player = null
        preparingMessageId = null
        playingMessageId = null
    }

    private fun speak(message: ChatMessage) {
        stop()

        val id = message.id
        preparingMessageId = id

        job = scope.launch {
            try {
                val tts = loadTts()
                val wav = withContext(Dispatchers.IO) { tts.synthesize(message.content) }
                ensureActive()
                play(wav, id)
            } catch (e: CancellationException) {
                // Superseded or explicitly stopped; state already reset.
                throw e
            } catch (e: Exception) {
                Log.e(AiService.TAG, "SpeechManager failed", e)
                if (preparingMessageId == id) preparingMessageId = null
            }
        }
    }

    private suspend fun loadTts(): TextToSpeech {
        AiService.tts?.let { return it }
        AiService.loadTts().join()
        return AiService.tts ?: error("The text-to-speech model could not be loaded.")
    }

    private suspend fun play(wav: ByteArray, id: String) {
        // MediaPlayer needs a file (or a data source); write the WAV bytes to the cache.
        val file = File(AiService.appContext.cacheDir, "tts.wav")
        withContext(Dispatchers.IO) { file.writeBytes(wav) }

        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            setDataSource(file.absolutePath)
            setOnCompletionListener { playbackFinished(id) }
            prepare()
        }
        this.player = player

        preparingMessageId = null
        playingMessageId = id
        player.start()
    }

    private fun playbackFinished(id: String) {
        if (playingMessageId != id) return
        player?.release()
        player = null
        playingMessageId = null
    }
}
