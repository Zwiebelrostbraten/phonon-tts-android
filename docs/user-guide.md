# Set up Phonon TTS Community on Android

[Download the APK](https://github.com/Zwiebelrostbraten/phonon-tts-android/releases/latest) · [Models and access](#models) · [Language settings](#language-detection-and-ssml) · [Troubleshooting](#faq-and-troubleshooting)

## Install and set up

You need Android 7 or later and either ARM64 with ARMv8.2 dot product and FP16 support or x86_64. The app needs one compatible speech model. You can download one in the app or [import a local model](#import-a-local-model).

1. Open the latest release and tap the file ending in `.apk` under **Assets**. The `.sha256` file is a checksum, not the installer. If prompted, allow installation from the browser or file manager you used. If Android warns that the app is harmful, stop and check the download source. Do not disable Play Protect.
2. Tap **Add model → Download a model**. For a first test, choose **English · 31M (Apache 2.0)** and tap **Download model and voices**. Allow about 76 MB for this download, including the English voices. No account is needed.
3. When you see **Ready to speak**, choose a voice under **Voice & preview** and tap **Speak preview**. You should hear the sample sentence.
4. Open **Android speech settings** or search Android settings for **Text-to-speech output**. Select **Phonon TTS Community** as the preferred engine, then play the Android sample. The exact menu names vary by device.
5. In your reading app, select the Android system voice or TTS option. Try reading a paragraph with the network disconnected.

<img src="readme/voice-preview.png" width="290" alt="English 31M ready to speak, with the voice selector, sample text and Speak preview button">

## Updates and installation warnings

Install the new GitHub APK over your existing Community installation to keep your models, voices, settings and saved token. **Do not uninstall the app or clear its data to fix an update error.** Check that the APK comes from the same distributor first.

The earlier **Phonon TTS** app and **Phonon TTS Community** can coexist. Community does not import the older app’s data. Set up your models in Community and select it in Android settings before removing the old app.

The F-Droid build leaves updates to your store. In the GitHub version, opening Phonon settings checks GitHub for a stable release. **View release** opens its download page, **Later** dismisses the prompt for now, and **Skip version** hides that release. Updates never install automatically.

## Models

Tap **+** beside **Ready to speak** to add another model. Search by language, native language name or model ID. A model takes about 65 MB (31M) or 75 MB (40M), plus any [voice packs](#voices) you don't have yet.

### How to download a 40M model

1. Sign in to Hugging Face and open the model you want below. If a download was denied, the button in the error message opens that exact model.
2. Review and accept its terms if you agree. Wait for access before retrying. Approval applies only to the model you requested.
3. Create a [read token](https://huggingface.co/settings/tokens) on the same account. Save it in the app’s download screen, then start the download. Never share your token in a bug report.

The 40M models require attribution and are restricted to noncommercial use. The multilingual model covers five languages, not the entire catalog.

| Model | Speech languages | License / access |
|---|---|---|
| [phonon-31m-en](https://huggingface.co/gradium/phonon-31m-en) | English | Apache-2.0 · no account |
| [phonon-40m-en](https://huggingface.co/gradium/phonon-40m-en) | English | CC-BY-NC-4.0 · approval |
| [phonon-40m-de](https://huggingface.co/gradium/phonon-40m-de) | German | CC-BY-NC-4.0 · approval |
| [phonon-40m-fr](https://huggingface.co/gradium/phonon-40m-fr) | French | CC-BY-NC-4.0 · approval |
| [phonon-40m-es](https://huggingface.co/gradium/phonon-40m-es) | Spanish | CC-BY-NC-4.0 · approval |
| [phonon-40m-pt](https://huggingface.co/gradium/phonon-40m-pt) | Portuguese | CC-BY-NC-4.0 · approval |
| [phonon-40m-multilingual](https://huggingface.co/gradium/phonon-40m-multilingual) | English, German, French, Spanish, Portuguese | CC-BY-NC-4.0 · approval |
| [phonon-40m-ar](https://huggingface.co/gradium/phonon-40m-ar) | Arabic | CC-BY-NC-4.0 · approval |
| [phonon-40m-nl](https://huggingface.co/gradium/phonon-40m-nl) | Dutch | CC-BY-NC-4.0 · approval |
| [phonon-40m-fi](https://huggingface.co/gradium/phonon-40m-fi) | Finnish | CC-BY-NC-4.0 · approval |
| [phonon-40m-hi](https://huggingface.co/gradium/phonon-40m-hi) | Hindi | CC-BY-NC-4.0 · approval |
| [phonon-40m-it](https://huggingface.co/gradium/phonon-40m-it) | Italian | CC-BY-NC-4.0 · approval |
| [phonon-40m-ja](https://huggingface.co/gradium/phonon-40m-ja) | Japanese | CC-BY-NC-4.0 · approval |
| [phonon-40m-ko](https://huggingface.co/gradium/phonon-40m-ko) | Korean | CC-BY-NC-4.0 · approval |
| [phonon-40m-no](https://huggingface.co/gradium/phonon-40m-no) | Norwegian | CC-BY-NC-4.0 · approval |
| [phonon-40m-pl](https://huggingface.co/gradium/phonon-40m-pl) | Polish | CC-BY-NC-4.0 · approval |
| [phonon-40m-sv](https://huggingface.co/gradium/phonon-40m-sv) | Swedish | CC-BY-NC-4.0 · approval |

### Import a local model

Choose **Add model** (or **+**) → **Import from device**. Select the folder containing `config.json`, `tokenizer.json` and either `model.q8.gguf` or `model.safetensors`. Select the folder itself, not just the weights file. Import works offline. A model’s declared languages determine where you can use it.

To remove a model, tap its trash icon and confirm its name. Other installed models, shared voice packs and your saved token remain on the device.

## Voices

The model includes a default voice. After installing a model, Phonon downloads missing voice packs for all its languages. Models share complete packs. If a pack fails or you cancel it, you can still use the default voice. Tap the download button under **Voice & preview** to retry or add voices after a local import. You do not need to reinstall the model.

The [public Gradium voices](https://huggingface.co/gradium/phonon-voices) are Apache-2.0 and require no token: **165 total**. English has 42, Spanish 25, French 15, German 13 and Portuguese 12. Arabic, Dutch, Hindi, Italian, Japanese, Korean, Polish and Swedish have six each; Finnish and Norwegian have five each.

## Language detection and SSML

Open the **gear beside Ready to speak**. The two switches answer different questions:

- **Automatic language detection** decides which language to read. It runs offline when the calling app supplies neither a voice nor a language (including `und`, `unk` and `zxx`). Android sometimes fills in a language even if you never chose one. Explicit choices take priority. If detection is off, uncertain or cannot find a matching model, Phonon uses a supported system language or the first available language. It does not translate text.
- **Automatic model selection** decides which installed model speaks that language. A single-language model takes priority over a multilingual one. For English, the order is 40M English, 31M English, then multilingual. Turn this switch off to pick a default for each language. Previewing a different model does not change those defaults.

Both switches start on. You can keep detection on and still choose your own model for each language.

<img src="readme/model-defaults.png" width="380" alt="Model defaults with separate switches for language detection and model selection">

If a navigation app reads out tags such as `<break time="700ms"/>`, open **Pronunciation → Ignore SSML tags**. This option starts off and applies to all languages. It removes tags without performing timed pauses or pitch changes.

<img src="readme/pronunciation.png" width="380" alt="Pronunciation settings with Ignore SSML tags above the language picker and Add rule button">

## Pronunciation and numbers


Open **Pronunciation** and choose the **speech language**, independently of the interface. Add an RE2 regular expression, a replacement and a sample. For example, `\bCPU\b` → `C P U` or `Part ([0-9]+)` → `component $1`. The preview shows the rule being edited. Empty replacements remove matching text. Disable, reorder or delete saved rules at any time. RE2 does not support lookaround or backreferences in patterns. Rules stay on this device. The example is not saved.

For each original sentence, enabled rules run from top to bottom before built-in number handling. A rule cannot cross sentence boundaries. A completely removed sentence is silent. Sentence positions still refer to the original text. The editor limits rule count (100 per language), pattern length (512) and replacement length (1024); processing stops on excessive expansion or too many matches.

The engine expands common metric and electrical measurements, speeds, temperatures, storage, percentages, decimal digits and halves/quarters before units. For example, `1,5 km` becomes `1 Komma fünf Kilometer` in German. `1m 39s` is a duration; `1m` alone is a length. Four-digit-year slash dates use localized calendar names. A regionless English request leaves ambiguous dates like `03/04/2026` alone; explicit US and UK regions use their respective order. These are pronunciation aids, not a general math parser. Model behavior still varies by language.

## Reading apps and playback

The engine follows Android’s speech rate (50–300%) and pitch (50–200%) independently. Turn off **Use Android voice settings** in the preview to experiment without changing other apps. The interface follows the device theme and supports English, French, German, Portuguese and Spanish. The interface language does not limit the languages Phonon can speak.

On Android 8 or later, compatible readers can highlight the current sentence, not individual words. Kindle support depends on the device, book and availability of Assistive Reader. Phonon cannot bypass DRM.

## Privacy

Speech synthesis and language detection run on your device. Phonon does not send your reading text or generated audio to a server. Model and voice downloads contact Hugging Face and its download servers. The app encrypts saved tokens and sends them only to Hugging Face. Use the delete action to remove a saved token. Leaving the field empty does not delete it.

The GitHub build’s [update check](#updates-and-installation-warnings) contacts GitHub without your text or Hugging Face token. Phonon caches successful checks for six hours and skips them for installations it identifies as F-Droid or F-Droid Basic. Using the speech engine alone does not trigger an update check.

## FAQ and troubleshooting

### Why does my reader still use another voice?

Play the preview in Phonon, then the sample in Android settings. If both work, check whether the reader uses Android TTS or its own voices. An explicit voice or language in the reader takes priority over automatic detection.

### Why is a language or voice missing?

Check that a model for that language is installed. Tap the model, select the language and look for the voice download button. If a 40M download fails, [check approval and token access](#how-to-download-a-40m-model). A voice pack alone cannot add a language to a model.

### Why does the first sentence take longer?

Loading a model into memory takes time, especially when switching languages. Try a second sentence with the same model. If the preview never starts, check the [processor requirements](#install-and-set-up).

For other problems, [report an issue](https://github.com/Zwiebelrostbraten/phonon-tts-android/issues) with your app version, device, model and a harmless example. Keep tokens and private text out of reports. [Report security issues privately](../SECURITY.md).

## Credits and licenses

Phonon and its models are by **Gradium**. This community-maintained Android app is based on [gradium-ai/xn-ptts](https://github.com/gradium-ai/xn-ptts) and is not an official Gradium app. Code is available under [MIT](../LICENSE-MIT) **or** [Apache-2.0](../LICENSE-APACHE). Model terms are listed in [Models](#models); public voices are Apache-2.0.

Thanks to [shrimansoft](https://github.com/shrimansoft/phonon-tts-android) for model search and catalog contributions and [cadecomposer](https://github.com/Zwiebelrostbraten/phonon-tts-android/pull/1) for the SSML filter and tests.

See the [bundled notices](../android/tts-engine/src/main/assets/licenses/NOTICE.txt), [voice attribution](../android/tts-engine/src/main/assets/licenses/Voices-NOTICE.txt) and [Sonic license](../android/tts-engine/src/main/assets/licenses/Sonic-LICENSE.txt). The [upstream project](https://github.com/gradium-ai/xn-ptts) documents the original runtime and other integrations. See also the [franc language profiles](../android/tts-engine/src/main/assets/licenses/Franc.txt) and [RE2/J license](../android/tts-engine/src/main/assets/licenses/RE2J-LICENSE.txt).
