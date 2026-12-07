# Humming GigaAM v4 (Android)

Android 2.0.2 build of the Humming keyboard: local GigaAM v4 RU/EN and an optional Russian Zipformer phrase splitter. Silero remains the default. The keyboard downloads the recognition models on demand; the APK, model downloads and signing credentials are not included.

- [Enable Zipformer and test dictation](keyboard/GIGAAM-ZIPFORMER.md)
- [Upstream Humming documentation](README-UPSTREAM.md)
- [Android CI workflow template](docs/gigaam/build-gigaam-apk.example.yml) (not enabled in this repository)

Build from `keyboard/` with JDK 17 and the Android SDK:

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug -Phumming.abis=arm64-v8a
```

