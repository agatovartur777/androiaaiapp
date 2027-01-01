package com.example.aichat

import com.example.aichat.data.model.StreamEvent
import com.example.aichat.data.remote.ChatParsing
import com.example.aichat.data.remote.SseAccumulator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uses the real SseAccumulator and ChatParsing, the same path the stream takes. */
class SseParsingTest {

    @Test
    fun dataLineWithDeltaContentGivesTheText() {
        val acc = SseAccumulator()
        val payloads = acc.feed("""data: {"choices":[{"delta":{"content":"привет"}}]}""")
        assertEquals(1, payloads.size)
        val events = ChatParsing.parseStreamPayload(payloads.single())
        assertEquals(listOf<StreamEvent>(StreamEvent.Text("привет")), events)
    }

    @Test
    fun commentAndBlankLinesGiveNothing() {
        val acc = SseAccumulator()
        assertTrue(acc.feed(": ping").isEmpty())
        assertTrue(acc.feed("").isEmpty())
        assertTrue(acc.flush().isEmpty())
    }

    @Test
    fun doneMarkerIsReportedAsEnd() {
        val acc = SseAccumulator()
        assertEquals(listOf(SseAccumulator.DONE_MARKER), acc.feed("data: [DONE]"))
    }
}
