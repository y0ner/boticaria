<div align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="120" alt="Boticaria icon">
  <h2>Boticaria</h2>
  <h4>Your neighborhood delivery drugstore demo for Android</h4>

  <p>
    <a href="https://github.com/y0ner/boticaria/releases/latest/download/boticaria-v1.0.0.apk">
      <img src="https://img.shields.io/badge/Download_APK-D32F3A?style=for-the-badge&logo=android&logoColor=white" alt="Download APK">
    </a>
  </p>

  <p>
    <a href="https://github.com/y0ner/boticaria/releases/latest"><img src="https://img.shields.io/github/v/release/y0ner/boticaria?color=D32F3A" alt="Release"></a>
    <a href="LICENSE"><img src="https://img.shields.io/github/license/y0ner/boticaria" alt="License: MIT"></a>
    <img src="https://img.shields.io/badge/Android-7.0%2B_(API_24)-3DDC84" alt="Android 7.0+ (API 24)">
    <img src="https://img.shields.io/badge/Java-11-ED8B00" alt="Java 11">
    <img src="https://img.shields.io/badge/Mode-Offline-166B42" alt="Offline">
    <img src="https://img.shields.io/badge/Privacy-No_tracking-166B42" alt="No tracking">
  </p>

  <p>English &bull; <a href="README.es.md">Español</a></p>

  <p>
    <a href="#screenshots">Screenshots</a> &bull;
    <a href="#description">Description</a> &bull;
    <a href="#features">Features</a> &bull;
    <a href="#download--installation">Download</a> &bull;
    <a href="#privacy">Privacy</a> &bull;
    <a href="#self-hosting">Self-hosting</a> &bull;
    <a href="#architecture">Architecture</a> &bull;
    <a href="#building-from-source">Building</a> &bull;
    <a href="#contributing">Contributing</a> &bull;
    <a href="#license">License</a>
  </p>

  <p>
    <a href="https://boticaria-app.vercel.app">Website</a> &bull;
    <a href="https://github.com/y0ner/boticaria/releases">Releases</a> &bull;
    <a href="CHANGELOG.md">Changelog</a>
  </p>
</div>

Current version: **1.0.0** — [release notes](CHANGELOG.md)

## Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" width="720" alt="Boticaria feature graphic">
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="Catalog screen in light theme">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="Product detail screen">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200" alt="Cart screen with coupon and prescription">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="200" alt="Live order tracking screen">
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="200" alt="Prescriptions screen">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="200" alt="Profile and settings screen">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" width="200" alt="Sign in screen with demo account">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" width="200" alt="Catalog screen in dark theme">
</p>

<details>
<summary>More dark mode screenshots</summary>
<p align="center">
  <img src="docs/screenshots/carrito-oscuro.png" width="200" alt="Cart screen in dark theme">
  <img src="docs/screenshots/pedidos-oscuro.png" width="200" alt="Orders screen in dark theme">
</p>
</details>

## Description

**Boticaria** is an open-source Android application simulating a neighborhood delivery drugstore. Everything runs locally on your phone with SQLite (Room): there is no backend server, no cloud accounts, and no network communication.

> **Demonstration app:** Orders are never sent to any real drugstore or pharmacy, and active order status progresses automatically based on elapsed local time. All product listings, delivery drivers, and descriptions are generic and fictional, and never provide medical or dosage advice.

## Features

| Area | What it does |
| :--- | :--- |
| **Sign in & demo** | One-tap sign-in with the demo account (`ana@demo.boticaria` / `demo1234`) or local account registration, per-field error validation (keeping the password visibility toggle accessible), and form state preserved across rotation. |
| **Catalog** | 17 generic sample products across 4 categories (Medicines, Personal care, Wellness, Baby), accent-insensitive search by name or active ingredient, category filter chips, "Rx" badge on prescription items, and a detail screen with quantity selector. |
| **Cart & checkout** | Promo coupons `BOTICARIA10` (10%), `SALUD20` (20%), `BIENVENIDA15` (15%), and `AHORRO5` (5%); `$ 5.000` delivery fee (free from 3 units); choice of 4 sample drivers with avatar, rating, and vehicle (motorcycle or bicycle); cash or card terminal payment on delivery (never asks for card details); editable delivery address. |
| **Prescription rule** | Whenever the cart includes a product marked as prescription-required, checkout requires choosing an available prescription before placing the order. |
| **Prescriptions** | Capture photos with the camera (`TakePicture` + private `FileProvider`) or pick via the Android Photo Picker without dangerous permissions; downscaled to 1600 px max side (JPEG 85), auto-oriented by EXIF, and stored solely in app-private storage; explicit consent dialog (Law 1581 of 2012); states: Available, Attached to order #N, and Used. |
| **Orders** | Active order advances automatically over time: Received (0–2 min) → Prepared (2–5 min) → On the way (5–15 min) → Delivered (15+ min), with estimated minutes remaining, driver info, and a dial button (`ACTION_DIAL`, no call permission); full order history with itemized breakdown, payment, address, driver, and prescription. |
| **Profile & theme** | Edit full name, phone, and delivery address; switch theme between Automatic, Light, and Dark; view "About Boticaria"; sign out with confirmation (clears the current cart). |
| **Languages & accessibility** | Automatic English and Spanish UI based on device language; minimum 48 dp touch targets, semantic accessibility headings, live regions for dynamic totals and stages, and TalkBack descriptions. |

## Download & installation

1. Download the latest APK (`boticaria-v1.0.0.apk`, **1.9 MB** / 2,032,694 bytes) from [GitHub Releases](https://github.com/y0ner/boticaria/releases/latest) or the direct link below:
   - [boticaria-v1.0.0.apk](https://github.com/y0ner/boticaria/releases/latest/download/boticaria-v1.0.0.apk)
2. Requires **Android 7.0 or higher** (`minSdk` 24, `targetSdk` 36). A single universal APK works across all CPU architectures because the app contains no native C/C++ code.
3. Install the APK on your device (enable installing from unknown sources for your browser or file manager if prompted).
4. Open Boticaria and tap **Sign in with demo account** (or enter `ana@demo.boticaria` / `demo1234`), or create a local account.

### APK signing certificate

Official release APKs are signed with `CN=Boticaria, OU=y0ner, C=CO`. You can verify the downloaded APK with `apksigner` from the Android SDK Build-Tools:

```bash
apksigner verify --print-certs boticaria-v1.0.0.apk
```

Expected SHA-256 certificate digest:

```text
8D:C8:4E:CC:F3:E5:47:0F:2D:F9:C0:E5:A1:90:8C:E5:2D:77:CB:15:11:66:DA:3F:E2:35:EA:B0:48:63:EC:51
```

## Privacy

Boticaria is designed so that all data stays strictly on your device:

- **No network access:** The manifest does not declare `INTERNET`, and the app includes no network libraries, analytics, crash reporters, or ads.
- **Zero dangerous permissions:** It never requests `CAMERA`, `READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE`, or `CALL_PHONE`. Gallery selection uses the Android Photo Picker, camera capture uses `ACTION_IMAGE_CAPTURE` with a private `FileProvider` (`${applicationId}.archivos`, scoped to `cacheDir/camara/`) plus a `<queries>` check for `IMAGE_CAPTURE`, and calling a driver uses `ACTION_DIAL` to open the system dialer.
- **Explicit consent and private files:** Prescription photos are copied into app-private storage (`filesDir/recetas/`) only after you accept the usage consent notice (Colombian Law 1581 of 2012).
- **Backups and transfers disabled:** `android:allowBackup="false"` disables cloud backups on Android 7–11, and `data_extraction_rules.xml` excludes `root`, `file`, `database`, `sharedpref`, and `external` from both `<cloud-backup>` and `<device-transfer>` on Android 12+.
- **Password hashing:** Local account passwords are never stored in plaintext or `SharedPreferences`. They are hashed using **PBKDF2-HMAC-SHA256** (`javax.crypto.Mac`) with a 16-byte random `SecureRandom` salt and **120,000 iterations** in the format `pbkdf2-sha256$<iterations>$<salt>$<hash>`, verified in constant time with `MessageDigest.isEqual`.
- **No card details:** Checkout only simulates cash or card terminal payment upon delivery.

## Self-hosting

There is no backend server to deploy or maintain. If you want to customize and distribute your own build:

1. **Fork the repository** and edit the sample catalog, drivers, and demo account in [`SeedData.java`](app/src/main/java/dev/yoner/boticaria/data/local/SeedData.java) (and coupon codes in [`Coupons.java`](app/src/main/java/dev/yoner/boticaria/domain/Coupons.java)).
2. **Generate your own signing keystore**:
   ```bash
   keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias boticaria
   ```
3. **Configure `key.properties`** at the repository root (already git-ignored):
   ```properties
   storeFile=/home/you/keys/release.jks
   storePassword=your-store-password
   keyAlias=boticaria
   keyPassword=your-key-password
   ```
   Use an absolute path to the keystore and keep it out of the repository.
4. **Build the signed release APK**:
   ```bash
   ./gradlew assembleRelease
   ```
5. **Deploy your own website (optional):** The `website/` directory contains static HTML and can be published directly to Vercel, Netlify, or GitHub Pages.

## Architecture

Boticaria follows **MVVM** with unidirectional dependencies (`ui` → `data` → `domain`) and a single local source of truth:

```text
AuthActivity / MainActivity (5 tabs + ProductDetailFragment)
        │  observes LiveData<State> & LiveData<Event>
        ▼
  Screen ViewModels  (one per screen; CartViewModel scoped to MainActivity)
        │
        ├──▶ CartStore (in-memory shopping cart, main thread)
        └──▶ BoticariaRepository (single gateway to local persistence)
                  ├──▶ io executor: Room DAOs (SQLite), PasswordHasher, PrescriptionImages
                  ├──▶ main executor: delivers Callback<T> results to UI
                  └──▶ domain/ (pure Java: Money, Coupons, TextMatcher, CartCalculator,
                                OrderStatusSimulator, PrescriptionState)
```

| Package | Responsibility |
| :--- | :--- |
| `dev.yoner.boticaria` | `BoticariaApp` (lazy shared singletons and theme init) and `MainActivity` (bottom navigation, edge-to-edge, `MainNavigator`). |
| `dev.yoner.boticaria.domain` | Pure Java business rules (no `android.*` dependencies): `Money`, `Coupons`, `TextMatcher`, `CartLine`, `CartSummary`, `CartCalculator`, `OrderStage`, `OrderStatusSimulator`, `PrescriptionState`. |
| `dev.yoner.boticaria.data.model` | Room entities: `User`, `Product`, `DeliveryDriver`, `Prescription`, `Order`, `OrderItem`. |
| `dev.yoner.boticaria.data.local` | `BoticariaDatabase` (Room SQLite, exported schema in `app/schemas/`), DAOs, and `SeedData`. |
| `dev.yoner.boticaria.data.security` | `PasswordHasher` (PBKDF2-HMAC-SHA256 over `Mac`). |
| `dev.yoner.boticaria.data.session` | `SessionStore` (`SharedPreferences` holding active user ID). |
| `dev.yoner.boticaria.data.prefs` | `ThemePrefs` (`MODE_SYSTEM`, `MODE_LIGHT`, `MODE_DARK`). |
| `dev.yoner.boticaria.data.cart` | `CartStore` (`LiveData`-backed in-memory cart shared across tabs). |
| `dev.yoner.boticaria.data.images` | `PrescriptionImages` (camera `FileProvider` URIs, EXIF orientation, 1600 px JPEG downscaling, private file deletion). |
| `dev.yoner.boticaria.data.repository` | `BoticariaRepository`, `Callback<T>`, and `OrderRequest`. |
| `dev.yoner.boticaria.ui.*` | Screen packages (`auth`, `catalog`, `cart`, `prescription`, `orders`, `profile`, `common`) with Fragments/Activities, ViewModels, and `ListAdapter`s. |

## Tech stack

| Component | Version / Details |
| :--- | :--- |
| Language | Java 11 (compile with JDK 17+; CI uses JDK 21) |
| Android SDK | `minSdk` 24 (Android 7.0) · `compileSdk` 36 · `targetSdk` 36 |
| Build system | Android Gradle Plugin `9.0.1` · Gradle `9.1.0` |
| UI & layout | Material Components `1.14.0` · AppCompat `1.7.1` · Activity `1.13.0` · ConstraintLayout `2.2.1` · ViewBinding |
| Architecture & media | Room `2.6.1` · Lifecycle `2.8.2` (`ViewModel` + `LiveData`) · ExifInterface `1.4.2` |
| Release optimization | R8 code shrinking & resource shrinking (`keep.xml` protects dynamic drawables) |
| Testing & QA | JUnit `4.13.2` · Robolectric `4.18.1` · AndroidX Test Core `1.7.0` · Arch Core Testing `2.2.0` · Room Testing `2.6.1` (172 unit tests; `lintDebug` with 0 warnings) |

## Building from source

**Prerequisites:** JDK 17 or newer (CI uses JDK 21) and Android SDK 36.

```bash
git clone https://github.com/y0ner/boticaria.git
cd boticaria

# Build debug APK
./gradlew assembleDebug

# Run all 172 unit tests and Android lint
./gradlew testDebugUnitTest lintDebug

# Build release APK (signs with debug key if key.properties is absent)
./gradlew assembleRelease
```

To produce a release-signed APK, add `key.properties` in the repository root with `storeFile`, `storePassword`, `keyAlias`, and `keyPassword`.

## How it was built

Boticaria was developed using a chief-and-worker multi-agent workflow:

- A chief agent (Claude Code) authored the visual design specification ([`docs/diseno.md`](docs/diseno.md)), architectural contracts ([`docs/arquitectura.md`](docs/arquitectura.md)), and task briefs ([`docs/agentes/briefs/`](docs/agentes/briefs/)).
- Gemini worker agents implemented each task on an isolated git branch and worktree across waves (persistence & domain → UI screens → release optimization, accessibility, and theme polish).
- The chief agent reviewed, compiled and tested every task and merged each one through its own pull request into `dev`; the integrated app and the signed release APK were tested on a physical Xiaomi phone (Android 16) before publishing.

## Contributing

Contributions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request so your changes align with the branching model (`dev` → `main`), static verification (`tool/verificar.sh`), design tokens, bilingual EN/ES string parity, and accessibility requirements.

## Third-party

- **AndroidX libraries** (AppCompat, Activity, ConstraintLayout, Lifecycle, ExifInterface, Room) and **Material Components for Android** — licensed under the Apache License 2.0.
- **Website typography:** [Bricolage Grotesque](https://github.com/ateliertriay/bricolage) used in `website/` — licensed under the SIL Open Font License 1.1.

## License

Boticaria is open-source software licensed under the **MIT License** — © 2026 Yoner Isaza. See [`LICENSE`](LICENSE) for details.
