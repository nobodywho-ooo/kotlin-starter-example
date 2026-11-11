package ai.nobodywho.starter.ui.screens

import android.util.Log
import ai.nobodywho.starter.ai.AiService
import ai.nobodywho.starter.ui.components.ChatMessage
import ai.nobodywho.starter.ui.components.InputBar
import ai.nobodywho.starter.ui.components.MessageListItem
import ai.nobodywho.starter.ui.components.MessageRole
import ai.nobodywho.starter.ui.components.ModelLoadingContainer
import ai.nobodywho.starter.ui.components.ScreenScaffold
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.conflate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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

class ChatViewModel : ViewModel() {
    val messages = mutableStateListOf<ChatMessage>()
    var inputText by mutableStateOf("")
    var isStreaming by mutableStateOf(false)
        private set

    fun send() {
        val userInput = inputText.trim()
        if (userInput.isEmpty() || isStreaming) return
        val chat = AiService.chat ?: return

        messages += ChatMessage(MessageRole.User, userInput)
        messages += ChatMessage(MessageRole.Assistant, "")
        inputText = ""
        isStreaming = true

        viewModelScope.launch {
            try {
                val stream = withContext(Dispatchers.IO) { chat.ask(userInput) }
                var accumulated = ""
                stream.asFlow().flowOn(Dispatchers.IO).collect { token ->
                    accumulated += token
                    updateLastMessage(accumulated)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AiService.TAG, "ChatScreen failed", e)
                updateLastMessage("Error: ${e.message}")
            } finally {
                isStreaming = false
            }
        }
    }

    /** Asks the model to stop; the stream then ends on its own and `isStreaming` resets. */
    fun stopStreaming() {
        if (isStreaming) AiService.chat?.stopGeneration()
    }

    private fun updateLastMessage(content: String) {
        val last = messages.lastIndex
        if (last >= 0) messages[last] = messages[last].copy(content = content)
    }
}

@Composable
fun ChatScreen(viewModel: ChatViewModel = viewModel()) {
    ScreenScaffold(title = "Chat") { padding ->
        Box(Modifier.padding(padding)) {
            ModelLoadingContainer(
                state = AiService.chatState,
                load = { AiService.loadChat() },
            ) {
                ChatContent(viewModel)
            }
        }
    }
}

@Composable
private fun ChatContent(viewModel: ChatViewModel) {
    val listState = rememberLazyListState()
    val messages = viewModel.messages

    DisposableEffect(Unit) {
        onDispose { viewModel.stopStreaming() }
    }

    // Follow the answer while it streams, unless the user scrolled up to read.
    var followAnswer by remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect {
            if (it is DragInteraction.Start) followAnswer = false
        }
    }
    LaunchedEffect(listState) {
        // Back at the bottom: follow again.
        snapshotFlow { listState.isScrollInProgress to listState.canScrollForward }
            .collect { (scrolling, canScrollForward) ->
                if (!scrolling && !canScrollForward) followAnswer = true
            }
    }

    // A new question was sent: show it and follow the answer.
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            followAnswer = true
            listState.scrollToItem(messages.lastIndex, Int.MAX_VALUE)
        }
    }

    // New tokens: stay at the bottom, scrolling at most once per frame (not once per token).
    LaunchedEffect(listState) {
        snapshotFlow { messages.lastOrNull()?.content?.length }
            .conflate()
            .collect {
                withFrameNanos { }
                if (followAnswer && messages.isNotEmpty()) {
                    listState.scrollToItem(messages.lastIndex, Int.MAX_VALUE)
                }
            }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (messages.isEmpty()) {
                EmptyChat(Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(messages, key = { it.id }) { message ->
                        if (message.content.isEmpty()) {
                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            MessageListItem(
                                message = message,
                                isStreaming = viewModel.isStreaming && message.id == messages.last().id,
                            )
                        }
                    }
                }
            }
        }

        InputBar(
            text = viewModel.inputText,
            onTextChange = { viewModel.inputText = it },
            isStreaming = viewModel.isStreaming,
            onSend = viewModel::send,
            onStop = viewModel::stopStreaming,
            modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
        )
    }
}

@Composable
private fun EmptyChat(modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            Icons.Filled.ChatBubble,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.size(56.dp),
        )
        Text("Start a chat", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
