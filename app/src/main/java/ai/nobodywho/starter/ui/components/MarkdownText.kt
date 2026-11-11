package ai.nobodywho.starter.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.model.rememberMarkdownState
import com.mikepenz.markdown.model.rememberStreamingMarkdownState

/**
 * Renders finished Markdown text (e.g. a completed chat answer).
 *
 * The text is parsed right away on first display, so the message never shows up empty
 * (no jump when it scrolls back into view, or when a streamed answer switches to this view).
 * For text that grows token by token, use [StreamingMarkdownText] instead.
 */
@Composable
fun MarkdownText(text: String, modifier: Modifier = Modifier) {
    val state = rememberMarkdownState(
        content = text,
        // Keep showing the previous render while a new version of the text is parsed.
        retainState = true,
        // Parse the first version synchronously: one parse of a finished answer is cheap.
        immediate = true,
    )
    Markdown(markdownState = state, modifier = modifier.fillMaxWidth())
}

/**
 * Renders Markdown text that is still being generated, like `streamdown` on React Native.
 *
 * Only the new part of [text] is fed to the parser on each update: finished blocks
 * (paragraphs, lists, code blocks...) are parsed once and stay as they are, and only the
 * last, unfinished block is parsed again. When [text] no longer continues what was already
 * rendered (e.g. it was reset for a new answer), rendering starts over.
 */
@Composable
fun StreamingMarkdownText(text: String, modifier: Modifier = Modifier) {
    var generation by remember { mutableIntStateOf(0) }

    key(generation) {
        val state = rememberStreamingMarkdownState()

        LaunchedEffect(state, text) {
            val rendered = state.content
            when {
                !text.startsWith(rendered) -> generation++
                text.length > rendered.length -> state.append(text.substring(rendered.length))
            }
        }

        Markdown(streamingMarkdownState = state, modifier = modifier.fillMaxWidth())
    }
}

@Preview(showBackground = true)
@Composable
private fun MarkdownTextPreview() {
    MarkdownText(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        text = """
            # Heading 1

            ## Heading 2

            This is a paragraph with **bold**, *italic*, and `inline code`.

            ### List

            - First item
            - Second item
            - Third item with a [link](https://example.com)

            ### Code Block

            ```kotlin
            fun greet(name: String) = "Hello, ${'$'}name!"
            ```

            > This is a blockquote with some wisdom.

            That's all folks!
        """.trimIndent(),
    )
}
