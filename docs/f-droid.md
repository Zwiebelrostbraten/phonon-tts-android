# F-Droid packaging notes

The [draft recipe](../fdroid/metadata/io.github.zwiebelrostbraten.phonontts.yml) targets **1.4.1 (code 21)**. This is a submission candidate, not an F-Droid listing. For the current build, use the [Android development guide](android-development.md). For an installable APK, use [GitHub Releases](https://github.com/Zwiebelrostbraten/phonon-tts-android/releases/latest).

## Licensing and review

F-Droid distribution selects **MIT**, exercising one option of the dual license without relicensing the source. Both `LICENSE-MIT` and `LICENSE-APACHE` stay. Code remains **MIT OR Apache-2.0**, with upstream attribution and third-party notices retained. The English `phonon-31m-en` checkpoint and public voice embeddings use Apache-2.0. The sixteen optional 40M checkpoints use **CC-BY-NC-4.0**, require Hugging Face approval and a user-provided read token. No weights or embeddings are bundled. All 17 model choices, five UI languages and 165 downloadable public voices remain available, including German and multilingual speech.

The recipe proposes `NonFreeAssets` with an English explanation. These functional speech models may require a different anti-feature classification or affect eligibility: **F-Droid maintainers decide**. Please review the optional download flow, consent, licensing and Hugging Face service use; an anti-feature declaration is not a waiver. The app can provide English speech with freely licensed assets. Accepted [Ramblr metadata](https://gitlab.com/fdroid/fdroiddata/-/blob/master/metadata/com.trevornk.ramblr.yml) declares NonFreeAssets for an optional, consented downloaded model; this supports review of the proposal but does not guarantee acceptance. No token, account or gated download is required to compile the app.

See the official [inclusion policy](https://f-droid.org/docs/Inclusion_Policy/), [anti-features](https://f-droid.org/docs/Anti-Features/) and [submission guide](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/). Do not claim reproducible builds without independently comparing identical APKs; see [F-Droid reproducibility](https://f-droid.org/docs/Reproducible_Builds/).

## Building and comparing variants

After building the native libraries, run `bash gradlew -Pfdroid=true assembleRelease` in `android/tts-engine`. The flag disables the GitHub release check at compile time, independent of installer. The default GitHub APK keeps that check. These are **different binaries**; do not use the GitHub APK as the reproducible reference for this recipe. Compare two unsigned builds of the same variant instead.

For a local packaging test, copy the recipe into `metadata/` in a separate fdroiddata checkout and run:

```sh
fdroid lint io.github.zwiebelrostbraten.phonontts
fdroid build --test --scan-binary io.github.zwiebelrostbraten.phonontts:21
```

This runs the local build and scanners, not the official F-Droid build server. Store screenshots show the unchanged 1.4.0 interface with the Apache-licensed English model installed. The English preview text matches that model even when the controls are localized.

## Before submitting a newer release

1. Select the reviewed Git tag. Match its `versionName` and `versionCode` to the metadata, build entry, current version fields and Fastlane changelog. The application ID is `io.github.zwiebelrostbraten.phonontts`.
2. Review the current dependency licenses, downloadable assets, automatic voice packs and GitHub update check. Verify the installer detection in `ReleaseCheck.kt` against the intended distribution path. Ask F-Droid maintainers about eligibility and anti-features.
3. Follow the [source build and test instructions](android-development.md#build-and-package) from a clean checkout. Use the pinned toolchain and lockfile. Check the unsigned APK for both CPU architectures, alignment and absence of bundled weights.
4. In a separate fdroiddata checkout, review the Rust provisioning and run the scanner, metadata checks and server build against the selected tag. Record test output and any exceptions before requesting review. A local build alone does not establish reproducibility.

## Signing and identity audit

Release is optimized and **unsigned by default**. It never uses the debug signer. The resulting unsigned APK is build evidence, not directly installable. F-Droid would compile the tagged sources and sign the resulting APK with its own app key; it does not sign or republish the locally supplied APK. Other distributors must sign their own artifacts separately. No private keys or credentials belong in the source tree, metadata or build logs.

The Community package does not migrate data from the earlier `ai.gradium.phonon.tts` application. Manifest components use full Kotlin class names; `tts_engine.xml` correctly names `ai.gradium.phonon.tts.SettingsActivity` (a class, not an application ID). Runtime TTS selection uses the context's `packageName`; manifest permission placeholders use `${applicationId}`. Instrumentation also uses the target context package. No app-defined provider/account authority or old explicit package intent exists; the merged AndroidX startup provider uses the new application ID in its authority. The Keystore alias is app-UID scoped and does not share keys across these identities. Historical releases, tags, validation records and signatures are unchanged.

## Historical validation: 1.1.0 only

The following results refer to the original packaging trial, not to the current source tree. See the [original preparation instructions](https://github.com/Zwiebelrostbraten/phonon-tts-android/blob/v1.1.0/docs/f-droid.md) for version-specific commands.

Local preparation checks compiled both ABIs from a clean source archive with frozen native dependencies, built the optimized unsigned APK, and passed resource/ABI/alignment checks, 12 Python tests (including four metadata contracts), 46 JVM tests (1 optional network test skipped) and 132 Rust tests/doctests (1 private-model test ignored). The local fdroidserver source scan found zero fatal findings or warnings. Metadata uses the MIT distribution option; real lint and canonical formatting are checked with official category/anti-feature definitions.

The recipe itself was also executed end to end by fdroidserver 2.4.5 (`fdroid build --test --latest --no-tarball --scan-binary`) against an exact copy of the trial source tree served from a temporary local Git mirror, with no build or scan skips: it cloned the tag, scanned the source, provisioned Rust, cargo-ndk, the SDK package and Gradle, compiled both JNI ABIs from this repository, assembled the release, scanned the APK for known non-free classes and extra signing blocks, and reported `1 build succeeded`. The resulting unsigned APK passed the identity/version/SDK/ABI/alignment/weights checks. This exercised the recipe, not the official build-server VM image, and the maintainers' own infrastructure remains the authoritative run.
