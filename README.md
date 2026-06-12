# Phone Master Ultra

A fully-featured Android phone management app built with **Kotlin + Jetpack Compose + Koin + Room**.

---

## ✅ Features

| Feature | Description |
|---|---|
| 🔒 App Lock | Lock any app with PIN (Accessibility Service) |
| 🧹 Junk Cleaner | Scan & delete cache, temp, APK, log files |
| 🔋 Battery | Battery info, power modes (Normal/Balanced/Save/Ultra) |
| 💾 Storage | Storage breakdown + large file finder |
| 🚀 RAM Booster | Kill background processes, free memory |
| 🛡 Privacy Vault | Hidden photo/video vault with separate PIN |
| 📵 Call Blocker | Block numbers by phone number/name |
| 📶 WiFi Analyzer | Scan nearby networks, signal strength, band |
| 📊 Data Usage | Per-app network usage breakdown |
| 📱 App Manager | List, info, uninstall user/system apps |
| ⏱ Screen Time | Daily/weekly usage stats per app |
| 🔐 Security | Security score, permission audit, issue scanner |
| 🚨 Anti-Theft | Wrong PIN alarm, selfie capture, fake power-off |
| 📈 Monitor | Live CPU, RAM, Battery metrics |
| ⚙️ Settings | Full Android settings integration + toggles |
| 🛑 Uninstall Guard | Device Admin prevents accidental uninstall |

---

## 🛠 Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Architecture**: Clean Architecture + MVI
- **DI**: Koin 4.0
- **Database**: Room 2.6
- **Preferences**: DataStore
- **Background**: WorkManager
- **Security**: SHA-256 PIN hashing with salt
- **Build**: Gradle 8.10 + AGP 8.7.3

---

## 🚀 Setup

### Requirements
- Android Studio Hedgehog or newer
- JDK 17+
- Android SDK 35
- Min SDK 26 (Android 8.0)

### Steps

1. **Unzip** the project
2. **Open** in Android Studio: `File → Open → PhoneMasterUltra`
3. **Update SDK path** in `local.properties`:
   ```
   sdk.dir=/home/YOUR_NAME/Android/Sdk
   ```
4. **Sync Gradle**: Click "Sync Now" when prompted
5. **Connect** your Android device via USB (enable USB Debugging)
6. **Run** the app: `Run → Run 'app'` or press `Shift+F10`

### Build APK
```
Build → Build Bundle(s) / APK(s) → Build APK(s)
```
The APK will be at:
```
app/build/outputs/apk/debug/app-debug.apk
```

---

## 🔑 First Launch

1. You'll be prompted to **create a 4-6 digit PIN**
2. Confirm the PIN
3. You're in!

---

## 🛡 Enable Full Protection

### App Lock
1. Settings → Accessibility → Phone Master App Lock → Enable
2. Go to App Lock feature → toggle apps you want locked

### Uninstall Protection
1. Security → Device Admin → Activate
   OR
2. Anti-Theft → Device Admin → Activate

### Privacy Vault
First time you open Privacy Vault, you'll create a **separate vault PIN**.

---

## 🧪 Running Tests

```bash
# Unit tests
./gradlew test

# Instrumented tests (requires connected device)
./gradlew connectedAndroidTest
```

---

## 📁 Project Structure

```
app/src/main/java/com/phonemaster/ultra/
├── admin/           # Device Admin receiver & manager
├── core/
│   ├── data/        # Room DB, DataStore, repository implementations
│   ├── domain/      # Models, repository interfaces
│   └── utils/       # SecurityUtils, FormatUtils
├── di/              # Koin modules
├── receivers/       # BroadcastReceivers (Boot, Call)
├── services/        # Foreground service, AppLock accessibility
└── ui/
    ├── components/  # Reusable Compose components
    ├── navigation/  # NavHost & routes
    ├── screens/     # All feature screens + ViewModels
    └── theme/       # Colors, typography, theme
```

---

## ⚠️ Permissions Explained

| Permission | Why |
|---|---|
| `BIND_ACCESSIBILITY_SERVICE` | App Lock detection |
| `BIND_DEVICE_ADMIN` | Uninstall protection |
| `PACKAGE_USAGE_STATS` | Screen time tracking |
| `KILL_BACKGROUND_PROCESSES` | RAM Booster |
| `READ_PHONE_STATE` | Call Blocker |
| `SYSTEM_ALERT_WINDOW` | App Lock overlay |
| `MANAGE_EXTERNAL_STORAGE` | Junk cleaner + storage analyzer |

---

Built with ❤️ in Kotlin + Jetpack Compose
