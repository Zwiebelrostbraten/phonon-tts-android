# Phonon TTS Community user guide

[App overview and download](../README.md) · [Android development](android-development.md)

Phonon TTS Community is a community-maintained Android system text-to-speech engine based on Gradium Phonon. This guide covers installation, model access, voices and everyday use.

## Install and set up

Requires **Android 7+ (API 24)** and ARM64 with **ARMv8.2 dotprod and FP16**, or x86_64. A 64-bit phone alone does not establish compatibility. Speech synthesis runs on the CPU.

1. Download the APK from the [latest stable release](https://github.com/Zwiebelrostbraten/phonon-tts-android/releases/latest) and open it. If prompted, allow installation from the browser or file manager you used.
2. Open the app and download a model. **phonon-31m-en** provides English without an account; the 40M models require Hugging Face approval and a saved read token (see [Models](#models)). No model weights are bundled in the APK.
3. Select an installed model, spoken language and voice, then play the sample. The app downloads the matching voice packs automatically after the model is installed.
4. In Android settings, search for **Text-to-speech output**, choose the app as the preferred engine and play the system sample. Setting names vary by device. Your reader must support Android system TTS.

**Which release you get:** the download link provides the latest signed **Phonon TTS Community** APK, labelled **Phonon TTS Community** in the launcher and Android TTS settings. Its package is `io.github.zwiebelrostbraten.phonontts`. It installs separately from the earlier `ai.gradium.phonon.tts` app; open the Community app, set up its models and select it as the TTS engine. The older app and its data remain untouched.

## Updates and installation warnings

For later updates to the same Community installation, install the matching GitHub APK over the existing app to retain models, voices, preferences and the saved token. Do not uninstall or clear app data to resolve an update problem without first considering the data loss.

Since 1.1.0, Community uses the separate application ID `io.github.zwiebelrostbraten.phonontts` and does not migrate older app data. The GitHub APK is signed with a dedicated Community release key; historical 1.0.0 releases used a different debug certificate. Source builds remain unsigned by default, and F-Droid would sign its own builds if accepted. Updates require the same application's matching signing identity, so GitHub and F-Droid builds are not interchangeable in-place. See [submission and signing notes](f-droid.md).

Permission to install from a browser or file manager differs from a harmful-app warning. If Android displays a security warning, stop and verify the download and release information; do not disable Play Protect.

## Models

| Checkpoint | Speech languages | License / access |
|---|---|---|
| [phonon-31m-en](https://huggingface.co/gradium/phonon-31m-en) | English | Apache-2.0 · no account |
| [phonon-40m-en](https://huggingface.co/gradium/phonon-40m-en) | English | CC-BY-NC-4.0 · gated |
| [phonon-40m-de](https://huggingface.co/gradium/phonon-40m-de) | German | CC-BY-NC-4.0 · gated |
| [phonon-40m-fr](https://huggingface.co/gradium/phonon-40m-fr) | French | CC-BY-NC-4.0 · gated |
| [phonon-40m-es](https://huggingface.co/gradium/phonon-40m-es) | Spanish | CC-BY-NC-4.0 · gated |
| [phonon-40m-pt](https://huggingface.co/gradium/phonon-40m-pt) | Portuguese | CC-BY-NC-4.0 · gated |
| [phonon-40m-multilingual](https://huggingface.co/gradium/phonon-40m-multilingual) | English, German, French, Spanish, Portuguese | CC-BY-NC-4.0 · gated |
| [phonon-40m-ar](https://huggingface.co/gradium/phonon-40m-ar) | Arabic | CC-BY-NC-4.0 · gated |
| [phonon-40m-nl](https://huggingface.co/gradium/phonon-40m-nl) | Dutch | CC-BY-NC-4.0 · gated |
| [phonon-40m-fi](https://huggingface.co/gradium/phonon-40m-fi) | Finnish | CC-BY-NC-4.0 · gated |
| [phonon-40m-hi](https://huggingface.co/gradium/phonon-40m-hi) | Hindi | CC-BY-NC-4.0 · gated |
| [phonon-40m-it](https://huggingface.co/gradium/phonon-40m-it) | Italian | CC-BY-NC-4.0 · gated |
| [phonon-40m-ja](https://huggingface.co/gradium/phonon-40m-ja) | Japanese | CC-BY-NC-4.0 · gated |
| [phonon-40m-ko](https://huggingface.co/gradium/phonon-40m-ko) | Korean | CC-BY-NC-4.0 · gated |
| [phonon-40m-no](https://huggingface.co/gradium/phonon-40m-no) | Norwegian | CC-BY-NC-4.0 · gated |
| [phonon-40m-pl](https://huggingface.co/gradium/phonon-40m-pl) | Polish | CC-BY-NC-4.0 · gated |
| [phonon-40m-sv](https://huggingface.co/gradium/phonon-40m-sv) | Swedish | CC-BY-NC-4.0 · gated |

For each gated model, request access and personally accept its terms on the linked Hugging Face page, then wait for approval. Create a Hugging Face **read** token and explicitly save it in the app. Approval for one checkpoint does not grant access to the others. The 40M models are restricted to noncommercial use with attribution; code licensing does not override model terms.

Models include a default voice and download approximately 65 MB (31M) or 75 MB (40M). No model weights are in the APK. Tap **+** beside the model status (or **Add model** on first use), then pick **Download a model** or **Import from device**. The gear next to **+** opens model defaults. Installed models follow catalog order, followed by local models not recognized in the catalog. Search by model ID or language (including its native name). If a gated download is denied, use the button in the error to open that specific model’s terms. Accepting them is always your choice.

**Automatic model selection** uses installed models only. A single-language checkpoint takes priority over a multilingual one. For English, the order is 40M English → 31M English → multilingual. [Gradium’s English comparison](https://huggingface.co/gradium/phonon-40m-en#benchmarks) favors 40M in blind listening (2117 vs 2098 Elo), but 31M has fewer errors on the hard set (1.5% vs 2.3%). For structured text, consider choosing 31M manually.

Turn automatic selection off to set defaults independently by language. Saved manual choices survive switching back and forth. A missing choice falls back to a compatible installed model. Selecting a model for preview does not rewrite defaults. A reader that explicitly requests a particular voice overrides these defaults. The engine does not detect or translate text.

Delete an installed model with its delete icon and confirm the named entry. Other models, shared voice packs and the saved token remain. Local checkpoint import is also available; declared checkpoint languages determine availability.

## Voices

The [public Gradium voices](https://huggingface.co/gradium/phonon-voices) are Apache-2.0 and require no token: **165 total**. English has 42, Spanish 25, French 15, German 13 and Portuguese 12. Arabic, Dutch, Hindi, Italian, Japanese, Korean, Polish and Swedish have six each; Finnish and Norwegian have five each. If you already have the older English pack, download the updated pack to add the five new voices.

Each model download also fetches missing packs for all languages supported by that model. Complete packs are skipped. If you cancel during this step or a pack fails, the model remains usable with its default voice. Use the download button beside the selected voice to retry or add packs for earlier installations and offline imports. Opening the app or using speech does not start a download. Packs are shared across matching models; activation may also keep checkpoint-local copies. The APK contains names, hashes and attribution only, **no voice embeddings**, including German. The default voice arrives with the model. Existing German voice files and preferences are preserved by updates.

## Pronunciation and numbers

Open **Pronunciation** and choose the **speech language**, independently of the interface. Add an RE2 regular expression, a replacement and a sample. For example, `\bCPU\b` → `C P U` or `Part ([0-9]+)` → `component $1`. The preview shows the rule being edited. Empty replacements remove matching text. Disable, reorder or delete saved rules at any time. RE2 does not support lookaround or backreferences in patterns. Rules stay on this device. The example is not saved.

For each original sentence, enabled rules run from top to bottom before built-in number handling. A rule cannot cross sentence boundaries. A completely removed sentence is silent. Sentence positions still refer to the original text. The editor limits rule count (100 per language), pattern length (512) and replacement length (1024); processing stops on excessive expansion or too many matches.

The engine expands common metric and electrical measurements, speeds, temperatures, storage, percentages, decimal digits and halves/quarters before units. For example, `1,5 km` becomes `1 Komma fünf Kilometer` in German. `1m 39s` is a duration; `1m` alone is a length. Four-digit-year slash dates use localized calendar names. A regionless English request leaves ambiguous dates like `03/04/2026` alone; explicit US and UK regions use their respective order. These are pronunciation aids, not a general math parser. Model behavior still varies by language.

## Language detection and SSML

**Automatic language detection** is on by default. Open the gear next to **Ready to speak** to turn it off independently of automatic model selection. With detection off, unspecified requests use an installed system language or the first available language.

If Android supplies neither a voice nor a language (including `und`, `unk` and `zxx`), the engine estimates the language on device and uses the installed model assigned to it. It respects manual defaults. Short or ambiguous text and missing models fall back to an installed system language or the first available language. Android may supply a default language even when the calling app does not set one. Explicit language and voice choices take priority.

Under **Pronunciation**, enable **Ignore SSML tags** if a navigation app reads markup aloud. This switch applies to every language and is off by default. It removes markup; it does not implement timed pauses or SSML prosody. Based on [cadecomposer’s contribution](https://github.com/Zwiebelrostbraten/phonon-tts-android/pull/1).

## Privacy

Opening settings checks GitHub for the latest stable version. Successful checks are cached for six hours. Skip a version or open its release page manually. No APK is installed automatically. This check is separate from synthesis and sends no speech text or model credentials. Installs identified as F-Droid or F-Droid Basic skip the check.

Speech text and generated audio are processed on device. Model and voice downloads connect to Hugging Face and allowed CDNs; synthesis works offline after installation. The app has no additional telemetry code.

A saved Hugging Face token is masked and encrypted using AndroidKeyStore AES/GCM, with atomic storage in `noBackupFilesDir`. It is sent only to Hugging Face, never CDN redirects. Empty input does not erase it; use the explicit delete action. Never include tokens or private reading text in reports.

## FAQ and troubleshooting

| Symptom | Check |
|---|---|
| A voice is missing | Download the pack for that spoken language; only available voices are advertised. |
| Wrong model for a language | Turn automatic selection off and check the language’s default. Check the reader’s language and explicit voice too. |
| Model loading takes time | Loading and switching need CPU time and enough RAM for one checkpoint. No phone speed guarantee is implied. |
| An update will not install | Verify its source and signing compatibility. A build made elsewhere may have a different key. Keep existing app data while investigating. |
| Reader highlighting is absent | The reader must use API 26+ sentence range callbacks; word-precise highlighting is unavailable. |

Kindle behavior depends on the book, app, device and available Assistive Reader functionality. Support is not guaranteed; this app does not bypass DRM.

## Reading apps and playback

The engine honors Android’s speed (50–300%) and pitch (50–200%) independently. Preview follows Android by default. Switch it off in the preview to experiment without changing other apps. Material 3 light and dark themes follow Android settings, as does the interface language. The interface supports English, German, French, Spanish and Portuguese; other locales fall back to English.

On Android 8+ (API 26), Phonon supplies sentence range callbacks for readers that use them. Word-level timing and automatic detection of the text’s language are unavailable. A reader’s explicit language or voice choice can affect model routing.

## Credits and licenses

Phonon and its models are by **Gradium**. This community-maintained Android app is based on [gradium-ai/xn-ptts](https://github.com/gradium-ai/xn-ptts) and is not an official Gradium app. Code is available under [MIT](../LICENSE-MIT) **or** [Apache-2.0](../LICENSE-APACHE). Model terms are listed in [Models](#models); public voices are Apache-2.0.

See the [bundled notices](../android/tts-engine/src/main/assets/licenses/NOTICE.txt), [voice attribution](../android/tts-engine/src/main/assets/licenses/Voices-NOTICE.txt) and [Sonic license](../android/tts-engine/src/main/assets/licenses/Sonic-LICENSE.txt). The [upstream project](https://github.com/gradium-ai/xn-ptts) documents the original runtime and other integrations.
