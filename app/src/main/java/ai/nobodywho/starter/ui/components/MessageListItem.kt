package ai.nobodywho.starter.ui.components

import ai.nobodywho.starter.speech.SpeechManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.util.UUID

enum class MessageRole { User, Assistant }

data class ChatMessage(
    val role: MessageRole,
    val content: String,
    val id: String = UUID.randomUUID().toString(),
)

@Composable
fun MessageListItem(
    message: ChatMessage,
    modifier: Modifier = Modifier,
    isStreaming: Boolean = false,
) {
    when (message.role) {
        MessageRole.User -> Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                text = message.content,
                modifier = Modifier
                    .padding(start = 60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(12.dp),
            )
        }
        MessageRole.Assistant -> Column(modifier.fillMaxWidth()) {
            if (isStreaming) {
                StreamingMarkdownText(text = message.content)
            } else {
                MarkdownText(text = message.content)
            }
            if (!isStreaming) {
                SpeakerButton(message)
            }
        }
    }
}

@Composable
private fun SpeakerButton(message: ChatMessage) {
    val isPlaying = SpeechManager.isPlaying(message.id)
    val tint = MaterialTheme.colorScheme.onSurfaceVariant

    IconButton(
        onClick = { SpeechManager.toggle(message) },
        modifier = Modifier.size(32.dp),
    ) {
        Box(Modifier.widthIn(min = 16.dp)) {
            if (SpeechManager.isPreparing(message.id)) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = tint)
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.StopCircle else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isPlaying) "Stop speaking message" else "Speak message",
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MessageListItemPreview() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MessageListItem(ChatMessage(MessageRole.User, "Hello!"))
        MessageListItem(
            ChatMessage(MessageRole.Assistant, "Hi there! How can I help you today? I'm an helpful assistant.")
        )
    }
}
