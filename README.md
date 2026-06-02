# Subscription Autopsy

A native Android app that reads a bank/card statement, finds your recurring
subscriptions, and surfaces the things that quietly cost you money:

- **What you're actually paying** — total per year and per month
- **Trials that became paid** — a ₹1/free trial that silently converted to full price
- **Price increases** — e.g. Netflix going ₹499 → ₹649, with the % and the date
- **Overlapping services** — two video apps, two music apps, etc.
- Every subscription with its cadence, typical amount, annual cost, and full charge history

It opens with realistic sample data so you can see it working immediately, and you
can import your own statement as a CSV.

Built with Kotlin + Jetpack Compose (Material 3). No account, no network, no permissions —
everything runs on-device.

---

## Get the APK (no computer needed beyond GitHub)

You don't need Android Studio. GitHub builds the APK for you.

1. **Create a new repository** on GitHub (e.g. `subscription-autopsy`). It can be private.
2. **Upload these files** to it, keeping the folder structure intact:
   - On github.com: open the repo → **Add file → Upload files** → drag the whole project
     folder in → **Commit changes**. (Make sure the hidden `.github` folder goes up too —
     if drag-and-drop skips it, see the git method below.)
   - Or with git on your machine:
     ```bash
     cd subscription-autopsy-android
     git init
     git add .
     git commit -m "Subscription Autopsy"
     git branch -M main
     git remote add origin https://github.com/<your-username>/subscription-autopsy.git
     git push -u origin main
     ```
3. The push automatically triggers the build. Open the **Actions** tab in your repo and
   wait for the **Build APK** run to finish (first run ≈ 3–5 minutes). A green check = done.
4. Click into that run → scroll to **Artifacts** → download **subscription-autopsy-apk**.
   It's a `.zip`; unzip it to get `app-debug.apk`.

If a run doesn't start on its own, open **Actions → Build APK → Run workflow**.

---

## Install on your Android phone

1. Copy `app-debug.apk` to your phone (or just download it on the phone directly).
2. Tap it. Android will ask to allow installing from this source — enable
   **"Allow from this source"** (Settings → Apps → Special access → Install unknown apps),
   then tap **Install**.
3. Open **Subscription Autopsy**. It starts on sample data.

This is a *debug* APK: it's signed with Android's debug key, which is perfect for installing
on your own devices. (For Play Store distribution you'd add a release signing key — see below.)

---

## Importing your own statement

Tap **Import** in the top bar and pick a CSV with three columns:

```
date,description,amount
2025-01-05,NETFLIX.COM MUMBAI,499
2025-01-07,SPOTIFY P1A2B3,119
2025-02-05,NETFLIX.COM MUMBAI,499
```

- **date** — `YYYY-MM-DD`, `DD/MM/YYYY`, `DD-MM-YYYY`, `MM/DD/YYYY`, or `DD-MMM-YYYY`
- **description** — the raw merchant text from your statement (the app cleans it up)
- **amount** — the amount charged (sign is ignored)

Most banks let you export card/account transactions to CSV/Excel; save it as CSV.
A header row is optional — it's detected automatically. Everything stays on your phone.

Tap **Sample** anytime to go back to the demo data.

---

## How detection works (short version)

1. Clean each description into a merchant name so charges group together.
2. For each merchant with ≥2 charges, look at the gaps between dates → classify cadence
   (weekly / monthly / quarterly / yearly, etc.).
3. Score how *regular* the gaps are; below a confidence threshold it's not called a subscription.
4. Flag a **trial → paid** when the first charge is ~₹0–1 (or far smaller than the rest)
   and real charges follow.
5. Flag a **price increase** when later charges exceed the earliest by >5%.
6. Group subscriptions by category to spot **overlaps**.

The logic was validated against synthetic statements before shipping.

---

## Build locally instead (optional)

Open the project in **Android Studio** (Hedgehog or newer). It will generate the Gradle
wrapper and download dependencies. Then **Run** on an emulator/device, or
**Build → Build APK(s)**. Requires JDK 17.

---

## Make it yours

- **App name:** `app/src/main/res/values/strings.xml`
- **Colors / theme:** `app/src/main/java/com/subautopsy/ui/theme/Color.kt`
- **Known merchants & categories:** `MerchantNormalizer.kt` and `Categories.kt`
- **Sample data:** `data/SampleData.kt`
- **Package name:** currently `com.subautopsy` (change `applicationId`/`namespace` in
  `app/build.gradle.kts` and the package folders to match if you rebrand).

### Releasing on the Play Store later
You'd switch the workflow to `assembleRelease`, add a keystore as encrypted GitHub
Secrets, and configure `signingConfigs` in `app/build.gradle.kts`. Not needed for
installing on your own phone.

---

## Versions (pinned for reliable CI)

Android Gradle Plugin 8.5.2 · Gradle 8.7 · Kotlin 1.9.24 · Compose Compiler 1.5.14 ·
Compose BOM 2024.06.00 · compileSdk/targetSdk 34 · minSdk 26 (Android 8.0+) · JDK 17
