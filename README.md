# ShareEase MVP

ShareEase is a fresh Android-only Kotlin app for offline Android-to-Android file sharing over Google Nearby Connections. This MVP focuses on one sender, one receiver, and one file at a time with a simple Jetpack Compose UI.

## Folder structure

```text
.
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/shareease/offline/
│       │   ├── MainActivity.kt
│       │   ├── installer/ApkInstaller.kt
│       │   ├── model/AppState.kt
│       │   ├── nearby/NearbyEventListener.kt
│       │   ├── nearby/NearbyManager.kt
│       │   ├── permissions/NearbyPermissions.kt
│       │   ├── storage/FilePickerHelper.kt
│       │   ├── storage/ReceivedFileSaver.kt
│       │   ├── theme/Color.kt
│       │   ├── theme/Theme.kt
│       │   ├── transfer/TransferProtocol.kt
│       │   └── ui/
│       │       ├── AppViewModel.kt
│       │       ├── ShareEaseApp.kt
│       │       ├── components/TransferProgressSection.kt
│       │       └── screens/
│       │           ├── ConnectionScreen.kt
│       │           ├── HomeScreen.kt
│       │           ├── ReceiveScreen.kt
│       │           └── SendScreen.kt
│       └── res/
│           ├── values/strings.xml
│           ├── values/themes.xml
│           └── xml/file_paths.xml
├── build.gradle.kts
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
├── settings.gradle.kts
└── README.md
```

## Architecture

- `ui/` contains the Compose screens and the single `AppViewModel`.
- `nearby/` wraps Nearby Connections advertising, discovery, connection, and payload callbacks.
- `transfer/` contains the small JSON protocol used for metadata and accept/reject control messages.
- `storage/` reads file picker metadata and saves received files safely.
- `installer/` launches the Android package installer for manually selected APK files.
- `model/` holds app state and transfer models in a beginner-readable way.

## Local setup

1. Open the project root in Android Studio.
2. Let Android Studio generate `local.properties` if prompted.
3. Sync Gradle.
4. Run the app on two physical Android phones.
5. Grant all requested Nearby and location permissions.

## Sender and receiver flow

1. On the receiver phone, tap `Receive`.
2. On the sender phone, tap `Send`.
3. Sender discovers the receiver and taps the device name.
4. Receiver accepts the connection request.
5. Sender chooses a file from the Android system picker.
6. Sender sends metadata first.
7. Receiver sees file name, mime type, and size, then accepts or rejects.
8. If accepted, the sender sends the file payload.
9. Receiver saves the file and gets an `Install APK` button for `.apk` files.

## Nearby permissions

- Android 12+ needs Bluetooth runtime permissions.
- Android 13+ also needs `NEARBY_WIFI_DEVICES`.
- Location permissions are still requested because Nearby discovery behavior can vary across Android versions and devices.
- The app will not start discovery or advertising if required permissions are missing.

## Testing on two devices

1. Install the same build on both phones.
2. Turn on Bluetooth and Wi-Fi on both devices.
3. Keep both phones unlocked, nearby, and with the app in the foreground.
4. Start receiver mode first, then sender mode.
5. Test with a small file first, then larger files, then a manually selected APK.

Real devices are strongly recommended. Emulators are not reliable for Nearby peer-to-peer testing.

## Common failure reasons

- One device denied permissions.
- Bluetooth or Wi-Fi is disabled.
- Google Play services is outdated.
- Devices are too far apart.
- Receiver mode was not started before sender discovery.
- The selected file provider URI could not be opened by the sender app.

## Build debug APK

From Android Studio:

1. `Build` -> `Build Bundle(s) / APK(s)` -> `Build APK(s)`

Expected output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Build signed release APK for GitHub Releases

1. Open `Build` -> `Generate Signed Bundle / APK`.
2. Choose `APK`.
3. Create or pick a keystore.
4. Build the `release` variant.
5. Upload the generated APK to GitHub Releases.

Expected output folder:

```text
app/build/outputs/apk/release/
```

## Remaining non-MVP enhancements

- Installed apps listing and direct extraction
- Split APK handling
- Transfer history
- Multiple-file send
- QR pairing
- Better resume and retry support

## Notes

- This MVP supports one active transfer at a time.
- Android 10+ saves received files to Downloads via MediaStore.
- Android 9 and below save to the app external downloads directory and expose the file through `FileProvider`.
- Gradle wrapper scripts are not included here, so Android Studio is the easiest way to sync and build immediately.
