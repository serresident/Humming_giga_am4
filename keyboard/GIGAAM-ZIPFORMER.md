# Humming GigaAM: experimental Russian phrase splitting

Android 2.0.2. In **Settings → Voice**, select **Offline** and **GigaAM v4 RU/EN**. Download **Zipformer RU** (28.6 MB), then turn on **Zipformer RU phrase splitting (experimental)** and start a new dictation. For English, turn the option off. Silero remains the default and the fallback if the draft files are not installed or the optional recognizer cannot open.

The Russian Zipformer draft only decides when a phrase can end. The final text still comes from GigaAM. Audio is processed locally, using the existing sherpa-onnx Android runtime. This variant implements the phrase logic in Kotlin: 100 ms feed blocks, adaptive gain, a quiet cut near the endpoint with a wider lookback for forced splits, and bounded pre/post-roll from the same audio buffer without duplicating adjacent samples. The draft weights are not included in the APK and are fetched separately from a pinned upstream revision, with a SHA-256 check per file.

A/B check on a physical Android phone: download both models with Internet, switch to airplane mode, use the built-in microphone, and dictate the same passage with the setting off and on. Compare missing and repeated words at pauses, and time from lifting the mic button to final text. Test Bluetooth separately so it does not confound the segmentation comparison.
