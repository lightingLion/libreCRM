# Project constraints

- Treat 开发文档.md as the product requirements and visual specification.
- Keep the current scope. No call recording, system call-log access, cloud
  sync, analytics, or marketing SDKs. Customer data and model installation stay offline.
- Minimum Android version is API 28. Use Kotlin, Jetpack Compose, Material 3,
  Room, DataStore, and MVVM.
- Keep customer data local. Do not request permissions unless a shipped feature
  needs them. ACTION_CALL requires an explicit user action or a user-enabled,
  foreground auto-dial sequence. Keep manual, permission-return and automatic
  paths behind the same duplicate check. Never infer call success from an intent.
- OCR is opt-in. Never place model weights in APK assets. Keep the ZIP task,
  model hashes, paths and licenses in sync; disabling OCR must preserve drafts.
- Export and commit Room schema changes with a tested migration. Do not use
  destructive fallback or log customer names, phone numbers or notes.
- Define the PRD color tokens centrally in the theme and use those tokens across
  the UI. Preserve the paper, pine, ink, and warm editorial direction.
- Use real LXGW WenKai Regular, Medium, and Bold font files where available;
  keep the font's full license with the bundled assets.
- Keep stage boundaries visible in UI and documentation. Never present a
  placeholder as a working import or customer-management feature.
- Do not invent the final application ID, author contact, wallet address, or
  project license. The current application ID is a development placeholder.
- Build and inspect the affected module after each meaningful implementation
  step. Record only commands and results that actually occurred in TASKS.md.

## Verification

- Use JDK 17, SDK 36 and the Gradle wrapper. Run `bash gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:ocrModelPack`.
- Before a release also build `:app:assembleRelease`, inspect the APK for stray
  model assets and permissions, and check the signing identity. Never commit keys.
- Keep fixture-dependent benchmark skips explicit. Report JVM tests separately
  from physical-device checks, especially SIM, call lifecycle and OCR inference.
