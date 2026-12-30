# Changelog

## 2.0.0 - 2026-12-30

Inventory and planning export release.

### Highlights

- **Export pantry**: the download icon next to the spaces menu opens a sheet to choose which household spaces to export.
- **Three formats**: pantry exports are available as Excel (.xlsx), CSV (.csv) and JSON (.json), saved through the system file picker.
- **Planning export formats**: the Planning download icon now offers the same Excel, CSV and JSON choices alongside the existing planning and ingredients data.
- Version **2.0.0** (`versionCode 12`), same package and signature as 1.9.0.

## 1.9.0 - 2026-12-28

Swipe and FAB polish release.

### Highlights

- **Contextual FAB during swipe**: the FAB now switches to the nearest section as soon as the swipe passes halfway, instead of waiting for the pager to settle.
- **Immediate consistency**: tapping the FAB right after a swipe always belongs to the section you are moving toward.
- Version **1.9.0** (`versionCode 11`), same package and signature as 1.8.0.

## 1.8.0 - 2026-12-15

Drag-and-drop reordering release: arrange the shopping list, household spaces and list chips to match your supermarket route.

### Highlights

- **Reorder shopping items**: hold an active item and drag it up or down; the manual position is stored encrypted in the item payload, with no Firestore rules change.
- **Long press directly on the row**: removed the drag-handle icons from shopping items and household spaces. Hold the row and move it; tap, swipe and the three-dot actions keep working as before.
- **Shorter long press**: reordering starts after 250 ms instead of the system timeout, for shopping items, household spaces and list chips.
- **Guest mode**: keeps the same drag-and-drop order and persists it with the local data.
- **Moving items between lists**: the old manual position is cleared so the item does not jump to the top of the destination list.
- **Check and uncheck**: bought items move to the Completed section and return to their position when unchecked; new items stay at the bottom.
- Version **1.8.0** (`versionCode 10`), same package and signature as 1.7.0.

## 1.7.0 - 2026-12-14

Shopping list order release: items stay in the order they were added.

### Highlights

- **Insertion order**: the active shopping list is no longer sorted alphabetically. Items follow the order they were added, oldest first and newest last, so a new product always lands at the bottom.
- **Supermarket route**: add products while walking the aisles and keep that sequence across reloads and devices.
- **Recipes and planning**: ingredients added together in one batch keep their ingredient order thanks to an encrypted batch index; no Firestore rules change is needed.
- **Check and uncheck**: bought items move to the Completed section, and unchecked items return to their original position.
- **Guest mode**: keeps the same insertion order and persists it with the local data.
- Version **1.7.0** (`versionCode 9`), same package and signature as 1.6.0.

## 1.6.0 - 2026-12-09

Switch and sign-in polish release, plus a fix for the post-login "permission denied" state.

### Highlights

- **Consistent switches**: every switch now uses the same accent style. The checked state follows the selected accent colour, while the unchecked state keeps a clearly visible track, thumb and outline on dark and AMOLED surfaces.
- **All switches covered**: delete APK after install, AMOLED, expiry alerts, update checks and anti-waste in Recipes.
- **Accent sign-in**: the Google sign-in button and the cloud icon in Settings use the selected accent colour.
- **Re-login fix**: after a sign-out, the previous ViewModel could be reused at the next sign-in and keep showing `PERMISSION_DENIED`. The ViewModel is now reset when the session ends.
- **Resilient sync**: transient Firestore permission denials right after sign-in are retried instead of terminating the dashboard, and the Retry button now actually restarts loading.
- **AMOLED option**: the disabled state stays legible when the theme is not dark, without dimming the whole row.
- Version **1.6.0** (`versionCode 8`), same package and signature as 1.5.0.

## 1.5.0 - 2026-12-08

Recipe links and shopping polish release.

### Highlights

- **Recipe-linked shopping items**: each item keeps the recipe it came from. The recipe icon next to the quantity opens that recipe, or a picker when more than one recipe uses the ingredient.
- **Recipe cleanup**: deleting a recipe unlinks its shopping items. The recipe icon disappears when no other recipe needs the ingredient and stays when another recipe still does.
- **Shopping hint**: a short line under the list explains the recipe icon.
- **Notification icon**: the app now uses the rounded fork-and-knife mark.
- **Shopping controls**: Select, Select all, Cancel and Delete are plain text actions; only Delete is red. The add-to-shopping form keeps its actions visible above the keyboard and navigation bar.
- **Backend rules**: Firestore rules accept the recipe link field on shopping items.
- New strings are available in the nine supported languages.

Version **1.5.0** (`versionCode 7`), same package and signature as 1.4.0.

## 1.4.0 - 2026-12-05

Recipe portions release: choose how many people you are cooking for and let the ingredient amounts adapt.

### Highlights

- **People stepper** in the recipe detail sheet, the import preview, the manual recipe form and the planning sheet, defaulting to the house members and to the recipe servings in guest mode.
- **Live scaled ingredients**: quantities update instantly while adding, importing or viewing a recipe, while the original yield stays visible as “Dosi per 2 · ricetta per 4”.
- **Shopping list**: adding missing ingredients uses the selected people count.
- **Automatic shopping sync**: editing a recipe updates the quantities already added to the shopping list, removes ingredients no longer needed and adds new missing ones; checked items stay untouched.
- **Explicit shopping save**: when a saved recipe's ingredients are already in the list, the detail sheet offers **Update shopping list** instead of adding duplicates, applying the selected people and scaled quantities.
- **Bulk shopping actions**: a **Select** mode with **Select all** and confirmed bulk delete for the active list.
- **Planning**: the planning sheet asks for people and saves the chosen servings; the planned meal keeps scaled ingredients and shows the selected portions.
- **Smart rounding**: unit-aware rounding, fractions and ranges; kg/L become g/ml below one; `q.b.` stays unchanged.
- **Wording**: the chip hint is now the generic “Tieni premuto per riordinare”.
- Version **1.4.0** (`versionCode 5`), same package and signature as 1.3.0.

### Recipe portions

- New `IngredientScaler` utility that scales quantity-first and quantity-last lines, fractions, ranges and kitchen units without rewriting the rest of the ingredient.
- New shared `QuantityFormatter`, also used by the pantry and shopping quantity labels.
- The import preview and the manual add/edit form use the same stepper and scale their ingredient fields live before saving.
- Recipe edits reconcile recipe-sourced shopping items by canonical name, preserving the shopping scale when the recipe yield is unchanged.
- The recipe detail sheet switches to **Update shopping list** when its ingredients are already present; new missing ingredients are added to the same lists.
- Shopping items can be selected individually or all at once, then deleted with a confirmation dialog.
- List management rows use the same swipe actions as the rest of the app: right to delete, left to rename, with a three-dot/long-press bottom actions sheet.
- Storage spaces open the same bottom actions sheet on long press; reordering now uses the dedicated handle on each row.
- The base recipe is never modified from the detail sheet: the people count is a cooking-session choice.
- Planned meals store the selected people count and a scaled ingredient snapshot; changing the portions of an already planned meal remains a follow-up.
- Recipe detail, card shopping action, planning dialog and the Planning add-meal sheet all use the same count.
- New strings are available in the nine supported languages.

## 1.3.0 - 2026-12-05

Multiple shopping lists release: organize the shopping into named lists, switch them from chips, and reorder the chips with a long press.

### Highlights

- **Multiple shopping lists**: create, rename and delete lists from the list manager; the last remaining list is protected.
- **List chips** at the top of Shopping: switch list with one tap. The progress card and the visible items are scoped to the active list, while the drawer badge still counts every unchecked item.
- **Dedicated list button**: a clipboard FAB next to **Add product** opens the list manager.
- **Moving and deleting**: deleting a non-empty list asks whether to move its items to another list or delete them; a single item can be moved from its context menu.
- **Recipe ingredients**: when adding missing ingredients from a recipe, the app always asks which list to use.
- **Long-press reorder**: hold a chip and drag it horizontally; the new order is persisted per house and survives restarts.
- **New list icon**: a custom clipboard with a checklist replaces the folder across the FAB, chips, list sheet and pickers; the Gemini icon is aligned to the same optical size.
- **Default list**: “Spesa” remains the fallback for items without a list id. It is persisted on the first rename or reorder.
- **Firestore rules**: added `shoppingLists` and `listId` validation, and fixed the `PERMISSION_DENIED` error when renaming the default list by allowing an existence check on a non-existent list id.
- **Localization**: all new strings are available in the nine supported languages.
- Version **1.3.0** (`versionCode 4`), same package and signature as 1.2.0.

### Shopping lists

- New `ShoppingList` model and `listId` on shopping items; documents without a list id are treated as the default list.
- The last list cannot be deleted; deleting a non-empty list offers to move its items or delete them.
- List names are limited to 40 characters; shopping items keep their existing encrypted format.
- New list order and list assignment are saved in Guest mode and synchronized through Firestore for signed-in users.
- The list manager shows the number of items in each list, the selected list, and rename/delete actions.
- Moving a list item or adding recipe ingredients opens a **Select list** picker with the list icon.
- Long-press reorder includes a subtle hint under the chips and keeps the dragged chip above the others.
- Added the `shoppingLists` Firestore rules, `listId` validation and the read rule for non-existent list ids.

## 1.2.0 - 2026-12-04

Recipe import release: share a link from a browser or Cookidoo and turn it into a saved recipe.

### Highlights

- **Share target**: send a link from Chrome, Cookidoo, AllRecipes or another app directly to Dispensa.
- **Recipe import sheet** with editable title, ingredients, steps, time, servings, language and source.
- Reads schema.org JSON-LD from recipe pages, including top-level JSON arrays and Cookidoo pages.
- Fallback for sites that block direct requests; clear manual-entry path when a page is unavailable.
- **Pantry-aware ingredients**: matches the parsed ingredient name against the pantry and avoids false matches such as "sale" vs "salmone"; generic pantry names also cover variants such as "radicchio" vs "radicchio lungo".
- **Live pantry checks**: availability is recalculated when you open a recipe and when you pick it for Planning.
- **Favourites removed**: generated recipes are saved directly to personal recipes, without a separate favourites list.
- **Quantities and units**: quantity/unit/name extraction, unit aliases, duplicate merging, metric conversions and kitchen fractions (`1/4`, `1/2`, `1 1/2`).
- **Recipe actions**: long-press now opens the standard bottom-sheet menu, with neutral text, red delete and **Send to shopping list** for missing ingredients.
- **Language and original text**: imported recipe cards show the source language and a **Translated** badge; a filled accent chip in the detail sheet switches between the translation and the original text.
- **Form actions**: save and confirm buttons inside FAB sheets use the theme accent; the pantry add form uses **+ Add**.
- **Section colours**: brighter drawer palette with yellow, fuchsia, blue, red and green tiles, plus larger section rows.
- **Spaces card**: removed the duplicate add action from the spaces box; the FAB remains the single entry point.
- **Shopping list**: recipe-sourced chips now read **Recipes** instead of “AI recipe”.
- **Recipe deletion**: choose **Cancel**, **Recipe only**, or **Recipe + Ingredients (List)**; associated shopping items are detected automatically.
- **Planning editing**: long-press or use the ⋮ menu on a planned meal to change its day and meal slot, or delete it.
- **Import preview**: adjust dish type and difficulty before saving; the second action is **Save and add to shopping list**.
- **Language detection and translation** to the app language for signed-in users, preserving the original text.
- **Undo** deletion for recipes and storage spaces.
- Version **1.2.0** (`versionCode 3`), same package and signature as 1.1.0.

## 1.1.0 — 2026-12-03

Full redesign release: new navigation, a new visual system, and refinements across every creation flow, with no changes to the data format or existing encryption.

### Highlights

- New minimal, high-contrast interface: tonal surfaces, softer corners, stronger typography, and cleaner spacing.
- **Side drawer** replacing the bottom navigation, with profile, houses, sections, and settings.
- **Horizontal pager** across Pantry, Shopping, Planning, Recipes, and Home, synchronized with the drawer and tabs.
- **Compact headers** with the profile avatar always visible and a downward swipe to open the drawer.
- **Bottom-sheet forms** for all main create/edit flows.
- **Contextual FAB always visible**, with the correct action for each section.
- **Light/dark/AMOLED theme** refined, with high-contrast primary actions.
- **Accent details** on selected chips, header avatar, active house chip, shopping badge, settings selections, and Planning day, while primary actions stay ink/white.
- **Firestore rules v2 restored**: fixed the `PERMISSION_DENIED` error that appeared after signing in with Google again.
- Version **1.1.0** (`versionCode 2`), same package and signature as 1.0.0: installs over the official app without losing data.

### Navigation and shell

- Replaced the bottom navigation with a Material 3 **side drawer**.
- Added the **horizontal pager** with the five main sections.
- Bidirectional synchronization between the selected tab, the drawer, and the pager.
- Horizontal swipe to move between sections.
- Downward swipe on the header to open the drawer.
- Preserved vertical and lateral swipes on product, shopping, meal, and space rows.
- Animated global FAB: it stays visible during swipes and changes action based on the section.
- FAB content now crossfades and resizes smoothly at page settle, with no mid-swipe jumps.
- Contextual FAB actions:
  - Pantry → **Add product**
  - Shopping → **Add product**
  - Planning → **Add meal**
  - Recipes → **Add recipe**
  - Home → **Add space**
- **Gemini** button to the left of the Recipes FAB to open Chef AI.
- Removed the bottom navigation bar and its indicators.
- Removed the duplicate “New recipe” CTA from the drawer: recipe creation stays in the Recipes FAB.

### Drawer

- New header with avatar, name, account details, and quick account access.
- Houses moved into the drawer, with quick selection and active-house indication.
- Tonal section icons: **filled** when active, **outlined** when inactive.
- More expressive M3 tiles: tonal background, low-opacity section color, and softer corners.
- Removed all “New product”, “Add item”, “New meal”, “New recipe”, and “New space” CTAs from the drawer.
- Only the **Settings** gear remains at the bottom, right-aligned.
- Added vertical space below the “Sections” title.
- Profile always reachable even when the drawer is closed.

### Header

- More compact and consistent headers across sections.
- Profile avatar visible on every screen.
- Subtitles can use **two lines** instead of being truncated immediately.
- Uniform height and spacing: every section starts at the same point.
- Internal spacing set to 14 dp for a more consistent visual rhythm.
- Improved title and subtitle readability with revised font weights.
- Compatible with light, dark, and AMOLED themes.

### Design system

- New neutral tonal palette for surfaces, borders, text, and states.
- Tonal surfaces instead of highly saturated filled blocks.
- Softer corners and thinner borders.
- Stronger typography for titles and actions.
- Section icons with filled/outlined variants.
- Primary actions keep the ink/white pair: black in light theme, white in dark theme.
- Accent details on selected chips, header avatar, active house chip, shopping badge, settings selections, and Planning day.
- Sync actions use the active accent in the account sheet and Settings; Sign out is outlined so it no longer competes with Sync.
- Updated chips, filters, theme selector, selected language, and the Gemini FAB.
- Refined status bar and contrast in both modes.
- Pure-black AMOLED mode preserved and verified.
- Motion scheme and FAB animations synchronized with the pager.

### Pantry

- New main screen layout with a compact header and more airy content.
- Search retained in the pantry.
- Removed house chips from the screen: house selection now lives in the drawer.
- “Add product” FAB always available.
- Preserved sorting, filters, product cards, context menu, and long-press actions.
- Preserved row swipes and edit, move, shopping-list, and delete actions.
- Preserved expiry indicators and anti-waste suggestions.
- Preserved space management and reordering.

### Shopping

- New header and list spacing.
- “Add product” FAB consistent with the Pantry.
- Unified FAB label: no more “Add item”.
- Quick-add with frequent-product chips.
- **Long-press a frequent chip** to remove it from suggestions.
- Haptic feedback on long-press.
- “Hold to remove” hint under “Frequently added”.
- Removing a chip does not affect products, the shopping list, or history.
- Preserved checked state, strikethrough, “Completed” section, and move-to-pantry flow.
- Preserved item editing and deletion.
- Empty-state cart icon aligned with the pantry empty-state treatment.

### Planning

- New layout with a compact header and consistent actions.
- “Add meal” FAB always available.
- Preserved breakfast, lunch, and dinner slots.
- Preserved meal move, edit, and delete actions.
- Preserved sending recipes to Planning.
- Preserved Chef AI access from Planning actions.
- Improved visual consistency of cards and buttons.

### Recipes and Chef AI

- **Recipes** section reordered: personal recipes now come first.
- Chef AI is hidden inside the section and opens with the **Gemini** button.
- Removed the internal “Add recipe” button: the section FAB now handles it.
- New “New recipe” form with ingredient management.
- Removed the description field from the recipe creation form.
- Preserved favorites, editing, deletion, sending to Planning, and adding missing ingredients to Shopping.
- Preserved AI generation using available ingredients and anti-waste mode.
- Preserved saving generated recipes.
- Preserved replacing a generated recipe.
- “Generate 3 AI recipes” now uses the active accent color.
- Preserved error messages for quota, billing, and Gemini configuration.
- Gemini FAB now matches the height of the adjacent Add recipe FAB.
- Improved consistency between personal recipes and AI recipes.

### Home

- New Home section layout.
- “Create a new house” button aligned with the FAB style and colored with the active accent.
- Removed the redundant “Sync inventory with members” button: member sync still runs automatically when the house has multiple members.
- Primary color follows the theme: white when the accent is black in dark mode.
- Preserved members, roles, invites, rename, delete, and leave-house actions.
- Preserved inventory synchronization.
- Preserved recovery phrase and key management.
- Preserved Google Drive App Data backup.
- Preserved owner/member controls.

### Forms and bottom sheets

- All main create/edit flows now use **ModalBottomSheet**:
  - product;
  - shopping item;
  - meal;
  - space;
  - recipe;
  - send to Planning;
  - account.
- Removed centered popups for these flows.
- `FormPopup` became the shared bottom-sheet wrapper.
- `FabPopup` delegates to `FormPopup` to avoid duplication.
- Improved keyboard, scroll, and internal padding handling.
- Preserved validation, error messages, and loading states.
- Barcode field kept only in scanning: the manual barcode field was removed from the product form.
- Preserved Open Food Facts lookup after scanning.

### Theme and accessibility

- Light, dark, and system themes.
- Seven accent palettes.
- Pure-black AMOLED.
- Improved contrast on chips, filters, tabs, and selections.
- Login screen title readable in dark theme (explicit `onBackground` color).
- More readable secondary text.
- Consistent icon and avatar sizes.
- Two-line subtitles to avoid truncation.
- Haptic feedback for destructive or removal actions.
- Preserved localization for all new strings.

### Firebase, security, and reliability

- Restored `rules_version = '2';` as the first statement in `firestore.rules`.
- Fixed the `PERMISSION_DENIED: Missing or insufficient permissions` error that appeared after Google logout/login.
- Verified that `houses` queries using `array-contains` work with rules v2.
- Verified that unfiltered queries remain denied.
- Removed the local Firebase CLI configuration from the repository; Firestore rules are deployed from the Firebase console.
- Added a CI check for the first line of `firestore.rules`.
- Regenerated `google-services.json` with both **debug and release** SHA-1 fingerprints for the official package.
- Preserved App Check, Google authentication, E2EE, and existing Firestore rules.
- No changes to document or key formats: 1.0.0 data remains compatible.
- Preserved the guest → Google rules fix.

### Build, CI, and release

- `versionName` updated to **1.1.0**.
- `versionCode` updated to **2**.
- `exportRelease` task updated to produce `app/release/Dispensa-1.1.0.apk`.
- Removed the `.dev` variant from the official project:
  - removed the `dev` build type;
  - removed `app/src/dev`;
  - removed the debug App Check token from the repository;
  - removed `assembleDev` and `.dev` APK references.
- Consolidated CI into a single `android-security.yml` workflow: unit tests, lint, debug build, artifact upload, and OWASP dependency check.
- Tag pushes run the workflow with the name `release: Dispensa <version>`.
- Added the Firestore rules version check.
- Updated version fallbacks to 1.1.0.
- Removed test assets and configurations.

### Cleanup and maintenance

- Removed old APKs and `.bin` files accumulated in `public/`.
- Removed the temporary Firebase download page.
- Removed `Dispensa-1.0.0-dev.apk`, `firepit-log.txt`, `firestore-debug.log`, and local build directories.
- Removed temporary redesign documentation.
- Removed legacy local-only files from the tracked tree: `.env.example`, `.firebaserc`, `firebase.json`, `firestore.test.js`, logos, metadata, and `AGENTS.md`.
- Kept `AGENTS.md` as a local-only development note ignored by Git.
- Updated `.gitignore` to exclude builds, APKs, keystores, `google-services.json`, `local.properties`, and `AGENTS.md`.
- Aligned the repository layout with Simple Proxy: one workflow, no local Firebase CLI config, and no unused root files.
- Restored `settings.gradle.kts` to `rootProject.name = "Dispensa"`.
- Rewrote the README for 1.1.0, without `.dev` instructions.
- Project structure ready for a future commit and push to GitHub.

### Localization

- Updated the new section strings in all supported languages:
  - Italian;
  - English;
  - French;
  - German;
  - Spanish;
  - Russian;
  - Chinese;
  - Japanese;
  - Polish.
- Preserved language selection with flags.
- Preserved immediate language application through the Activity locale.
- Localized space counts: the count now follows the selected language instead of remaining in Italian.
- Localized the guest label, default house and space names, member counts, and owner/member role labels.
- Updated screenshots to the English UI.

### Migration notes

- 1.1.0 uses the same `applicationId` (`com.carlese.dispensa.app`) and signature as 1.0.0.
- Installs over the official version without uninstalling and without losing data.
- No manual migrations: the E2EE format and Firestore documents are unchanged.
- The `.dev` variant is no longer part of the official project; the `.dev` app installed on the phone can be uninstalled.
- To publish the update, upload `Dispensa-1.1.0.apk` as the `v1.1.0` GitHub release asset.

## 1.0.0

- Smart pantry inventory with fridges, pantries, cellars, freezers and custom shelves.
- Expiration tracking with fresh / expiring / expired states and anti-waste suggestions.
- Smart shopping list generated from low stock and expiring items.
- AI Chef recipes powered by Firebase AI (Gemini), with anti-waste mode and missing-ingredient export.
- Shared households with invite codes, members, roles and real-time Firestore sync.
- Barcode scanning with CameraX, ML Kit and Open Food Facts enrichment.
- End-to-end encryption for house content (spaces, items, shopping list and recipes) with AES-256-GCM and per-house keys.
- House name and member display names encrypted; invite code kept for joining.
- Material 3 Expressive UI with light / dark / system theme, seven accent palettes and AMOLED black.
- Dedicated Options screen in the Simple Proxy style: appearance, language, security, support and account.
- Nine languages (Italian, English, French, German, Spanish, Russian, Chinese, Japanese, Polish) with flag selection.
- Support section with Ko-fi donation, GitHub bug report and update checks.
- In-app update checker: GitHub releases, APK download to Downloads, installer integration and automatic checks.
- Product expiry date picker (date only, no quick chips).
- Smart product icons: emoji chosen automatically from the product name and category.
- Product actions menu on long-press: edit, add to shopping list, move to another space, delete with confirmation.
- Editable, deletable shopping items (name, quantity and unit).
- Add, rename, change icon and delete storage spaces, moving their products to another space when needed.
- Guest access without a Google account via Firebase Anonymous Authentication.
- Enlarged Material 3 Expressive bottom-bar icons and a pure white light theme.
- Signing out keeps you inside the app by switching to a guest session.
- Pantry sorting by name, expiration date or quantity.
- Context menus (long-press or ⋮) for storage spaces and shopping items.
- Google Keep style shopping list: checked items turn gray and move to a "Completed" section.
- Invite flow: owner shares a code, invited users join from "Join a shared house" with paste support.
- Member management with rename, leave and remove-member actions.
- Expanded smart product icons (fruits, vegetables, etc.) with whole-word matching.
- Larger Material 3 Expressive bottom navigation icons.
- Pantry sorting by name, expiration or quantity via a dropdown.
- Fixed shopping-list check/strikethrough desync and added a "Completed" section.
- Options icons without background, matching Simple Proxy.
- Compact right-aligned pantry sort dropdown with localized labels.
- Language switching now applies immediately via the activity locale (nav labels and screen titles localized).
- House rename and delete via a context menu (owner only).
- Removed the version footer from Options.
- Bug report dialog identical to Simple Proxy (QR code, prefilled GitHub issue, copy diagnostics).
- Localized navigation, auth screen, settings, sort and the main screen labels in all nine languages.
- "Sign out" keeps the user inside the app (falls back to the current session if guest sign-in is unavailable).
- Compact sort control and AMOLED row; search box next to the sort selector.
- Bigger FAB clearance and slightly smaller pantry cards.
- Mockup: "My home" now contains members; join input/button aligned; search box replaces the top-right icon.
- Reverted "Sign out" to a full sign-out back to the login screen.
- Expiry alerts: global switch + days selector in Options, notification permission handling, daily WorkManager check, and per-product custom alert days from the context menu.
- Update dialog now matches Simple Proxy 1:1 (save APK via the delete-after flag, install-now, deleted state; removed the separate "download only" button).
- Registered the production SHA-1 (`10:9F:D2:97:76:C7:B0:20:70:68:08:09:9F:93:BB:40:00:06:2E:27`) in Firebase and created the upload keystore.
- Mockup aligned with the app: update card with save-APK/delete-after options, bug QR dialog, member context menus, fixed shopping check state.
- Google Sign-In on the Firebase Spark plan, Firestore default database and security rules.
- Interactive HTML mockup (later removed during the 1.1.0 cleanup).
