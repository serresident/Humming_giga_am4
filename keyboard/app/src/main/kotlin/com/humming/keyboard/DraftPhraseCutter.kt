package com.humming.keyboard

import kotlin.math.abs
import kotlin.math.sqrt

/** Small streaming recognizer: its text is never committed to the keyboard. */
internal interface DraftEndpoint {
    fun accept(audio: FloatArray): DraftSignal
    fun finish(): Boolean
    fun reset()
    fun release()
}

internal data class DraftSignal(val hasWords: Boolean, val endpoint: Boolean)

internal class DraftPhraseCutter(
    private val draft: DraftEndpoint,
    private val emit: (FloatArray) -> Unit,
) {
    private val leveler = SpeechLeveler()
    private val audio = FloatArray(16_000 * 16)
    private var buffered = 0
    private var block = FloatArray(1600)
    private var filled = 0
    private var hasWords = false
    private var done = false

    fun feed(source: ShortArray, count: Int) {
        if (done) return
        var at = 0
        while (at < count) {
            val n = minOf(count - at, block.size - filled)
            repeat(n) { block[filled + it] = source[at + it] / 32768f }
            filled += n
            at += n
            if (filled == block.size) {
                accept(block)
                filled = 0
            }
        }
    }

    private fun accept(frame: FloatArray) {
        leveler.apply(frame)
        if (!hasWords && frame.all { abs(it) < 0.00001f }) return
        frame.copyInto(audio, buffered)
        buffered += frame.size
        val s = draft.accept(frame)
        hasWords = s.hasWords
        val forced = buffered >= 240_000
        if (s.endpoint || forced) {
            if (hasWords) {
                val cut = PhraseBoundaries.cut(audio, buffered, if (forced) 96_000 else 27_200)
                send(cut)
                audio.copyInto(audio, 0, cut, buffered)
                buffered -= cut
            } else if (forced) {
                // Bound memory even for a long input with no Russian draft tokens.
                val keep = minOf(3200, buffered)
                audio.copyInto(audio, 0, buffered - keep, buffered)
                buffered = keep
            }
            draft.reset()
            hasWords = false
        }
    }

    fun finish() {
        if (done) return
        if (filled > 0) accept(block.copyOf(filled))
        if (draft.finish() && buffered > 0) send(buffered)
        buffered = 0
        done = true
    }

    private fun send(end: Int) {
        val (a, b) = PhraseBoundaries.edges(audio, end)
        if (b > a) emit(audio.copyOfRange(a, b))
    }
}

internal object PhraseBoundaries {
    fun cut(audio: FloatArray, end: Int, lookback: Int): Int {
        var bestAt = end
        var bestEnergy = Float.POSITIVE_INFINITY
        var at = (end - lookback).coerceAtLeast(0)
        while (at + 480 < end) {
            val e = power(audio, at, at + 480)
            if (e <= bestEnergy) {
                bestAt = at + 240
                bestEnergy = e
            }
            at += 241
        }
        return bestAt
    }

    fun edges(audio: FloatArray, length: Int): Pair<Int, Int> {
        if (length == 0) return 0 to 0
        val frames = FloatArray((length + 319) / 320) {
            power(audio, it * 320, minOf(length, (it + 1) * 320))
        }
        val floor = frames.sortedArray()[frames.size / 20]
        val threshold = maxOf(1e-8f, floor * 10f)
        val first = frames.indexOfFirst { it > threshold }
        if (first < 0) return 0 to length
        val last = frames.indexOfLast { it > threshold }
        return maxOf(0, first * 320 - 3200) to minOf(length, (last + 1) * 320 + 4800)
    }
}

private fun power(samples: FloatArray, a: Int, b: Int): Float {
    var sum = 0f
    for (i in a until b) sum += samples[i] * samples[i]
    return sum / maxOf(1, b - a)
}

internal class SpeechLeveler {
    private var floor = 1f
    private var speech = .01f
    private var gain = 1f

    fun apply(samples: FloatArray) {
        for (start in samples.indices step 160) {
            val stop = minOf(start + 160, samples.size)
            val energy = power(samples, start, stop)
            floor = if (energy < floor) maxOf(1e-12f, energy) else floor * 1.002f
            if (energy > floor * 10f) speech += (energy - speech) * .05f
            val wanted = minOf(sqrt(.01f / speech), sqrt(1e-5f / floor)).coerceIn(1f, 31.6f)
            val speed = if (wanted > gain * 2f || wanted * 2f < gain) 1.03f else 1.007f
            gain = wanted.coerceIn(gain / speed, gain * speed)
            for (i in start until stop) samples[i] = (samples[i] * gain).coerceIn(-1f, 1f)
        }
    }
}
