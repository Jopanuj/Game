# Kerala Drive

A 3D rally and offroad driving game for Android built with **Kotlin**, **Jetpack Compose**, and **OpenGL ES 2.0**, inspired by Kerala's scenic highland hairpins, village roads, monsoon mud tracks, and coastal backwaters.

## Features

- **4 Scenic Kerala Routes**
  - **Munnar Misty Hairpins** — winding Western Ghats switchbacks with tea gardens and mountain fog
  - **Kottayam Village Road** — bustling town tarmac with coconut palms, village shops, and local traffic
  - **Wayanad Monsoon Track** — stormy red laterite offroad trails, mud puddles, and lightning flashes
  - **Alleppey Road & Offroad** — coastal mix of tarmac, wooden backwater bridges, and dirt stretches
- **4 Authentic Kerala Vehicles**
  - **Malabar 4x4 Jeep** — offroad suspension with toggleable **4x4 Low** gear
  - **KSRTC Fast Passenger Bus (Aanavandi)** — heavy momentum and high seating view
  - **Kerala Auto-Rickshaw (Mukkali)** — nimble three-wheeler handling and signature handlebar cockpit
  - **Classic Kerala Sedan** — balanced road and drift handling
- **3D Graphics Engine (Classic & High 3D Presets)**
  - Seamless procedural asphalt, red laterite mud, grass, timber, and animated backwater textures
  - Blinn-Phong specular reflections, grounded vehicle contact shadows, and glowing headlights/brake lights
  - Distant Western Ghats mountain layers, glowing sun halo, and drifting 3D clouds
  - Chase, Far Chase, and **3D Cockpit** views with vehicle-specific dashboards and live-turning steering wheel/handlebars
- **Driving Controls & Rally Immersion**
  - Live co-driver **Pacenote** corner callouts, handbrake **Drift** control, headlights, and synthesized vehicle horns
  - Free Drive and Rally Stage modes, with switchable **Steer Buttons** or **Drag Steering Wheel**

---

## Play on Your Android Phone

### Option 1: Download the APK Directly from GitHub (No PC Setup Needed)

1. Push this repository to GitHub (or use AI Studio's **Push to GitHub** option).
2. Open your repository on GitHub and tap the **Actions** tab.
3. Click the latest **Build & Publish Kerala Drive APK** run and download the **KeralaDrive-APK** artifact (unzip to get `KeralaDrive.apk`).
   - *Tip:* To create a direct 1-tap download link under **Releases**, create and push a version tag:
     ```bash
     git tag v1.0.0
     git push origin v1.0.0
     ```
4. Open `KeralaDrive.apk` on your Android phone (Android 7.0 / API 24 or higher), allow installation from your browser or Files app if prompted, and install.

### Option 2: Export APK from AI Studio

Open the Settings menu in AI Studio and choose **Generate APK** to build and download an installable APK directly.

### Option 3: Build Locally with Android Studio or Gradle

**Requirements:** JDK 21 (or JDK 17+) and Android SDK 36.

```bash
# 1. Restore the debug keystore used by build.gradle.kts
base64 --decode debug.keystore.base64 > debug.keystore

# 2. Build the debug APK
./gradlew :app:assembleDebug
```

The generated APK will be at:
`app/build/outputs/apk/debug/app-debug.apk`

Transfer it to your Android device (or install via `adb install app/build/outputs/apk/debug/app-debug.apk`) and launch **Kerala Drive**.

---

## Running Unit Tests

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
```

## License

MIT License — see [LICENSE](LICENSE) for details.
