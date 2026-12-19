<div align="center">

# WriteOn: Simple Notepad ✅
A clean, intuitive note-taking app with *Material You* design — open source and privacy-respecting.

[GitHub Releases](https://github.com/Brandontake/Writeon/releases)
&nbsp;
[F-Droid](https://f-droid.org/en/packages/com.ezpnix.writeon/)
</div>

---

## ✨ About

WriteOn is an offline-first notepad for Android. Notes, tags and attachments live in a local Room
database — there is no account, no sync service and no analytics. The interface follows Material 3
and picks up the wallpaper colours, with optional AMOLED and "extreme AMOLED" themes
for people who want a true black background.

It is a small app by design, with no foreground services and only the permissions its features need.

---

## 👋 Features

**Writing**
- Markdown editing with an expanded 5-item-per-page formatting toolbar (headings `##`, hyperlinks `[](url)`, horizontal dividers `---`, quotes `>`, code blocks, checkboxes, bullet/ordered lists, bold / italic / underline / strikethrough / highlight / inline code, tables, indentation, escaping of Markdown characters, images, mic recording and timestamps). A style wraps the selected text, or lands at the caret when nothing is selected, and the toolbar docks under the note so it never covers what you are writing
- Underline `_text_`, real tables (`| a | b |`, with a header row), four-space indentation and `\`-escaping for the characters that would otherwise become markup; `##` renders a small heading while `#` and `###` render larger, so one note can carry a title above its sections
- Note attachments stored as ordinary Markdown links (`![](attachment://…)` for images, `[Recording name](attachment://…)` for audio), audio recording & in-app playback with a draggable seek bar, 0.5×–2× speed control, per-recording renaming and save-to-folder export, plus automatic cleanup of a note's attachments when it is deleted
- **Live attachment preview (experimental).** A line that is only an image or recording link can render as the same block the reader draws while the body stays plain Markdown; edit the source line, delete a block, rename a recording, or open an image full screen. Switch it off in Settings → Behaviour; the classic editor stays one switch away
- Keyboard-aware editor scrolling keeps the caret visible when the keyboard opens, and preview text can be selected and scrolled without losing its selection handles
- Dynamic theming support across notes and flashcards, customizable font size and persistent custom local font import (.ttf/.otf), grid or column layout, minimalistic mode, adjustable corner radius
- Diverse sorting dimensions (Creation Time, Last Modified Time, Title) with dedicated Ascending/Descending controls
- Note details dialog with Last Modified Time tracking and Word/Character stats
- Launcher App Shortcut for quick note creation
- UI available in English, 简体中文 and 日本語 — switchable inside the app or through the system per-app language picker

**Privacy**
- App lock with biometric authentication, PIN (PBKDF2-HMAC-SHA256, 600 000 iterations) or pattern, a 5-attempt lockout and screen protection
- Note titles and bodies are encrypted with an Android Keystore AES-256-GCM key before they reach the database
- The optional password-protected note vault uses its own encryption and can still read notes written by earlier builds
- Home-screen widgets honour the app lock — with a lock configured they show a placeholder instead of note text

**Extras**
- Adaptive Material 3 & HyperOS home-screen widgets (free-form resizing with 24dp rounded corners, vertically centred note text, quick add + note preview), built-in calendar, calculator, scratchpad and dynamic-themed flashcards
- Share text or images into the app from any other app's share sheet; each share opens a new note, and shared images are copied in as attachments
- Save a note as a WebP card that uses the app's Material 3 surfaces and the font size from
  Settings — the whole note goes into one tall picture instead of numbered pages — export to
  TXT/Markdown, and local backup / restore (password-encrypted by default, and always encrypted
  when the library holds Vault notes). WebDAV uploads check the server's copy before replacing it,
  so a backup written by another device is never silently overwritten: an unreadable or
  unvalidated remote is refused instead of guessed at, the newer upload is kept beside it under its
  own name, and the cloud screen shows where that copy went
- Trash search, a note count beside every drawer item and tag, an **Untagged** filter plus long-press multi-select tag deletion that only removes tags (never notes), ten-second undo after a save, and a note you empty is moved to the trash instead of lingering as a blank row
- One menu per recording in the editor: save to folder, rename, edit the Markdown line and delete the attachment all live in the same overflow instead of behind two competing buttons; the editor-behaviour switches (Markdown, LaTeX, live attachment preview, show-only title) live in Tools as one grouped card block
- Layout that scales from phone to tablet: the home grid adds columns with the available width, the editor caps its text column at a readable width and opens the split preview on any tablet at least 720 dp wide, and settings stay at a centred 840 dp maximum with a two-column card grid on wide screens
- Audit-hardened privacy and accessibility: enabling or engaging the app lock immediately redacts widgets and drops pinned notifications, an unlocked Vault re-locks after the background grace period even when no app lock is set, the pattern grid and PIN indicators have screen-reader actions, and the quick-action button works with TalkBack and hardware keyboards


---

## 🔒 Privacy & permissions

- **Permissions are requested only when they are needed.** Nothing is asked at launch. The microphone permission is requested the first time a recording is inserted into a note, and the notification permission only when a note is pinned to the shade; both are optional and the feature degrades instead of crashing when they are denied. No storage or location permissions are requested. WorkManager uses `ACCESS_NETWORK_STATE` without a runtime prompt.
- **Everything stays on the device.** Note data lives in a local database; the optional cloud backup is a user-configured WebDAV target and nothing is uploaded anywhere by default.
- **Encrypted at rest.** Ordinary note titles and bodies are sealed with a per-device Keystore key. The note id, pin flag, timestamps and tags stay readable so that ordering, pinning and the tag filter keep working without extra queries — which also means **a database file copied off the device without "Export backup" cannot be read back**.
- **Database backups are encrypted by default**, and a library that holds Vault notes always forces a password: the archive contains a portable database, the attachment tree and the Vault salt, so a plaintext copy would expose content the app otherwise keeps sealed.
- **Backups are replaced atomically.** A restore stages the new database next to the live one, verifies its SQLite header, renames it into place and keeps the previous file as `.bak`. An interrupted or corrupt restore leaves the existing notes intact instead of deleting them.
- **Archive entries cannot escape the target directory.** Backup archives are extracted through a canonical-path check, so an entry named `../../databases/note-list.db` is rejected rather than written.
- **Locked means locked.** With an app lock configured, the home-screen widgets render a "open the app to view this note" placeholder instead of note text, and pinned-note notifications are marked private; enabling a lock also refreshes already-rendered widgets and notifications. An unlocked Vault re-locks after the background grace period even when no app lock is configured.
- **Permanent deletion asks first.** Removing notes from the recycle bin — in bulk or via long-press — is confirmed in a dialog.

---

## 🔋 Battery and memory

The app is deliberately quiet when it is not on screen. A full audit of the v1.10 sources turned up four things that broke that rule, and all of them are fixed:

- **Audio playback** used to repaint the player card ten times a second and kept a main-looper ticker alive even after a stream failed to open. The ticker now runs at 4 Hz, stops on error or completion, and releases the codec instead of holding it. Playback still requires the app to stay open — there is no background media service, so nothing keeps the device awake once you leave.
- **Recording** released the microphone on every exit path. An exception thrown by `MediaRecorder.stop()` — which is what happens when a recording is too short — used to skip `release()`, leaving the mic open and the privacy indicator lit until the process died.
- **The recorder dialog** drove an endless pulse animation while it was idle, so the screen was repainted every frame for as long as it was open.
- **Desktop widgets** declare no `updatePeriodMillis`, so the launcher never wakes the app on a timer; widgets refresh when the note data changes.

Memory is bounded rather than proportional to the note: exporting a note to a picture is clamped to an 8 MP budget (about 32 MB) and every intermediate bitmap is recycled, so the user with the longest note no longer runs out of heap. Recording is 64 kbps mono — roughly 7 MB per hour of audio.

---

## 📥 Download

- **GitHub Releases:** <https://github.com/Brandontake/Writeon/releases>
- **F-Droid:** <https://f-droid.org/en/packages/com.ezpnix.writeon/>

Both APK variants have minification and resource shrinking enabled.

---

## 🧱 Build from source

**Requirements:** JDK 21, an Android SDK with the API 37.2 platform and build-tools 36.0.0, and the
Gradle wrapper that ships in this repository (Gradle 9.9.2, AGP 9.5.2, built-in Kotlin 2.3.21).

```bash
./gradlew assembleDebug      # debug APK  (R8 + resource shrinking, debug keystore)
./gradlew assembleRelease    # release APK (upload keystore when keystore.properties exists)
```

To build an Android App Bundle, use `./gradlew bundleRelease`.

Release signing is required for a real release: create `keystore.properties` in the repository root
with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. A release build without that file
**fails** instead of silently producing a debug-signed APK; pass `-PallowDebugSigning=true` only for a
deliberately local artifact (its `versionName` gets a `-debugsigned` suffix). The published release is
signed with the project's upload key (`CN=Brandontake, OU=WriteOn, O=WriteOn`).

Two things to get right when you create that file:

- **Write it without a BOM.** Windows PowerShell 5.1's `Set-Content -Encoding UTF8` emits a BOM, which
  `Properties.load()` folds into the first key name, so `storeFile` comes back `null` and the build dies
  with `path may not be null or empty string. path='null'`. Use `-Encoding ascii`, or write it from an
  editor that saves UTF-8 without a BOM.
- **`storeFile` is relative to the repository root**, not to `app/`, because `app/build.gradle.kts`
  resolves it with `rootProject.file(...)`. For a keystore at the repo root, use `writeon-upload.jks`,
  not `../writeon-upload.jks`.

Both `*.jks` and `keystore.properties` are gitignored — keep them that way, and back the keystore up
somewhere safe. Without it you cannot publish an update that replaces a shipped build.

### Toolchain notes

- `compileSdk` is **37.2 (Android 17)**, `targetSdk` **36 (Android 16)**, `minSdk` **33 (Android 13)**
  as of v2.1. The compile SDK is only 37.2 because the current Compose BOM requires at least 37.1;
  target 36 keeps the 2.1 runtime-behaviour contract unchanged.
- Toolchain: **Gradle 9.9.2**, **AGP 9.5.2** with built-in Kotlin **2.3.21** (the standalone
  `org.jetbrains.kotlin.android` plugin is no longer applied), **KSP 2.3.14**, **Compose BOM
  2026.11.01** (Compose 1.13, Material 3 1.5), **Room 2.7.2**, **Hilt 2.60.1** and the stable
  **biometric 1.1.0**. `android.suppressUnsupportedCompileSdk` is gone.
- Room 2.8.x is not used yet: its new `MigrationTestHelper` SQLite driver rejects the absolute
  database path that the migration tests use. Room 2.7.2 is the upgrade target until that harness is
  migrated; the rest of Room (Flow, KSP2, schema export) is on the new major line.
- At `minSdk >= 28`, AGP's `packaging.dex.useLegacyPackaging` default becomes `false`, so the 2.1 APK
  stores dex uncompressed.
- Kotlin is compiled by AGP's built-in Kotlin support with the Compose compiler plugin; KSP still
  drives Room and Hilt.

### What keeps the APK small

- R8 code shrinking/optimisation **and** resource shrinking are enabled for **both** build types; the
  unused icons of `material-icons-extended`, unused AndroidX classes and unreferenced resources are
  all removed (icons and library classes are only kept when a source file actually uses them).
- The resource configuration list limits the app to the `en`, `zh` and `ja` translations that exist, so
  no library locale resources are packaged.
- No Material 2 dependency, no unused libraries, and lossless WebP artwork for the widget previews.
- No foreground services, no extra permissions and no native libraries beyond two tiny `.so` files
  shipped by AndroidX.

### Android 16 behaviour changes

Edge-to-edge is enforced and `windowOptOutEdgeToEdgeEnforcement` is ignored (the app never declared
it and already draws edge-to-edge with explicit insets). Predictive back is enabled for `targetSdk`
36: the app declares `android:enableOnBackInvokedCallback="true"` and offers a Predictive Back
toggle in **Settings → Colors & styles** that scales/fades the UI during the gesture. Native
libraries must be 16 KB page aligned.

Background work: the JobScheduler quota optimisations can delay or stop background jobs, and
`JobInfo#setImportantWhileForeground` is ignored from Android 16 (its getter returns `false`).
Automatic backups are periodic WorkManager work, so this changes *when* they run, not whether the
feature works.

---

## 🧩 Tech stack

Kotlin · Jetpack Compose (Material 3) · Navigation Compose · Hilt · Room · DataStore Preferences ·
Coil · Glance widgets · WorkManager · AndroidX Biometric · Security-Crypto · Tink + OkHttp (cloud
backup) · core-splashscreen.

---

## 📝 Changelog

See GitHub Releases for historical changes and release assets.

---

## 💬 Contact

- *Fork maintainer:* [@Brandontake](https://github.com/Brandontake) — <https://github.com/Brandontake/Writeon>
- *Upstream author:* [@3zpnix](https://github.com/3zpnix) — <https://github.com/3zpnix/WriteOn> — 3zpnix@proton.me
- *Upstream Twitter:* [@3zpnix](https://twitter.com/3zpnix)

---

## 🙋 Credits & Fork Notice

WriteOn was created by [@3zpnix](https://github.com/3zpnix) — an electronic engineering university student who makes small open-source apps and games. **This build is maintained by [@Brandontake](https://github.com/Brandontake)**: it is the personal project of a vibecoding beginner who forked the app, adjusted it and improved it purely for their own needs. Upstream authorship is credited in full, here and in the app's About screen.

---

## 🙏 Credits & Third-Party Code

WriteOn is built on top of other open-source projects. This section records exactly which parts of them are used.

### App lock (biometric / PIN / pattern)
- **[AndroidX Biometric](https://developer.android.com/jetpack/androidx/releases/biometric)** (`androidx.biometric:biometric:1.1.0`) — `BiometricPrompt` and `BiometricManager` provide the fingerprint / face prompt and the availability check.
- **[AndroidX Security-Crypto](https://developer.android.com/jetpack/androidx/releases/security)** (`androidx.security:security-crypto:1.1.0`) — `EncryptedSharedPreferences` + `MasterKey` (AES-256-GCM backed by the Android Keystore) store the PIN / pattern material, so no credential is ever written in plain text.
- The lock UI and its logic (`LockManager`, `LockGate`, `LockScreen`, `LockSetupScreen`, `PinKeypad`, `PatternGrid`) are written for WriteOn: PBKDF2-HMAC-SHA256 with 600 000 iterations (the current OWASP MASTG floor for this KDF) and a 16-byte random salt, constant-time comparison, a 5-attempt / 30-second lockout and a 20-second re-lock grace period. No third-party lock-screen implementation was copied.

### Encrypted notes
- **Android Keystore** `AES-256-GCM` (`javax.crypto`) seals the title and body of a note with a per-device key before Room writes it to disk. Notes in the vault keep their own password-based ciphertext instead, and are stored untouched.
- **[AndroidX Room](https://developer.android.com/jetpack/androidx/releases/room)** — the generated DAO is wrapped rather than the schema being changed, so the database version, the migrations and all existing queries stay as they are.
- **Save as image** uses Jetpack Compose's `GraphicsLayer` capture (`rememberGraphicsLayer` → `toImageBitmap`) plus `MediaStore`, and reuses WriteOn's own Markdown renderer.

### Backups
- A backup is produced by reading the notes back through the decrypting DAO and writing them into a throwaway database, so a restored archive stays readable on any device, not just the one that created it. The optional backup password now uses PBKDF2-HMAC-SHA256 (120,000 iterations) with AES-256-GCM; archives written by 2.0.2 (PBKDF2 at 65,536 with AES-CBC) are still readable.
- Restoring an archive goes through `core/util/DatabaseRestore.kt`: archive members are resolved against the destination directory with a canonical-path check (rejecting `..` escapes), capped at 64 MiB per member, and the new database is staged, header-verified (`SQLite format 3`), renamed into place and the previous file kept as `.bak`. A failed rename puts the old database back.

### Predictive back
- The predictive-back preview itself (`PredictiveBackHost`) is written for WriteOn on top of `androidx.activity.compose.PredictiveBackHandler`, deliberately composed after the navigation host so its callback wins the `OnBackPressedDispatcher` and the toggle can hand plain back behaviour back when switched off.

### Security notes
- Note titles and bodies are encrypted at rest. The note id, the pin flag, timestamps and tags stay in plain text so that ordering, pinning and the tag filter keep working without extra queries.
- The Keystore key never leaves the device, so **an encrypted database file copied off a device without using "Export backup" cannot be read back.**
- Vault notes use password-based encryption separately from the device-bound Keystore. Older stored formats remain readable.

---

## ⚠️ License
    WriteOn: Simple Notepad

    Copyright (C)2024 3zpnix
    Modifications Copyright (C)2026 Brandontake
    
    This software is free to use, modify, and redistribute under 
    the terms of the GNU General Public License, as published by the 
    Free Software Foundation. You may choose to use either version 3 of the License 
    or, at your option, any later version. The software is provided with the hope 
    that it will be useful, but it comes as is with no warranties, including 
    implied warranties of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. 
    For more details, please refer to the GNU General Public License.

    The above copyright notice, this permission notice, and the license must be included in all copies or substantial portions of the software.

    You can find a copy of the GNU General Public License v3 [here](https://www.gnu.org/licenses/)</p>
