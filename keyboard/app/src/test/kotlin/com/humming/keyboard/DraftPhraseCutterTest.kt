package com.humming.keyboard

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class DraftPhraseCutterTest {
    private class Fake(private val endpointAt: Int = Int.MAX_VALUE, private val words: Boolean = true) : DraftEndpoint {
        var calls = 0
        var resets = 0
        var ends = 0
        override fun accept(audio: FloatArray): DraftSignal = DraftSignal(words, ++calls == endpointAt)
        override fun reset() { resets++ }
        override fun finish(): Boolean { ends++; return words && (calls > 0) }
        override fun release() {}
    }

    @Test fun quietGapIsUsedInsteadOfTheEndOfTheBuffer() {
        val audio = FloatArray(32_000) { if (it in 18_000..<22_000) 0f else 0.4f }
        assertTrue(PhraseBoundaries.cut(audio, audio.size, 24_000) in 18_000..22_000)
    }

    @Test fun edgeTrimmingKeepsRealPreAndPostRoll() {
        val audio = FloatArray(48_000) { if (it in 16_000..<24_000) 0.1f else 0.00001f }
        assertEquals(12_800 to 28_800, PhraseBoundaries.edges(audio, audio.size))
    }

    @Test fun trailingPartialBlockIsFlushedOnce() {
        val draft = Fake()
        val emitted = mutableListOf<FloatArray>()
        val cutter = DraftPhraseCutter(draft, emitted::add)
        val clip = ShortArray(1753) { 1500 }
        cutter.feed(clip, clip.size)
        cutter.finish()
        cutter.finish()
        assertEquals(2, draft.calls)
        assertEquals(1, draft.ends)
        assertEquals(1753, emitted.single().size)
    }

    @Test fun endpointUsesEachSideOfTheCutOnlyOnce() {
        val draft = Fake(endpointAt = 4)
        val emitted = mutableListOf<FloatArray>()
        val cutter = DraftPhraseCutter(draft, emitted::add)
        val clip = ShortArray(6400) { when (it / 1600) { 0 -> 1000; 1 -> 30; else -> -2000 } }
        cutter.feed(clip, clip.size)
        cutter.finish()
        assertEquals(1, draft.resets)
        assertEquals(2, emitted.size)
        assertTrue(emitted[0].none { it < 0 })
        assertTrue(emitted[1].none { it > .01f })
        assertTrue(emitted.sumOf { it.size } <= clip.size)
    }

    @Test fun noWordsNeverCommitsAndTheBufferRemainsBounded() {
        val draft = Fake(words = false)
        val emitted = mutableListOf<FloatArray>()
        val cutter = DraftPhraseCutter(draft, emitted::add)
        val noise = ShortArray(1600) { 160 }
        repeat(400) { cutter.feed(noise, noise.size) }
        cutter.finish()
        assertTrue(draft.resets >= 2)
        assertTrue(emitted.isEmpty())
    }

    @Test fun levelerRaisesQuietSpeechWithoutClipping() {
        val gain = SpeechLeveler()
        repeat(10) { gain.apply(FloatArray(1600)) }
        var peak = 0f
        repeat(30) {
            val quiet = FloatArray(1600) { 0.003f }
            gain.apply(quiet)
            peak = quiet.maxOf { abs(it) }
        }
        assertTrue(peak > 0.015f)
        val loud = FloatArray(1600) { 0.95f }
        gain.apply(loud)
        assertTrue(loud.all { it <= 1f && it >= -1f })
    }

    @Test fun draftWeightsAreSeparateFromTheFinalModelChoices() {
        val draft = VoiceModels.ZIPFORMER_RU
        assertFalse(VoiceModels.all.contains(draft))
        assertEquals(draft.downloadBytes, draft.individualFiles.values.sumOf { it.first })
        assertEquals(draft.files.toSet(), draft.individualFiles.keys)
        assertTrue(draft.individualFiles.values.all { it.second.matches(Regex("[0-9a-f]{64}")) })
    }
}
