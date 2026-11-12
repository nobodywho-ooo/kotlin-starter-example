![NobodyWho](./preview.png)

[![Discord](https://img.shields.io/discord/1308812521456799765?logo=discord&style=flat-square)](https://discord.gg/qhaMc2qCYB)
[![Matrix](https://img.shields.io/badge/Matrix-000?logo=matrix&logoColor=fff)](https://matrix.to/#/#nobodywho:matrix.org)
[![Mastodon](https://img.shields.io/badge/Mastodon-6364FF?logo=mastodon&logoColor=fff&style=flat-square)](https://mastodon.gamedev.place/@nobodywho)
[![Docs](https://img.shields.io/badge/Docs-lightblue?style=flat-square)](https://docs.nobodywho.ooo)

# NobodyWho Kotlin Starter App

An Android app built with Jetpack Compose that shows what **[NobodyWho](https://github.com/nobodywho-ooo/nobodywho)** can do. NobodyWho runs LLMs locally and efficiently on any device.

NobodyWho is on Maven Central as [`ai.nobodywho:nobodywho-android`](https://central.sonatype.com/artifact/ai.nobodywho/nobodywho-android).

## Features

- **Chat**: stream responses from a local LLM
- **Tool calling**: give the model access to custom functions (e.g. weather, calculator)
- **Vision & Hearing**: send images and audio to a multimodal model
- **Embeddings & RAG**: semantic search with an embedding model and a cross-encoder reranker
- **Speech to Text**: transcribe audio into text (STT)
- **Text to Speech**: generate natural-sounding speech from text (TTS)
- **Classify**: score predefined answers instead of generating text, with the Laya decision model

## Requirements

- [Android Studio](https://developer.android.com/studio) (recent version) with the Android SDK installed
- An **arm64** Android device, or an emulator (arm64, or x86_64 with API 31+). NobodyWho ships native libraries for `arm64-v8a` and `x86_64` only, 32-bit devices are not supported.
- A physical device is recommended for the bigger models.

## 1. Getting Started

Open the project folder in Android Studio and let Gradle sync. This downloads all the dependencies, NobodyWho included.

## 2. Download Models

In production, we recommend downloading models on demand, only when they are needed, to keep your app small. You can use NobodyWho's built-in download method (see below) or your own. For development, it is simplest to download the models ahead of time and copy them to your device.

### Automated (Recommended)

The scripts download the models from Hugging Face into the `models/` folder (ignored by git). If a device or emulator is connected, they also copy the models into the app's storage on that device with `adb`. Start your emulator or plug in your device (with USB debugging on) **before** you run them.

**Chat only**
Minimal setup with fast inference, even on older phones:

```bash
./scripts/download_chat.sh
```

**All features**
Chat + vision + hearing + embeddings + reranker. This downloads Gemma 4 (about 3.5 GB), which runs well on recent high-end phones but may not work, or be slow, on older ones:

```bash
./scripts/download_chat_multimodal.sh && ./scripts/download_embedding_rerank.sh
```

If you downloaded the models without a device connected, or you switch devices, copy them again with:

```bash
./scripts/push_models.sh
```

Models are copied to `/sdcard/Android/data/ai.nobodywho.starter/files/models/`. Android keeps them when Android Studio reinstalls the app, and deletes them when you uninstall it.

> Small models can also go in `app/src/main/assets/` instead. The app copies them to internal storage on first use, because native code can't read files packed inside the APK. This doesn't work for files over 2 GB, and it makes every install slower.

### Download with NobodyWho

You can also load models straight from Hugging Face with `hf://` paths (e.g. `hf://owner/repo/model.gguf`). Plain HTTPS URLs work too. Models are cached in the app's cache directory and reused on later loads. The app needs the `INTERNET` permission, which this project already declares.

Example:

```kotlin
// Download from Hugging Face (cached automatically)
val model = Model.load(
    modelPath = "hf://NobodyWho/Qwen_Qwen3-0.6B-GGUF/Qwen_Qwen3-0.6B-Q4_K_M.gguf",
    useGpu = true,
)
```

The STT, TTS and Decision models in this app use this method. Besides showing another way to get a model, direct download suits small models well. The cache is cleared when the app is uninstalled, so these models are downloaded again on the next launch, which is fine for small files.

### Manual Download

For LLMs, you can use any `.gguf` model from [Hugging Face](https://huggingface.co/models). If it's a multimodal model, also download its projection model, which is a `.gguf` file too. Rename the files to the names the app expects (`chat-model.gguf`, `projection-model.gguf`, `embedding-model.gguf`, `reranker-model.gguf`), put them in `models/`, then run `./scripts/push_models.sh`.

**Chat models**: some worth trying are Qwen, Gemma, LFM and Ministral, available in [this collection](https://huggingface.co/unsloth/collections).

**Multimodal models**: some examples by modality are [Vision](https://huggingface.co/LiquidAI/LFM2-VL-450M-GGUF/tree/main), [Hearing](https://huggingface.co/ggml-org/ultravox-v0_5-llama-3_2-1b-GGUF/tree/main), and [Vision + Hearing](https://huggingface.co/unsloth/gemma-4-E2B-it-GGUF/tree/main).

TTS and STT work a bit differently. Download all of the model's files, keep their folder structure, and pass that folder as the `source`.

**TTS**: NobodyWho supports [Kokoro](https://huggingface.co/NobodyWho/Kokoro-82M), [Pocket TTS](https://huggingface.co/KevinAHM/pocket-tts-onnx) and [Supertonic 3](https://huggingface.co/Supertone/supertonic-3).

**STT**: NobodyWho supports Whisper, and you can find many models on [Hugging Face](https://huggingface.co/models?library=onnx&search=whisper). This app uses [whisper-base](https://huggingface.co/onnx-community/whisper-base), which supports many languages.

Compatibility notes:

- Most GGUF models work, but some fail because of formatting issues. Here are some [models](https://huggingface.co/NobodyWho/collections) we have checked.
- Models under 1 GB tend to run smoothly. As a rule of thumb, the device should have at least twice the model's file size in available RAM. Available RAM is less than total RAM, because Android and other apps use a good part of it.

## 3. Run the App

1. In Android Studio, pick your device or emulator in the toolbar.
2. Select the `app` run configuration and click **Run** (or press `Ctrl+R` / `⌃R`).

From the command line, you can build and install the debug build with:

```bash
./gradlew installDebug
```

The first time you open a screen, the model loads (or downloads) before the screen appears. The speech-to-text microphone asks for microphone permission the first time you use it.

The Vision and Audio tabs run the multimodal model on the CPU. With a projection model, the whole context is processed as one batch. For a model with a large vocabulary like Gemma, that needs a buffer bigger than many Android GPUs can allocate at once. Expect a few minutes per answer on a recent phone. Text chat still runs on the GPU.

### Logs

The **Run** console in Android Studio only shows launch and debugger messages. App logs go to the **Logcat** window (**View > Tool Windows > Logcat**). Use this filter to see NobodyWho's native logs and the app's errors:

```
package:mine (tag:nobodywho | tag:NobodyWhoStarter)
```

Or from a terminal:

```bash
adb logcat -s nobodywho NobodyWhoStarter
```

## Project Structure

```
app/src/main/java/ai/nobodywho/starter/
├── ai/
│   ├── AiService.kt          # Loads every NobodyWho model and exposes its loading state
│   └── DecisionCompat.kt     # Android-safe wrapper for the Decision API
├── speech/
│   ├── SpeechManager.kt      # Text to speech: synthesizes and plays chat messages
│   └── TranscriptionManager.kt # Speech to text: records the mic and transcribes it
├── ui/
│   ├── StarterApp.kt         # Bottom navigation: Chat, Vision, Audio, More
│   ├── components/           # Input bar, messages, markdown, pills, score axis...
│   └── screens/              # Chat, Vision, Audio, More, Embeddings, RAG, Decision
├── MainActivity.kt
└── StarterApplication.kt
scripts/                      # Model download and push scripts
```

## Learn More

- [NobodyWho documentation](https://docs.nobodywho.ooo)
- [NobodyWho on GitHub](https://github.com/nobodywho-ooo/nobodywho)

## License

This starter app is released under the [EUPL v1.2](LICENSE).
