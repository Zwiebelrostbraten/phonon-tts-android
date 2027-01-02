<p align="center">
  <img src="docs/readme/app-icon.svg" width="96" height="96" alt="Phonon TTS Community app icon">
</p>
<h1 align="center">Phonon TTS Community</h1>
<p align="center"><strong>Offline text-to-speech for Android</strong><br>165 voices · 15 languages</p>

<p align="center">
  <a href="https://github.com/Zwiebelrostbraten/phonon-tts-android/releases/latest"><img src="https://img.shields.io/github/v/release/Zwiebelrostbraten/phonon-tts-android?label=latest&amp;color=0969da" alt="Latest stable release"></a>
  <a href="#getting-started"><img src="https://img.shields.io/badge/Android-7%2B-238636" alt="Android 7 or later"></a>
  <a href="docs/user-guide.md#credits-and-licenses"><img src="https://img.shields.io/badge/license-MIT%20OR%20Apache--2.0-8250df" alt="Code license: MIT or Apache 2.0"></a>
</p>

<p align="center">
  <a href="https://github.com/Zwiebelrostbraten/phonon-tts-android/releases/latest"><img src="https://img.shields.io/badge/Download_APK-1f6feb?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Download the latest Android APK"></a>
  <a href="docs/user-guide.md"><img src="https://img.shields.io/badge/User_guide-374151?style=for-the-badge&amp;logo=readthedocs&amp;logoColor=white" alt="Open the user guide"></a>
</p>

Listen to ebooks, articles and navigation directions in apps that use Android’s system text-to-speech (TTS) engine. Once you download a model, Phonon reads aloud on your device. Your text and audio stay on your phone. This independent app uses [Gradium Phonon](https://github.com/gradium-ai/xn-ptts).

[Compare German and English voices](https://zwiebelrostbraten.github.io/phonon-tts-android/#listen) · [Deutsche Anleitung](https://zwiebelrostbraten.github.io/phonon-tts-android/de/)

## Features

- **Offline playback:** Listen without an internet connection after setup. Compatible readers can highlight the current sentence as Phonon speaks.
- **Voice previews:** Try different voices with your own text and adjust speed and pitch independently.
- **Automatic language detection:** Phonon can [identify the language on your device](docs/user-guide.md#language-detection-and-ssml) when an app specifies neither a voice nor a language.
- **Model selection:** Let Phonon choose an installed model or set a favorite for each language. You can also [import a local model](docs/user-guide.md#import-a-local-model).
- **Custom pronunciation:** Preview and save [rules for names and abbreviations](docs/user-guide.md#pronunciation-and-numbers) in each language. Phonon also reads common units, numbers and dates aloud.
- **Navigation:** Turn on **Ignore SSML tags** if your navigation app reads formatting instructions aloud.

## Getting started

Requires Android 7 or later and an ARM64 processor with dot product and FP16 support, or x86_64. Not every 64-bit phone is compatible.

1. Install the `.apk` file under **Assets** on the [release page](https://github.com/Zwiebelrostbraten/phonon-tts-android/releases/latest).
2. Open Phonon and tap **Add model → Download a model**. Try **English · 31M** without an account. The matching voices download automatically.
3. Choose a voice and tap **Speak preview** to hear it.
4. In Android settings, search for **Text-to-speech output** and select **Phonon TTS Community** as your preferred engine.

For other languages, the 40M models require [Hugging Face approval and a read token](docs/user-guide.md#models). They are for noncommercial use with attribution.

## Languages and voices

Available languages: Arabic, Dutch, English, Finnish, French, German, Hindi, Italian, Japanese, Korean, Norwegian, Polish, Portuguese, Spanish and Swedish.

[Troubleshooting](docs/user-guide.md#faq-and-troubleshooting) · [Privacy](docs/user-guide.md#privacy) · [Updates](docs/user-guide.md#updates-and-installation-warnings) · [Credits and licenses](docs/user-guide.md#credits-and-licenses)
