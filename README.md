# ShelfKeep

**ShelfKeep** is an Android inventory and expiry-tracking app built with Kotlin, Jetpack Compose, Material Design 3, Room, CameraX, and ML Kit. It supports **English** and **Tamil**, light and dark mode, larger text scaling, and tailored workflows for **Shop**, **Pharmacy**, **Restaurant**, and **Home** users.

> **Important:** Right now, ShelfKeep runs in **local Demo mode** using on-device storage (Room) and a test OTP login (`123456`). No API keys, passwords, or cloud accounts are required to open, run, or build the app.

---

## Requirements

- **Android Studio** (Meerkat / Ladybug or newer recommended)
- **JDK 17+** (bundled with Android Studio; app bytecode targets Java 11)
- **Android SDK 37** (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`)
- An **Android phone** (Android 7.0 / API 24 or newer) or an Android Studio emulator
- Project uses **AGP 9.1.1**, **Kotlin 2.4.21**, **KSP 2.3.14**, and **Compose BOM 2026.06.01**

---

## 1. Open and Run in Android Studio

1. Unzip/download this project folder.
2. Open **Android Studio** → **Open** → select the project root folder (the folder containing `settings.gradle.kts`).
3. Wait for **Gradle Sync** to finish.
   - If Android Studio asks to install SDK 37, accept the prompt in **Settings → Languages & Frameworks → Android SDK**.
   - You may see a Gradle warning about a missing `google-services.json` file. That is expected and safe to ignore while running in Demo mode.
4. Choose a target device (an Android phone connected via USB with USB Debugging enabled, or an emulator).
5. Click **Run (`▶`)** to install and launch ShelfKeep.
6. On first launch:
   - Choose your language (**English** or **தமிழ்**).
   - Choose your use type (**Shop**, **Pharmacy**, **Restaurant**, or **Home**).
   - Sign in using any valid 10-digit phone number and the demo OTP code **`123456`**.

---

## 2. Configure Supabase URL and Publishable Key

This project already includes the **Secrets Gradle Plugin** configured to read from a root `.env` file (with `buildConfig = true` in `app/build.gradle.kts`).

When you are ready to connect a real Supabase backend:

1. Copy `.env.example` to a new file named **`.env`** in the **project root** (next to `settings.gradle.kts`).
   - `.env` is already listed in `.gitignore` so it will not be committed to Git.
2. Add your Supabase project values in `.env`:
   ```env
   SUPABASE_URL=https://your-project-id.supabase.co
   SUPABASE_PUBLISHABLE_KEY=sb_publishable_your_key_here
   ```
   - Find these in your **Supabase Dashboard → Project Settings → API**.
   - Do **not** put these keys in `local.properties` or hardcode them inside Kotlin files.
   - **Never** add a `service_role` key, secret key, or database password to `.env`, Kotlin code, XML, or any file shipped inside the Android app.
3. Run **Gradle Sync** in Android Studio so `BuildConfig.SUPABASE_URL` and `BuildConfig.SUPABASE_PUBLISHABLE_KEY` are generated automatically when the app code reads them.
4. *(Backend setup)* A starter PostgreSQL schema is provided at `supabase/schema.sql`. Run it in **Supabase Dashboard → SQL Editor** and enable Phone Auth if you wire up real OTP login.
   - **Note:** `supabase/schema.sql` is the Stage 1 starter schema and is **not yet wired into the Android app**. Before using it in production, extend it to cover newer local features (`products.min_quantity`, `products.photo_uri`, `shopping_items`, and movement types `stock_in`, `adjustment_in`, and `adjustment_out`).

> If you are running inside AI Studio, store any future runtime keys in the **Secrets panel** instead of committing them to files.

---

## 3. Run Automated Tests

From the project root terminal (or Android Studio's **Terminal** tab):

```bash
./gradlew :app:testDebugUnitTest
```

On Windows PowerShell / Command Prompt:

```bat
gradlew.bat :app:testDebugUnitTest
```

These JVM / Robolectric tests verify barcode check digits, expiry date parsing, leap years and month-end assumptions, calendar-day status buckets, movement-driven stock updates, risk score estimates, and shopping list auto-reorder rules.

---

## 4. Create an APK in Android Studio

### Option A: Debug APK (fastest, for testing on your phone)
1. Open the project in Android Studio and wait for Gradle Sync.
2. From the top menu, click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
   *(On some Android Studio versions: **Build → Generate App Bundles or APKs → Generate APKs**.)*
3. Wait for the build notification in the bottom-right corner and click **locate**.
4. Your APK will be at:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```

### Option B: Signed Release APK (for sharing or store distribution)
1. In Android Studio, click **Build → Generate Signed Bundle / APK...**.
2. Select **APK** and click **Next**.
3. Choose an existing keystore (or click **Create new...** to make your own upload keystore — store its password securely outside this repo).
4. Select **release** as the build variant and click **Create** (or **Finish**).
5. Your signed APK will be written under `app/release/app-release.apk` (or the destination folder you choose).

*(For automated CI builds, `app/build.gradle.kts` reads `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` from environment variables rather than hardcoded passwords.)*

### Option C: Command Line Debug APK
```bash
./gradlew :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### Installing the APK on an Android Phone
1. Transfer `app-debug.apk` to your phone (USB cable, Google Drive, or email).
2. Tap the `.apk` file on your phone.
3. If Android asks, allow **Install unknown apps** for your file manager or browser.
4. Tap **Install**, then open **ShelfKeep**.

---

## 5. Security Checklist

- No API keys, passwords, database URLs, or `service_role` keys are stored in this repository.
- `.env`, `local.properties`, and `debug.keystore` are excluded via `.gitignore`.
- Do not modify or share private release keystores or passwords.
- Only use a **publishable / anon** key on the client device, protected by Supabase Row-Level Security (RLS) policies. Never ship a `service_role` key in an Android app.

---

## 6. Demo-Only & Unfinished Features

To be transparent about the current state of the project:

- **Phone OTP Sign-In (Demo-only):** Uses a local `DemoAuthService`. Any valid 10-digit phone number signs in with the fixed OTP **`123456`**. No real SMS is sent. Sessions are saved locally in encrypted storage.
- **Cloud Database & Sync (Not wired yet):** All data (products, batches, stock movements, waste report, shopping/reorder list, and item photos) is stored **locally on the device only** in Room (`freshshelf_local.db`) and `filesDir/product_photos/`. The starter `supabase/schema.sql` is included for future wiring, and still needs updates for `min_quantity`, `photo_uri`, `shopping_items`, and the extra movement types (`stock_in`, `adjustment_in`, `adjustment_out`).
- **Firebase / `google-services.json` (Unused placeholder):** Firebase AI Logic and App Check dependencies are declared in Gradle, and `google-services.json` is not included (Gradle emits a non-blocking warning). No Firebase feature is currently called at runtime.
- **Savings Tracker (Planned, not built yet):** Scheduled as the next feature after approval.
- **Invoice Scanning (Planned, not built yet):** Scheduled after the Savings Tracker after approval.
- **Waste Risk Predictions (Local estimate only):** Shown as an **Estimate** and displays **"Not enough data"** until a product has at least 14 calendar days of recorded sales/usage history.
- **Unused legacy screen file:** `ProductListScreen.kt` remains in the project but is superseded by the redesigned `StockScreen`.
