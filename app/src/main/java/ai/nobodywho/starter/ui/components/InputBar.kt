package ai.nobodywho.starter.ui.components

import ai.nobodywho.starter.speech.TranscriptionManager
import ai.nobodywho.starter.speech.TranscriptionManager.Phase
import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

private val IconSize = 24.dp
private val StopRed = Color(0xFFFF3B30)

/** Chat input with a microphone (speech-to-text), a text field and a send / stop button. */
@Composable
fun InputBar(
    text: String,
    onTextChange: (String) -> Unit,
    isStreaming: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val phase = TranscriptionManager.phase
    val isEmpty = text.isBlank()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            @Suppress("MissingPermission")
            TranscriptionManager.startRecording()
        } else {
            Toast.makeText(context, "Microphone access is needed to transcribe speech.", Toast.LENGTH_SHORT).show()
        }
    }

    val errorMessage = TranscriptionManager.errorMessage
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
            TranscriptionManager.clearError()
        }
    }

    fun micTapped() {
        when (phase) {
            Phase.Idle -> {
                focusManager.clearFocus()
                val granted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    TranscriptionManager.startRecording()
                } else {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
            Phase.Recording -> scope.launch {
                TranscriptionManager.stopAndTranscribe()?.let { transcript ->
                    val existing = text.trim()
                    onTextChange(if (existing.isEmpty()) transcript else "$existing $transcript")
                }
            }
            Phase.Transcribing -> Unit
        }
    }

    val placeholder = when (phase) {
        Phase.Recording -> "Listening…"
        Phase.Transcribing -> "Transcribing…"
        Phase.Idle -> if (isStreaming) "Thinking..." else "Ask something..."
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.surfaceContainerHigh else Color.White,
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MicButton(phase = phase, enabled = !isStreaming, onClick = ::micTapped)

            TextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier.weight(1f),
                enabled = !isStreaming,
                placeholder = { Text(placeholder) },
                maxLines = 5,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
            )

            if (isStreaming) {
                IconButton(onClick = onStop) {
                    Icon(
                        Icons.Outlined.StopCircle,
                        contentDescription = "Stop generating",
                        tint = StopRed,
                        modifier = Modifier.size(IconSize),
                    )
                }
            } else {
                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        onSend()
                    },
                    enabled = !isEmpty,
                ) {
                    Text("Send", fontWeight = if (isEmpty) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun MicButton(phase: Phase, enabled: Boolean, onClick: () -> Unit) {
    when (phase) {
        Phase.Transcribing -> Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        }
        Phase.Recording -> {
            val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
                initialValue = 1f,
                targetValue = 0.3f,
                animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                label = "pulseAlpha",
            )
            IconButton(onClick = onClick) {
                Icon(
                    Icons.Filled.StopCircle,
                    contentDescription = "Stop recording",
                    tint = StopRed,
                    modifier = Modifier
                        .size(IconSize)
                        .alpha(pulse),
                )
            }
        }
        Phase.Idle -> IconButton(onClick = onClick, enabled = enabled) {
            Icon(
                Icons.Filled.Mic,
                contentDescription = "Dictate",
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(IconSize - 2.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InputBarPreview() {
    Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        InputBar(text = "", onTextChange = {}, isStreaming = false, onSend = {}, onStop = {})
        InputBar(text = "Hello", onTextChange = {}, isStreaming = false, onSend = {}, onStop = {})
        InputBar(text = "", onTextChange = {}, isStreaming = true, onSend = {}, onStop = {})
    }
}
