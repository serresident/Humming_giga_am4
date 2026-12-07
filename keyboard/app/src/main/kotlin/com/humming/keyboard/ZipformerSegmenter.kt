package com.humming.keyboard

import android.content.Context
import android.util.Log
import com.k2fsa.sherpa.onnx.EndpointConfig
import com.k2fsa.sherpa.onnx.EndpointRule
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineStream
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import java.io.File
import java.util.concurrent.FutureTask

internal class ZipformerSegmenter(
    context: Context,
    private val onSegment: (FloatArray) -> Unit,
    private val fallbackFactory: () -> SpeechSegmenter,
) : SpeechSegmenter {
    private val dir = ModelStore.dir(context, VoiceModels.ZIPFORMER_RU)
    private val opening = FutureTask<DraftEndpoint?> {
        runCatching { SherpaDraft(dir) }.onFailure {
            Log.w("HUMMING", "Zipformer could not start; using Silero", it)
        }.getOrNull()
    }.also { Thread(it, "humming-zipformer-load").apply { isDaemon = true }.start() }

    private var draft: DraftEndpoint? = null
    private var cutter: DraftPhraseCutter? = null
    private var fallback: SpeechSegmenter? = null
    private var released = false
    private var emitted = 0
    override val name: String get() = fallback?.name ?: "zipformer-ru"
    override val segmentsEmitted: Int get() = emitted + (fallback?.segmentsEmitted ?: 0)

    @Synchronized
    override fun feed(samples: ShortArray, n: Int) {
        if (released || n == 0) return
        if (cutter == null && fallback == null) {
            draft = opening.get()
            val d = draft
            if (d != null) cutter = DraftPhraseCutter(d) { emitted++; onSegment(it) }
            else fallback = fallbackFactory()
        }
        cutter?.feed(samples, n) ?: fallback?.feed(samples, n)
    }

    @Synchronized
    override fun flush() {
        if (!released) {
            cutter?.finish()
            fallback?.flush()
        }
    }

    @Synchronized
    override fun release() {
        if (released) return
        released = true
        fallback?.release()
        val d = draft
        if (d != null) d.release()
        else if (fallback == null) Thread({
            // The user may cancel before the first microphone frame. Free the late native load off the UI thread.
            runCatching { opening.get()?.release() }
        }, "humming-zipformer-release").apply { isDaemon = true }.start()
    }
}

private class SherpaDraft(dir: File) : DraftEndpoint {
    private val recognizer = OnlineRecognizer(null, OnlineRecognizerConfig(
        featConfig = FeatureConfig(16_000, 80),
        modelConfig = OnlineModelConfig(
            transducer = OnlineTransducerModelConfig(
                encoder = File(dir, "encoder.int8.onnx").absolutePath,
                decoder = File(dir, "decoder.onnx").absolutePath,
                joiner = File(dir, "joiner.int8.onnx").absolutePath,
            ),
            tokens = File(dir, "tokens.txt").absolutePath,
            numThreads = 1,
            provider = "cpu",
        ),
        endpointConfig = EndpointConfig(
            rule1 = EndpointRule(false, 2f, 0f),
            rule2 = EndpointRule(true, 1f, 0f),
            rule3 = EndpointRule(false, 0f, 15f),
        ),
        enableEndpoint = true,
        decodingMethod = "greedy_search",
    ))
    private val stream: OnlineStream = try {
        recognizer.createStream().also { check(it.ptr != 0L) { "Zipformer stream could not be created" } }
    } catch (t: Throwable) {
        recognizer.release()
        throw t
    }

    private fun hasWords(): Boolean {
        while (recognizer.isReady(stream)) recognizer.decode(stream)
        return recognizer.getResult(stream).text.isNotBlank()
    }

    override fun accept(audio: FloatArray): DraftSignal {
        stream.acceptWaveform(audio, 16_000)
        return DraftSignal(hasWords(), recognizer.isEndpoint(stream))
    }

    override fun finish(): Boolean {
        stream.acceptWaveform(FloatArray(10_560), 16_000)
        stream.inputFinished()
        return hasWords()
    }

    override fun reset() = recognizer.reset(stream)

    override fun release() {
        stream.release()
        recognizer.release()
    }
}
