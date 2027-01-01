# DJI Pilot App

An Android app for DJI drones, built step by step with **DJI Mobile SDK V5** and Kotlin. It is the course project of [DroneDev Academy](https://dronedevacademy.com).

The app connects to a drone, shows its status, and displays it live on a Mapbox satellite map. From the map you can take off, land, return to home, and run the DJI simulator. On the FPV screen you can watch the live video, take photos, record video, and check the SD card.

![DJI Mobile SDK](https://img.shields.io/badge/DJI%20MSDK-5.18.0-black)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF)
![Android](https://img.shields.io/badge/minSdk-24-3DDC84)
![Mapbox](https://img.shields.io/badge/Mapbox%20Maps-11.30.1-4264FB)

> [!WARNING]
> This app sends real flight commands. Takeoff and return to home start on a single tap, with no confirmation. Remove the propellers and use the simulator while you learn. For real flights, follow your local drone rules and keep the remote controller in your hands.
>
> **Format SD Card** on the FPV screen also starts on a single tap. It erases every photo and video on the card.

## Features

| Screen | What it does | Status |
|---|---|---|
| **Dashboard** | Registers the SDK. Shows the drone model, camera, serial number, battery level, and GPS signal. | Done |
| **Map** | Shows the drone's live position and heading, and the home point. Controls takeoff, landing, return to home, and the simulator. | Done |
| **FPV** | Shows live video from one or two cameras. Takes photos, records video, and shows or formats the SD card. | Done |
| **Gallery** | Dashboard card only | Not built yet |

The map screen also uses ready-made DJI UX SDK widgets: battery, remote controller signal, video signal, GPS signal, device health, system status, remaining flight time, and the horizontal situation indicator.

## Requirements

**Hardware**

- A DJI drone and remote controller supported by MSDK 5.18.0
- An `arm64-v8a` Android device with USB accessory support, or a supported DJI controller with a built-in screen

The app includes only `arm64-v8a` native libraries, so it does not run on an x86 emulator. The DJI simulator still needs a connected drone.

MSDK 5.18.0 supports these drone families:

- Mini 3, Mini 3 Pro, Mini 4 Pro
- Mavic 3 Enterprise Series, Mavic 3M, Mavic 3TA
- Matrice 4E/4T, Matrice 4D/4TD
- Matrice 30 Series, Matrice 300 RTK, Matrice 350 RTK, Matrice 400

Check the [DJI release notes](https://developer.dji.com/doc/mobile-sdk-tutorial/en/) for the matching controllers and firmware versions.

**Software**

| Tool | Version |
|---|---|
| JDK | 17 |
| Gradle | 8.12 (included through the wrapper) |
| Android Gradle Plugin | 8.7.0 |
| Kotlin | 2.1.0 |
| Android SDK Platform | 35 |

**Accounts**

- A [DJI Developer](https://developer.dji.com/) account, for an app key
- A [Mapbox](https://account.mapbox.com/) account, for a public access token

## Set up the project

### 1. Clone the repository

```bash
git clone https://github.com/dronedevacademy/DJI-Pilot-App.git
cd DJI-Pilot-App
```

Open the folder in Android Studio and let Gradle sync.

### 2. Choose your package name

A DJI app key works with one package name only. Set your own `applicationId` in `app/build.gradle.kts`:

```kotlin
defaultConfig {
    applicationId = "com.yourname.pilotapp"
}
```

Leave `namespace` as it is, so you do not need to change any imports.

### 3. Add your DJI app key

1. In the DJI Developer Center, create a **Mobile SDK** app for Android.
2. Enter the same package name that you used for `applicationId`.
3. Copy the app key into `app/src/main/AndroidManifest.xml`:

```xml
<meta-data
    android:name="com.dji.sdk.API_KEY"
    android:value="YOUR_DJI_APP_KEY" />
```

### 4. Add your Mapbox token

Put your public token in `app/src/main/res/values/mapbox_access_token.xml`. Public tokens start with `pk.`.

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources xmlns:tools="http://schemas.android.com/tools">
    <string name="mapbox_access_token" translatable="false" tools:ignore="UnusedResources">YOUR_MAPBOX_PUBLIC_TOKEN</string>
</resources>
```

Git tracks both files. Do not commit your own keys to a public fork.

### 5. Build and run

Run the `app` configuration in Android Studio, or use the command line:

```bash
chmod +x gradlew   # Needed once on macOS and Linux
./gradlew :app:installDebug
```

On Windows, use `gradlew.bat :app:installDebug`.

### 6. Check the SDK registration

1. Connect the device to the internet for the first launch.
2. Open the app and grant the permissions.
3. In Logcat, filter by the tag `DashboardViewModel`.

`onRegisterSuccess` means the SDK is ready. Connect the drone, and the dashboard shows its model, battery level, and GPS signal.

## Use the map screen

Tap the **Map** card on the dashboard. The buttons are on the left side, from top to bottom:

| Button | Action |
|---|---|
| **Simulator** | Starts or stops the DJI simulator. Red is off, yellow is loading, green is on. |
| **Follow** | Keeps the map centered on the drone. Green means on. |
| **Takeoff / Land** | Takes off when the drone is on the ground. Lands when it is flying. Cancels while either one is in progress. |
| **Home (H)** | On the ground, sets the home point to the drone's position. In flight, starts return to home. Tap again to stop it. |

Near the ground, the drone can ask for a landing confirmation. The app then shows a dialog with **Confirm** and **Cancel**.

### Fly in the simulator

1. Remove the propellers.
2. Turn on the drone and the remote controller, and connect the app.
3. Open the map and move it to the place where you want to start.
4. Tap **Simulator** and wait until the icon is green. The drone appears at the center of the map.
5. Tap **Takeoff**.

## Use the FPV screen

Tap the **FPV** card on the dashboard. The main camera fills the screen. If the drone also has an FPV camera, its video appears in a small window at the bottom left. Tap the small window to swap the two videos.

The buttons are on the left side, from top to bottom:

| Button | Action |
|---|---|
| **Camera mode** | Switches between photo and video mode. |
| **Capture / Record** | Takes a photo in photo mode. Starts or stops recording in video mode. A timer shows the recording time. |
| **Storage info** | Opens a dialog with the storage type, state, capacity, space left, and number of photos left. |

The storage dialog also has the **Format SD Card** button. Copy your files before you tap it.

## How it works

Each screen has one Activity and one ViewModel. The ViewModel talks to the DJI SDK and publishes the results as `LiveData`. The Activity only updates the UI.

```text
Activity  <── LiveData ──  ViewModel  <── KeyManager ──>  DJI drone
```

```text
DJI-Pilot-App/
├── app/src/main/java/com/dronedevacademy/djipilotapp/
│   ├── app/MyApplication.kt              # Loads the DJI SDK at startup
│   ├── helpers/DJISimulatorHelper.kt     # Wraps SimulatorManager
│   └── ui/
│       ├── dashboard/                    # SDK registration and drone status
│       ├── fpv/                          # Live video, camera, and SD card
│       └── map/                          # Map, flight controls, simulator
├── android-sdk-v5-uxsdk/                 # DJI UX SDK source module
├── dependencies.gradle                   # UX SDK dependencies
└── gradle/libs.versions.toml             # App dependencies
```

### The four KeyManager operations

Most features in this app use one of four operations:

| Operation | Method | Example in this project |
|---|---|---|
| **Get** a value once | `getValue()` | `ProductKey.KeyProductType` |
| **Listen** for changes | `listen()` | `FlightControllerKey.KeyAircraftLocation3D` |
| **Set** a value | `setValue()` | `FlightControllerKey.KeyHomeLocation` |
| Perform an **action** | `performAction()` | `FlightControllerKey.KeyStartTakeoff` |

For example, this code in `MapViewModel` starts a return to home:

```kotlin
keyManager.performAction(
    KeyTools.createKey(FlightControllerKey.KeyStartGoHome),
    object : CommonCallbacks.CompletionCallbackWithParam<EmptyMsg> {
        override fun onSuccess(p0: EmptyMsg?) {
            Log.i(TAG, "onSuccess: start go home action")
        }

        override fun onFailure(error: IDJIError) {
            Log.e(TAG, "onFailure: start go home action error $error")
        }
    }
)
```

The app cancels its KeyManager listeners with `cancelListen(this)` when a screen is destroyed.

### Live video

The FPV screen does not use KeyManager for video. `FpvViewModel` gets the list of cameras from `MediaDataCenter.getInstance().cameraStreamManager`. `FpvActivity` then passes each camera to an `FPVWidget` from the DJI UX SDK:

```kotlin
binding.primaryVideoWidget.updateVideoSource(ComponentIndexType.LEFT_OR_MAIN)
```

## Follow the lectures

The commits match the course lectures. Check out a commit to see the code at that point.

| Lecture | Topic | Commit |
|---|---|---|
| Start | Empty project with the DJI SDK | `f5b79fc` |
| 2.3 | Project base | `bdc107b` |
| 2.4 | Product, camera, and serial number | `baabdb1` |
| 2.5 | Battery and GPS signal listeners | `ad58e19` |
| 3.3 | Mapbox setup | `8c59bb3` |
| 3.5 | Drone location | `65597eb` |
| 3.6 | Drone marker on the map | `1eb6d3a` |
| 3.8 | Takeoff and landing | `d69419d` |
| 3.9 | Return to home | `7e11670` |
| 3.11 | UX SDK widgets | `7234ed6` |
| 4.2 | Live video source | `535057b` |
| 4.3 | Camera mode | `cd25ebc` |
| 4.4 | Take a photo | `1d4dcb3` |
| 4.5, 4.7 | Record video, SD card info and format | `99f153e` |

```bash
git checkout 1eb6d3a   # Go to lecture 3.6
git checkout master    # Return to the latest code
```

## Troubleshooting

**SDK registration fails**

Check that the app key belongs to your exact `applicationId`, and that the device is online.

**The permission request repeats on Android 13 or later**

The app waits for `READ_EXTERNAL_STORAGE`, which Android 13 and later never grant to this app. SDK registration does not start. In `DashboardActivity.kt`, request the permission only on older versions:

```kotlin
private fun requiredRuntimePermission(): Array<String> {
    val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
        permissions += Manifest.permission.READ_EXTERNAL_STORAGE
    }
    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
        permissions += Manifest.permission.WRITE_EXTERNAL_STORAGE
    }
    return permissions.toTypedArray()
}
```

**The dashboard shows the wrong camera name or serial number**

The latest code shows fixed sample values for both. To show the real values, use these lines in `observeViewModel()` in `DashboardActivity.kt`:

```kotlin
binding.payloadName.text = cameraInfo.name
```

```kotlin
binding.serialNumber.text = number
```

**The "Formatting SD Card" dialog does not close**

The dialog stays open if the format fails. Press the back button to close it, then check Logcat for the tag `FpvViewModel`.

**The map is blank**

Check your Mapbox token and the internet connection.

**The app crashes while loading native libraries**

DJI and Mapbox both include `libc++_shared.so`, and Mapbox's copy breaks the DJI SDK. Keep the copy in `app/src/main/jniLibs/arm64-v8a/` and the `pickFirsts` rules in `app/build.gradle.kts`.

**The home marker does not move after you set a new home point**

The app reads the home point once, when the map opens. Close the map and open it again.

## Learn more

- [DroneDev Academy](https://dronedevacademy.com)
- [DJI Mobile SDK V5 documentation](https://developer.dji.com/doc/mobile-sdk-tutorial/en/)
- [DJI Mobile SDK V5 on GitHub](https://github.com/dji-sdk/Mobile-SDK-Android-V5)
- [Mapbox Maps SDK for Android](https://docs.mapbox.com/android/maps/guides/)

To report a bug or ask a question, open an [issue](https://github.com/dronedevacademy/DJI-Pilot-App/issues).

## Disclaimer

This is an independent educational project. It is not affiliated with or endorsed by DJI or Mapbox. DJI and Mapbox are trademarks of their owners. You are responsible for how you use this software and for flying safely.

---

**DroneDev Academy** · Learn. Build. Fly.
