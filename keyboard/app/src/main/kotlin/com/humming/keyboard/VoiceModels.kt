package com.humming.keyboard

/**
 * Humming (M5): the on-device speech models. Pure data + choice logic (VoiceModelsTest).
 *
 * Chosen by the M5 bake-off (73 LibriSpeech clips, same clips for every engine): NVIDIA Parakeet beat every
 * Whisper / FUTO ACFT model on accuracy and speed. Weights: CC-BY-4.0 (NVIDIA), ONNX export by the sherpa-onnx
 * project (Apache-2.0). Attribution is in LICENSES.md and on Settings > Voice.
 */
data class VoiceModel(
    val id: String,
    val label: String,
    val blurb: String,
    /** tar.bz2 on the sherpa-onnx GitHub release, pinned by size and SHA-256. */
    val url: String,
    val downloadBytes: Long,
    val sha256: String,
    /** Top-level directory inside the archive. */
    val dirName: String,
    /** The files the engine needs (everything else in the archive, e.g. test clips, is skipped). */
    val files: List<String>,
    val diskBytes: Long,
    /** Peak RAM while dictating, measured in the bake-off. */
    val ramMb: Int,
    /** Phones with less total RAM than this don't get the model (the keyboard would be killed). */
    val minRamMb: Int,
    val kind: Kind,
    /** LibriSpeech test-clean WER, first 200 clips, sherpa-onnx 1.13.8, all models in one run (docs/BENCHMARKS.md). */
    val werPct: Double,
    val individualFiles: Map<String, Pair<Long, String>> = emptyMap(),
) {
    enum class Kind { NEMO_CTC, NEMO_TRANSDUCER, GIGAAM, ZIPFORMER_DRAFT }
}

object VoiceModels {
    private const val REL = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/"

    val FAST = VoiceModel(
        id = "fast",
        label = "Fast",
        blurb = "Parakeet 110M. Instant, very accurate. Recommended.",
        url = REL + "sherpa-onnx-nemo-parakeet_tdt_ctc_110m-en-36000-int8.tar.bz2",
        downloadBytes = 104_337_827L,
        sha256 = "17f945007b52ccd8b7200ffc7c5652e9e8e961dfdf479cefcabd06cf5703630b",
        dirName = "sherpa-onnx-nemo-parakeet_tdt_ctc_110m-en-36000-int8",
        files = listOf("model.int8.onnx", "tokens.txt"),
        diskBytes = 131_662_124L,
        ramMb = 500,
        minRamMb = 2_500,
        kind = VoiceModel.Kind.NEMO_CTC,
        werPct = 2.7,
    )

    val BEST = VoiceModel(
        id = "best",
        label = "Best",
        blurb = "Parakeet 0.6B. The most accurate; needs a phone with 6 GB of RAM or more.",
        url = REL + "sherpa-onnx-nemo-parakeet-tdt-0.6b-v2-int8.tar.bz2",
        downloadBytes = 482_440_461L,
        sha256 = "6fc4426b54aa549a0019b8a75b8dea59164e71790a37ac56a045ad57f915f714",
        dirName = "sherpa-onnx-nemo-parakeet-tdt-0.6b-v2-int8",
        files = listOf("encoder.int8.onnx", "decoder.int8.onnx", "joiner.int8.onnx", "tokens.txt"),
        diskBytes = 661_190_513L,
        ramMb = 1_300,
        minRamMb = 5_500,
        kind = VoiceModel.Kind.NEMO_TRANSDUCER,
        werPct = 1.8,
    )

    /** New in 1.8: English plus 24 more European languages, detected automatically (see docs/BENCHMARKS.md). */
    val MULTI = VoiceModel(
        id = "multi",
        label = "Multilingual",
        blurb = "Parakeet 0.6B v3. English plus 24 more European languages; needs a phone with 6 GB of RAM or more.",
        url = REL + "sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8.tar.bz2",
        downloadBytes = 487_211_443L,
        sha256 = "1495e91b59d7fc53ddca91f3431758ec99f8fa253fdb0e1e851be0f72b14b0f9",
        dirName = "sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8",
        files = listOf("encoder.int8.onnx", "decoder.int8.onnx", "joiner.int8.onnx", "tokens.txt"),
        diskBytes = 670_478_772L,
        ramMb = 1_200,
        minRamMb = 5_500,
        kind = VoiceModel.Kind.NEMO_TRANSDUCER,
        werPct = 2.2,
    )

    /** GigaAM v4 from Aquilum: independently downloaded Hugging Face files. */
    val GIGAAM = VoiceModel(
        id = "gigaam", label = "GigaAM v4 RU/EN",
        blurb = "Offline Russian and English dictation, punctuation, CPU INT8.",
        url = "https://huggingface.co/Dmitriy-yiu/sherpa-onnx-nemo-transducer-punct-giga-am-v4-ru-en-2026-11-28/resolve/c31066d47cb52bca492b1f770c087fe95cdbe913",
        downloadBytes = 247_400_177L,
        sha256 = "", dirName = "gigaam-v4-ru-en",
        files = listOf("encoder.int8.onnx", "decoder.onnx", "joiner.onnx", "tokens.txt"),
        diskBytes = 247_400_177L, ramMb = 0, minRamMb = 3_500,
        kind = VoiceModel.Kind.GIGAAM, werPct = 0.0,
        individualFiles = mapOf(
            "encoder.int8.onnx" to (240_077_125L to "fb46dc31e87e4984dae9a2505dceb2cb9bf7b45dc12992dd09425dc0a773ce9d"),
            "decoder.onnx" to (4_600_143L to "af4b2b18119edd8886f7f1707e425fdf6d33b04fecee10694946c097b75073d2"),
            "joiner.onnx" to (2_712_927L to "5dd00da87105cefba92ee239a04d6e1fdb8b22c3e8240223aa435da732828aee"),
            "tokens.txt" to (9_982L to "4af4f59269ff664ea6a55838b12fa0cb5e07bd5e019202b4d38b3fbc9275e923"),
        ),
    )

    /** Auxiliary endpointer, not a selectable dictation model and not included in the APK. */
    val ZIPFORMER_RU = VoiceModel(
        id = "zipformer-ru-draft", label = "Zipformer RU",
        blurb = "Alpha Cephei Vosk Small Streaming, INT8 export for sherpa-onnx.",
        url = "https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-small-ru-vosk-int8-2025-08-16/resolve/31fa603e4f31279c6e1f7600fed13dc4312663ab",
        downloadBytes = 28_572_945L, sha256 = "", dirName = "zipformer-ru-draft",
        files = listOf("encoder.int8.onnx", "decoder.onnx", "joiner.int8.onnx", "tokens.txt"),
        diskBytes = 28_572_945L, ramMb = 0, minRamMb = 0,
        kind = VoiceModel.Kind.ZIPFORMER_DRAFT, werPct = 0.0,
        individualFiles = mapOf(
            "encoder.int8.onnx" to (26_214_060L to "e0db705e94ec35d803b1df4f40cda23d064e1142977c80ab288430b109777a9d"),
            "decoder.onnx" to (2_093_080L to "89b3088a9e20e1ef7f2e85ce1a3478afe6a9c4ac57369cabcc4beb8e95328ea0"),
            "joiner.int8.onnx" to (259_417L to "b55784b071ab7512eab4c7c44e4f5478284ef33c83562cc6a249b972515a31e5"),
            "tokens.txt" to (6_388L to "93bbbc0bae6b78c0bbb743d4aa9fded3bb5ff3aac5f0200e3a769a5a05e0fdf6"),
        ),
    )

    val all: List<VoiceModel> = listOf(FAST, BEST, MULTI, GIGAAM)

    /** Whether the English clean-up rules (fillers, self-corrections, spoken commands, lists) apply to [id]'s
     *  output. The Multilingual model may be transcribing German, French, ... so its text only gets spacing
     *  and the user's own dictionary and replacements (1.8). */
    fun englishCleanup(id: String): Boolean = id != MULTI.id && id != GIGAAM.id

    fun byId(id: String?): VoiceModel = all.firstOrNull { it.id == id } ?: FAST

    /** Whether [m] may be used on a phone with [totalRamMb] of memory. */
    fun fits(m: VoiceModel, totalRamMb: Long): Boolean = totalRamMb <= 0 || totalRamMb >= m.minRamMb

    /** The model to use: the user's pick when this phone can run it, otherwise Fast. */
    fun resolve(pickedId: String?, totalRamMb: Long): VoiceModel {
        val m = byId(pickedId)
        return if (fits(m, totalRamMb)) m else FAST
    }

    /** "104 MB", "1.3 GB". */
    fun formatBytes(bytes: Long): String = if (bytes >= 1_000_000_000L) {
        String.format(java.util.Locale.US, "%.1f GB", bytes / 1e9)
    } else {
        "${(bytes + 500_000) / 1_000_000} MB"
    }
}
