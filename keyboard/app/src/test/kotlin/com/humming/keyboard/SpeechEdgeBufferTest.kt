package com.humming.keyboard

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechEdgeBufferTest {
    @Test fun addsOriginalAudioAroundDetectedSpeech() {
        val history = SpeechEdgeBuffer(16, lead = 2, tail = 3)
        history.append(floatArrayOf(1f, 2f, 3f, 4f))
        assertFalse(history.hasTail(2, 2))
        history.append(floatArrayOf(5f, 6f, 7f, 8f))
        assertTrue(history.hasTail(2, 2))
        assertArrayEquals(floatArrayOf(1f, 2f, 3f, 4f, 5f, 6f, 7f),
            history.withEdges(2, floatArrayOf(3f, 4f)), 0f)
    }

    @Test fun stopDoesNotInventAudioAndStartDoesNotGoBeforeRecording() {
        val history = SpeechEdgeBuffer(16, lead = 4, tail = 4)
        history.append(floatArrayOf(1f, 2f, 3f))
        assertArrayEquals(floatArrayOf(1f, 2f, 3f), history.withEdges(0, floatArrayOf(1f, 2f)), 0f)
    }

    @Test fun boundedHistoryCannotReplaceLostSamplesWithNewerAudio() {
        val history = SpeechEdgeBuffer(4, lead = 2, tail = 2)
        history.append(floatArrayOf(0f, 1f, 2f, 3f, 4f, 5f, 6f))
        assertArrayEquals(floatArrayOf(3f, 4f, 5f, 6f), history.withEdges(4, floatArrayOf(4f)), 0f)
        assertArrayEquals(floatArrayOf(0f), history.withEdges(0, floatArrayOf(0f)), 0f)
    }
}
