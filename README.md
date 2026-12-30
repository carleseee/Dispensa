# Dispensa

> The smart, shared pantry for Android

[![Android CI](https://github.com/carleseee/Dispensa/actions/workflows/android-security.yml/badge.svg)](https://github.com/carleseee/Dispensa/actions/workflows/android-security.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20%28API%2024%2B%29-green.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-purple.svg)](https://kotlinlang.org)
[![Material 3](https://img.shields.io/badge/UI-Material%203-6750A4.svg)](https://m3.material.io)
[![Firebase](https://img.shields.io/badge/Backend-Firebase%20%7C%20Gemini-FFCA28.svg?logo=firebase&logoColor=black)](https://firebase.google.com)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-Buy%20me%20a%20coffee-FF5E5B.svg?logo=ko-fi&logoColor=white)](https://ko-fi.com/carlese)

**Dispensa** is an open-source Android app for managing your pantry, expiry dates, shopping list, meal planning, and family recipes. It is built with Jetpack Compose and Material 3, syncs data with Cloud Firestore, and uses Firebase AI (Gemini) to suggest recipes from the ingredients you already have at home.

Version **2.0.0** adds inventory and planning exports: choose the household spaces to save as **XLSX, CSV or JSON** from the Pantry spaces card and export the Planning week or month in the same formats. It builds on the 1.9.0 contextual FAB, the 1.8.0 drag-and-drop reordering for shopping items, household spaces and list chips, the 1.7.0 insertion-order shopping list, the 1.6.0 switch and sign-in polish, the 1.5.0 recipe-linked shopping items, the 1.4.0 recipe portions, the 1.3.0 multiple shopping lists, the 1.2.0 recipe import and the high-contrast 1.1.0 interface with the side drawer, horizontal pager, compact headers, and bottom-sheet forms.

---

## Preview

<p align="center">
  <img src="docs/screenshots/pantry.png" width="220" alt="Pantry" />
  &nbsp;
  <img src="docs/screenshots/shopping.png" width="220" alt="Shopping list" />
  &nbsp;
  <img src="docs/screenshots/planning.png" width="220" alt="Meal planning" />
</p>
<p align="center">
  <img src="docs/screenshots/recipes.png" width="220" alt="Recipes" />
  &nbsp;
  <img src="docs/screenshots/house.png" width="220" alt="Home" />
</p>

> Screenshots are taken from the app in guest mode.

---

## What's new in 2.0.0

- **Export pantry**: the download icon next to the spaces menu lets you pick which household spaces to export and save them as XLSX, CSV or JSON.
- **Export planning**: the Planning download icon now offers the same XLSX, CSV and JSON formats.

See [`CHANGELOG.md`](CHANGELOG.md) for the complete list.

---

## What's new in 1.9.0

- **FAB during swipe**: the contextual FAB now switches to the nearest section once the swipe passes halfway, without waiting for the pager to settle.

See [`CHANGELOG.md`](CHANGELOG.md) for the complete list.

---

## What's new in 1.8.0

- **Reorder shopping items**: hold an active item and drag it up or down; the order is saved encrypted and synced, with guest-mode support.
- **Hold the row**: removed the drag-handle icons from shopping items and household spaces. Long-press the row itself to move it.
- **Faster drag**: the hold before reordering starts is now 250 ms for shopping items, spaces and list chips.
- **Moving between lists**: items moved to another list no longer keep their old manual position.

See [`CHANGELOG.md`](CHANGELOG.md) for the complete list.

---

## What's new in 1.7.0

- **Insertion order**: the active shopping list follows the order items were added, oldest first and newest last, so a new product always goes to the bottom.
- **Supermarket route**: add products in aisle order and keep that sequence across reloads and devices.
- **Batch order**: ingredients added together from recipes or planning keep their ingredient sequence through an encrypted batch index.
- **Check and uncheck**: bought items move to the Completed section and return to their original spot when unchecked.

See [`CHANGELOG.md`](CHANGELOG.md) for the complete list.

---

## What's new in 1.6.0

- **Consistent switches**: checked switches follow the selected accent colour; unchecked switches keep a visible track, thumb and outline on dark and AMOLED surfaces.
- **Readable disabled state**: the AMOLED switch stays legible when the theme is not dark, and the whole row is no longer dimmed.
- **Accent sign-in**: the Google sign-in button and the cloud icon in Settings use the accent colour.
- **Re-login fix**: signing out and back in no longer keeps a stale `PERMISSION_DENIED` state; transient Firestore denials are retried and Retry reloads the dashboard.

See [`CHANGELOG.md`](CHANGELOG.md) for the complete list.

---

## What's new in 1.5.0

- **Recipe-linked shopping items**: each item remembers the recipe it came from; the recipe icon next to the quantity opens that recipe, or a picker when more than one recipe uses the ingredient.
- **Recipe cleanup**: deleting a recipe updates the recipe icon on linked items, hiding it when no other recipe needs the ingredient.
- **Shopping controls**: Select, Select all and Cancel are neutral text actions; only Delete is red. The add-to-shopping form keeps its actions visible above the keyboard and navigation bar.
- **New notification icon**: the rounded fork-and-knife mark.

See [`CHANGELOG.md`](CHANGELOG.md) for the complete list.

---

## What's new in 1.4.0

- **People stepper**: choose the number of people in the recipe detail sheet, in the import preview, in the manual recipe form and in the planning sheet, with the house member count as the default.
- **Live doses**: ingredient quantities update instantly while viewing, adding or importing a recipe, while the original recipe yield stays visible.
- **Shopping and planning**: the selected people count is used when adding missing ingredients to the shopping list and when planning a meal.
- **Automatic shopping sync**: editing a recipe updates the quantities already added to the shopping list, including removed and newly missing ingredients.
- **Save to the shopping list**: if the ingredients are already there, the recipe detail offers **Update shopping list** with the selected portions instead of adding duplicates.
- **Bulk shopping actions**: use **Select**, **Select all** and confirmed bulk delete to clean up the active list.
- **Smart scaling**: fractions, ranges, kitchen units and kg/L to g/ml conversions are handled automatically; `q.b.` stays unchanged.
- **Clearer hint**: the chip reorder hint now reads “Hold to reorder” in every language.

See [`CHANGELOG.md`](CHANGELOG.md) for the complete list.

---

## What's new in 1.3.0

- **Multiple shopping lists**: create, rename, and delete lists; the last list stays protected.
- **List chips**: switch lists with one tap, with the progress card and visible items scoped to the active list.
- **List manager**: a dedicated clipboard button next to **Add product**.
- **Item moves**: move a single item, or decide where the items of a deleted list should go.
- **Recipe ingredients**: choose the destination list every time you add missing ingredients from a recipe.
- **Drag to reorder**: hold a chip and drag it horizontally; the order is saved per house and survives restarts.
- **New icon**: a custom clipboard with a checklist replaces the folder, with the Gemini icon aligned to the same size.
- **Default list**: “Spesa” remains the fallback for existing items and is persisted on first rename or reorder.
- **Firestore rules**: new `shoppingLists` rules, `listId` validation, and a fix for the default-list rename permission error.

See [`CHANGELOG.md`](CHANGELOG.md) for the complete list.

---

## What's new in 1.2.0

- **Recipe import from links**: share a URL from Chrome, Cookidoo, AllRecipes, or another app, or paste it in the import sheet.
- **Schema.org parsing** with support for JSON-LD graphs and top-level arrays, plus a fallback when a site blocks direct requests.
- **Pantry-aware matching**: parsed ingredient names are compared against the pantry, avoiding false positives such as `sale` vs `salmone`.
- **Quantities, units, and fractions**: extracts quantity/unit/name, merges duplicates, normalizes unit aliases, and shows kitchen fractions such as `1/4` and `1 1/2`.
- **Language detection and translation** to the app language for signed-in users, while preserving the original recipe.
- **Language and original text**: imported recipe cards show the source language and a translated badge, with a one-tap switch between the translation and the original in the detail sheet.
- **Recipe-aware shopping**: recipe ingredients are labelled as recipes, and deleting a recipe asks whether to remove its associated shopping items.
- **Planning editing**: long-press or use the ⋮ menu to move a planned meal to another day or meal slot, or delete it.
- **Clearer actions**: accent save/confirm buttons, brighter drawer sections, and simpler add flows.
- **Undo deletion** for recipes and storage spaces.

See [`CHANGELOG.md`](CHANGELOG.md) for the complete list.

---

## What's new in 1.1.0

- **Side drawer** replaces the bottom navigation, with profile, houses, sections, and settings.
- **Horizontal pager** across Pantry, Shopping, Planning, Recipes, and Home, synchronized with the drawer and tabs.
- **Compact headers** with the profile avatar always visible and a downward swipe to open the drawer.
- **Bottom-sheet forms** for products, shopping items, meals, spaces, recipes, send-to-planning, and account actions.
- **Contextual FAB** that stays visible and switches action based on the current section.
- **Minimal visual system** with tonal surfaces, softer corners, stronger typography, AMOLED support, and consistent light/dark accents.
- **Recipes reorganized**: personal recipes first, Chef AI accessible from the Gemini button.
- **Frequent-product chips** removable with a long press, with haptic feedback.
- **Firestore rules v2 restored**, fixing the `PERMISSION_DENIED` error that could appear after signing in with Google again.

See [`CHANGELOG.md`](CHANGELOG.md) for the complete list.

---

## Features

- **Multi-space inventory**: fridge, pantry, cellar, freezer, and custom shelves, with quantities, units, and categories.
- **Smart expiry tracking**: fresh, expiring, and expired states with anti-waste suggestions.
- **Smart shopping list**: suggestions from low stock and expiring products, with one-tap moves into the pantry.
- **Chef AI**: recipes generated by Firebase AI (Gemini) from available ingredients, with an anti-waste mode, saved recipes, and missing-ingredient export.
- **Personal recipes**: create, edit, send to Planning, and manage ingredients.
- **Recipe import**: share a recipe link from a browser or Cookidoo, preview it, and save it with ingredients, steps, source, language badges, and an original/translation toggle.
- **Shared houses**: invite codes, members, roles, and real-time Cloud Firestore sync.
- **Barcode scanning**: CameraX and ML Kit, enriched with Open Food Facts data.
- **Customizable Material 3 UI**: light, dark, or system theme, seven accent colors, and pure-black AMOLED.
- **9 languages**: Italian, English, French, German, Spanish, Russian, Chinese, Japanese, and Polish.
- **Complete settings**: appearance, language, security, support, and account.
- **Firebase security**: Google sign-in, Firebase App Check, and strict Firestore rules.
- **End-to-end encryption**: house content encrypted on-device with AES-256-GCM and per-house keys.
- **Backup and recovery**: recovery phrase and Google Drive App Data backup.
- **In-app updates**: GitHub release checks, APK download, and guided installation.
- **Adaptive layout**: optimized for phones and tablets.

---

## Navigation

1. **Side drawer** — profile, house selection, sections, settings.
2. **Horizontal pager** — Pantry → Shopping → Planning → Recipes → Home.
3. **Compact header** — title, subtitle, and profile avatar; swipe downward to open the drawer.
4. **Horizontal swipe** — switch sections; row swipes remain dedicated to contextual actions.
5. **Contextual FAB** — adds a product, shopping item, meal, recipe, or space depending on the section.

All creation flows use Material 3 **bottom sheets**, not centered dialogs.

---

## Architecture

```text
 [ Jetpack Compose UI ]
            │
            ▼
 [ DispensaViewModel ]
            │
            ├── DispensaRepository ──► Cloud Firestore
            ├── RecipeAiRepository ──► Firebase AI (Gemini)
            └── OpenFoodFactsClient ─► Open Food Facts API
```

1. **Compose UI**: screens organized in a five-section pager, with a drawer and reusable Material 3 components.
2. **ViewModel**: exposes UI state through `StateFlow` and coordinates repositories, authentication, navigation, and feedback.
3. **Repositories**: encapsulate Firestore, Firebase AI, Open Food Facts, and business rules such as expiry, suggestions, and quotas.
4. **Theme**: `DispensaTheme` provides a minimal tonal design with motion, light/dark/system modes, seven accent palettes, and pure-black AMOLED.
5. **E2EE**: each house has a random AES-256-GCM key. Sensitive content is encrypted before being written to Firestore; the key is wrapped with the RSA public key of each member device, while the private key stays in the Android Keystore.

---

## Build and requirements

### Prerequisites

- **Android Studio** compatible with Android Gradle Plugin 9.5.3
- **JDK**: latest installed Oracle JDK (Gradle runs on `JAVA_HOME` / `java` on `PATH`)
- **Android SDK**: `compileSdk = 37.1`, `targetSdk = 37`, `minSdk = 24` (Android 7.0+)

### Command line

The project includes the Gradle Wrapper.

```bash
# Clone the repository
git clone https://github.com/carleseee/Dispensa.git
cd Dispensa

# Debug APK
./gradlew assembleDebug

# Signed release APK (requires the production keystore)
./gradlew assembleRelease

# Unit tests
./gradlew testDebugUnitTest

# Android Lint
./gradlew lintDebug
```

Build outputs:

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`
- `app/release/Dispensa-2.0.0.apk` (copy produced by `exportRelease`)

> The signed release build reads the keystore only from the `KEYSTORE_PATH`, `KEY_ALIAS`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables (for example via the local `Release.ps1` script on the maintainer's host). Without these variables `assembleRelease` produces an unsigned APK. No keystore password or keystore path is stored in the repository.

### Debug keystore

Debug builds use the standard Android debug keystore generated automatically by AGP in `~/.android/debug.keystore`; no project setup is required.

---

## Firebase and Gemini setup

1. Add your `app/google-services.json` to connect the Firebase project.
2. Make sure it contains the Android client `com.carlese.dispensa.app` with both **debug and release** SHA-1 fingerprints.
3. Enable **Firebase AI Logic** in the Firebase project for Chef AI recipes.
4. Configure **Firebase App Check** with the reCAPTCHA provider for release builds.
5. Publish the Firestore rules from the **Firebase console** (Firestore → Rules) using [`firestore.rules`](firestore.rules).

> Without `google-services.json`, the build generates a dummy configuration for the `com.carlese.dispensa.app` package so the project still compiles out of the box.

The reference Firebase project is `dispensa-app-2026`. The rules in [`firestore.rules`](firestore.rules) must start with `rules_version = '2';`: without that line Firestore uses the v1 engine and queries using `array-contains` can be rejected.

---

## Security and privacy

Dispensa is designed with privacy first:

- **No analytics**: no usage data is collected or transmitted.
- **End-to-end encryption**: pantry, shopping, and recipe content is encrypted on-device with AES-256-GCM. The house key is shared only with members' devices through RSA keys; the server sees only ciphertext.
- **Firestore rules**: every document is accessible only to authorized house members.
- **Firebase App Check**: built-in debug provider support; add your reCAPTCHA key for release builds.
- **Secrets outside the repository**: `google-services.json`, keystores, and local configuration are excluded through `.gitignore`.
- **Backup disabled**: local data is not included in system backups.

> The house name and member display names are encrypted. Only the invite code remains readable, since it is required to join. A new device receives the key when another member opens the app, or through the recovery phrase generated in the Home section. Chef AI requests send ingredients to Firebase AI/Gemini and are not covered by end-to-end encryption.

---

## Project structure

```text
app/src/main/java/com/carlese/dispensa/app/
├── MainActivity.kt              # Shell, drawer, pager, navigation
├── data/                        # Repositories, Firebase, security, models
├── ui/components/               # Drawer, headers, bottom sheets, components
├── ui/screens/                  # Pantry, Shopping, Planning, Recipes, Home
├── ui/theme/                    # Minimal tonal theme, colors, typography
└── ui/viewmodel/                # UI state and coordination
```

---

## Release

Build the signed APK locally:

```bash
./gradlew assembleRelease
```

The APK is copied to `app/release/Dispensa-2.0.0.apk`. On the maintainer's host the local release script builds, signs, verifies and (with `-Publish`) creates the GitHub release and uploads the APK using the stored Git credentials, without any extra CLI. Pushing a tag (`2.0.0` or `v2.0.0`) runs the integrity workflow with the run name:

```text
release: Dispensa <version>
```

---

## Support the project

If you find **Dispensa** useful and want to support its development, you can buy me a coffee on Ko-fi.

[![Donate on Ko-fi](https://img.shields.io/badge/Donate%20on-Ko--fi-FF5E5B.svg?style=for-the-badge&logo=ko-fi&logoColor=white)](https://ko-fi.com/carlese)

---

## License

This project is released under the **MIT** license. See [LICENSE](LICENSE) for details.

---

## Feedback

Found a bug or have a feature request? Open an issue or submit a pull request on [GitHub](https://github.com/carleseee/Dispensa).
