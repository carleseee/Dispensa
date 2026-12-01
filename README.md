# Dispensa

> The shared, smart home pantry for Android

[![Android CI](https://github.com/carleseee/Dispensa/actions/workflows/android-security.yml/badge.svg)](https://github.com/carleseee/Dispensa/actions/workflows/android-security.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20%28API%2024%2B%29-green.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-purple.svg)](https://kotlinlang.org)
[![Material 3](https://img.shields.io/badge/UI-Material%203-6750A4.svg)](https://m3.material.io)
[![Firebase](https://img.shields.io/badge/Backend-Firebase%20%7C%20Gemini-FFCA28.svg?logo=firebase&logoColor=black)](https://firebase.google.com)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-Buy%20me%20a%20coffee-FF5E5B.svg?logo=ko-fi&logoColor=white)](https://ko-fi.com/carlese)

**Dispensa** is an open-source Android app for managing a home pantry, shopping list, meal planning, recipes and shared households. It is built with Jetpack Compose and Material 3, syncs house content through Cloud Firestore, and uses Firebase AI (Gemini) to suggest recipes from the ingredients you already have.

House content — spaces, products, shopping list, planned meals, recipes and member names — is encrypted on the device with AES-256-GCM before it reaches the cloud. House keys are wrapped per device with RSA; private keys stay in the Android Keystore. Recovery phrases and an optional Gemini key can be backed up in the app's private Google Drive App Data folder.

---

## Screenshots

UI previews with demo data. No personal data is shown.

| Pantry | Shopping list | Meal planning | Recipes |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/pantry.png" width="200" alt="Pantry screen with demo products" /> | <img src="docs/screenshots/shopping.png" width="200" alt="Shopping list screen with demo items" /> | <img src="docs/screenshots/planning.png" width="200" alt="Meal planning screen with demo meals" /> | <img src="docs/screenshots/recipes.png" width="200" alt="Recipes screen with demo recipes" /> |

<p align="center">
  <img src="docs/screenshots/house.png" width="210" alt="House screen with demo members and spaces" />
</p>

---

## Features

- **Smart pantry**: fridges, pantries, cellars, freezers and custom shelves, with quantities, units, package sizes, categories and expiry dates.
- **Expiry intelligence**: fresh / expiring / expired states and anti-waste suggestions.
- **Smart shopping list**: suggestions from low stock and expiring products, plus one-tap moves of completed items into the pantry.
- **Meal planning**: breakfast, lunch and dinner; free dishes or recipes from your personal collection.
- **Recipes**: Chef AI suggestions via Firebase AI (Gemini) and personal recipes with editable time, servings, difficulty and dish type.
- **Shared households**: invite codes, members, roles and real-time synchronization on Cloud Firestore.
- **Barcode scanning**: CameraX + ML Kit, enriched with product data from Open Food Facts.
- **Google Drive backup**: recovery phrases and an optional Gemini key stored in the app's private `drive.appdata` folder, so a new device can restore houses.
- **Material 3**: light, dark and system themes, multiple accents and AMOLED pure black.
- **Nine languages**: Italian, English, French, German, Spanish, Russian, Chinese, Japanese and Polish.
- **No ads, no tracking, no data selling.**

---

## Architecture

```text
 [ Jetpack Compose UI ]
            │
            ▼
 [ ViewModel + StateFlow ]
            │
            ▼
 [ DispensaRepository ]
      │             │
      │             └──► [ Cloud Firestore ]  ciphertext + metadata
      │
      ├──► [ HouseSecurity ]
      │        ├── AES-256-GCM content encryption
      │        ├── RSA key wraps per device
      │        └── Android Keystore private keys
      │
      ├──► [ Google Drive App Data ]  recovery phrases + optional Gemini key
      │
      ├──► [ Firebase AI / Gemini ]  recipe suggestions
      └──► [ Open Food Facts ]       barcode lookups
```

- **Content encryption**: each house has a random AES-256 key; every document payload is encrypted on-device with a unique IV.
- **Device keys**: an RSA key pair per install; the public key wraps the house key, the private key never leaves the Android Keystore.
- **Recovery**: house recovery phrases are stored in the private Drive App Data folder and used to re-wrap the house key on a new device.
- **Sync**: Firestore stores ciphertext plus non-sensitive metadata (IDs, timestamps, member UIDs) required for real-time synchronization.

---

## Building & Requirements

### Prerequisites
- **Android Studio** compatible with Android Gradle Plugin 9.5.3
- **JDK** 17
- **Android SDK** `compileSdk = 37`, `minSdk = 24` (Android 7.0+)

### Build from the command line
The project includes the Gradle Wrapper. If no `google-services.json` is present, the build generates a safe dummy configuration so it can compile without Firebase credentials:

```bash
git clone https://github.com/carleseee/Dispensa.git
cd Dispensa

# Debug APK
./gradlew assembleDebug

# Unit tests
./gradlew testDebugUnitTest

# Lint
./gradlew lintDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Release signing uses an external keystore (not committed). Configure it through `keystore.properties` or environment variables as described in `app/build.gradle.kts`.

---

## Security & Privacy

- **Encrypted house content**: pantry, shopping list, meals, recipes and member names are encrypted before upload.
- **Android Keystore**: device private keys are hardware-backed and never sent to a server.
- **Private Drive backup**: only the app's own hidden `appdata` folder is used; the app cannot access other Drive files.
- **No analytics or advertising**: no ad networks, no profiling analytics, no data selling.
- **Open source**: the full implementation is inspectable and testable.

Read the full policy: [dispensa-app-2026.firebaseapp.com/privacy.html](https://dispensa-app-2026.firebaseapp.com/privacy.html)

> Recovery phrases stored in Drive are protected by your Google account, but they are not encrypted with a separate password. Keep your account access secure.

---

## Download

Latest release: [github.com/carleseee/Dispensa/releases/latest](https://github.com/carleseee/Dispensa/releases/latest)

---

## Support the Project

If you find **Dispensa** useful and want to support its development:

[![Donate on Ko-fi](https://img.shields.io/badge/Donate%20on%20Ko--fi-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=white)](https://ko-fi.com/carlese)

---

## License

This project is licensed under the **MIT License**. See the [LICENSE](LICENSE) file for details.

---

## Feedback & Bug Reports

Found a bug or have a feature request? Open an issue or submit a pull request on [GitHub](https://github.com/carleseee/Dispensa).
