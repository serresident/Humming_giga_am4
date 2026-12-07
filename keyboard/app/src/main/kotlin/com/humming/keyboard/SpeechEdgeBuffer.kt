package com.humming.keyboard

/** Bounded, session-local audio history indexed in the detector's input timebase. */
internal class SpeechEdgeBuffer(capacity: Int, private val lead: Int, private val tail: Int) {
    private val history = FloatArray(capacity)
    var end: Long = 0
        private set

    init {
        require(capacity > 0 && lead >= 0 && tail >= 0)
    }

    fun append(chunk: FloatArray) {
        for (sample in chunk) {
            history[(end % history.size).toInt()] = sample
            end++
        }
    }

    fun hasTail(start: Long, speechSize: Int): Boolean = end >= start + speechSize + tail

    fun withEdges(start: Long, speech: FloatArray): FloatArray {
        val oldest = (end - history.size).coerceAtLeast(0)
        val speechEnd = start + speech.size
        val first = maxOf(oldest, start - lead)
        val prefix = (start - first).coerceAtLeast(0).toInt()
        val suffix = if (speechEnd >= oldest) {
            (minOf(end, speechEnd + tail) - speechEnd).coerceAtLeast(0).toInt()
        } else 0
        return FloatArray(prefix + speech.size + suffix).also { result ->
            for (i in 0 until prefix) result[i] = history[((first + i) % history.size).toInt()]
            speech.copyInto(result, prefix)
            for (i in 0 until suffix) result[prefix + speech.size + i] = history[((speechEnd + i) % history.size).toInt()]
        }
    }
}
