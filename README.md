# BtLab — Bluetooth Paired with Android Automotive (AAOS)

A lightweight **Kotlin + Jetpack Compose** Android Bluetooth learning and diagnostics lab that exercises the public Android Bluetooth framework APIs and records every event in a live, color-coded timeline. Designed to accompany the Android Automotive (AAOS) Bluetooth study guide in [`docs/LEARNING.md`](docs/LEARNING.md).

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/server.png" alt="BtLab Server Tab" width="300" />
</p>

> Captured on **CPH2781 (Android 17 / API 37)**. Additional tab screenshots (`BLE`, `Classic`, `Log`) can be added under `docs/screenshots/`.

---

## Highlights

- **BLE + Classic in one app**: LE scanning, GATT client (discover, read, write, notify/indicate), Classic inquiry discovery, pairing/bonding, A2DP & HFP profile proxies, and a custom BLE Peripheral / GATT Server.
- **Live event timeline (`Log` tab)**: Captures and timestamps adapter, discovery, bond, ACL, A2DP (connection + playing state), HFP, SCO audio, scan, advertising, GATT, and server events with tag filter pills and Logcat mirroring (`BtLab/<tag>`).
- **Modern diagnostics UI**:
  - Custom adaptive launcher icon (with Android 13+ monochrome themed icon layer) and matching header branding.
  - Light & dark `BtLabTheme` (automotive navy/cobalt palette) with edge-to-edge layout.
  - Bottom `NavigationBar` with custom vector icons and a live event count badge on **Log**.
  - RSSI signal strength bars, editable UTF-8 GATT write payload, property chips, and Echo service UUID reference card.
- **Simple, readable architecture**: Single-Activity MVVM with no DI framework, no navigation library, and minimal dependencies—easy to inspect end-to-end.
- **Multi-version Android support**: Handles runtime Bluetooth permissions across API ≤ 30 and API 31+, plus API 33+ GATT callback/write API branching (`minSdk 26`, `compileSdk 35`, `targetSdk 35`).

---

## What It's Used For

- **Learning Android Bluetooth APIs & state machines** by observing real broadcasts and callbacks as they happen.
- **Preparing for Android Automotive (AAOS) Bluetooth roles** alongside the AOSP source map and 8-week roadmap in [`docs/LEARNING.md`](docs/LEARNING.md).
- **Quick bench / field testing** as a BLE scanner, GATT client, or simple Echo BLE peripheral with another phone, headset, car kit, or nRF Connect.
- **Tracing audio & telephony behavior** (A2DP music streaming pause/resume vs HFP/SCO call audio transitions).

---

## Tabs & Features

| Tab | What It Demonstrates | Key Android APIs |
|---|---|---|
| **BLE** | Low-latency LE scan sorted by RSSI, GATT connect (`TRANSPORT_LE`), auto service discovery, property chips, read, custom UTF-8 write, CCCD (`0x2902`) subscribe | `BluetoothLeScanner`, `BluetoothDevice.connectGatt()`, `BluetoothGattCallback` |
| **Classic** | Inquiry discovery, bonded device list, pairing, A2DP & HFP profile proxies and connection states | `startDiscovery()`, `createBond()`, `getProfileProxy(A2DP / HEADSET)` |
| **Server** | Peripheral role: BLE advertising + GATT server hosting the custom **Echo** service | `BluetoothManager.openGattServer()`, `BluetoothLeAdvertiser` |
| **Log** | Timestamped, filterable timeline of `ADAPTER`, `DISCOVERY`, `BOND`, `ACL`, `A2DP`, `HFP`, `SCO`, `PROFILE`, `SCAN`, `ADV`, `GATT`, `SERVER` events | `BroadcastReceiver` + framework callbacks + `Log.d("BtLab/<tag>", ...)` |

### Custom Echo GATT Service (Server Tab)

| Role | UUID | Properties / Access |
|---|---|---|
| Echo Service (Primary) | `5f6e0001-b5a3-f393-e0a9-e50e24dcca9e` | Primary service |
| Echo Characteristic | `5f6e0002-b5a3-f393-e0a9-e50e24dcca9e` | `READ`, `WRITE`, `NOTIFY` |
| CCCD Descriptor | `00002902-0000-1000-8000-00805f9b34fb` | `READ`, `WRITE` |

---

## How It Works

```text
MainActivity (runtime permissions, edge-to-edge, BtLabTheme)
   └── BtLabApp / Screens.kt (BLE, Classic, Server, Log tabs)
          └── BtViewModel (StateFlow & action bridge; closes controller in onCleared())
                 └── BtController (BroadcastReceiver, Classic, A2DP/HFP proxies, BLE, GATT client/server)
                        └── EventLog (400-line StateFlow timeline + Logcat mirror)
```

### Typical Test Flows

1. **BLE Echo Loop (2 phones or nRF Connect)**
   - Start **Server** on Phone A.
   - Open **BLE** on Phone B, tap **Start Scan**, then **GATT** on Phone A.
   - Tap **Subscribe** on `5f6e0002-...`, enter a payload, and tap **Write**.
   - Phone B receives the echoed notification; both devices log every GATT request and response.
2. **Classic Audio & Call Trace**
   - On **Classic**, tap **Attach A2DP + HFP Profile Proxies**.
   - Pair/connect a headset or car kit, play music (`[A2DP] playing=true`), then place a call (`[SCO] AUDIO_CONNECTED (SCO up)`).
   - Inspect the exact transition order in the **Log** tab.

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml                     # Legacy & Android 12+ BT permissions, adaptive icons
├── java/com/dilip/btlab/
│   ├── MainActivity.kt                     # Permission flow, edge-to-edge, BtLabTheme host
│   ├── BtViewModel.kt                      # Thin AndroidViewModel wrapper over BtController
│   ├── BtController.kt                     # Core Bluetooth framework wrapper
│   ├── Screens.kt                          # Compose UI (BLE, Classic, Server, Log)
│   ├── Theme.kt                            # Light/dark cobalt & navy Material 3 theme
│   └── Utils.kt                            # EventLog singleton, hex/ASCII & state formatters
└── res/
    ├── drawable/                           # Adaptive icon layers, logo mark & nav bar vectors
    ├── mipmap-anydpi-v26/                  # ic_launcher & ic_launcher_round adaptive icons
    └── values/                             # strings.xml & themes.xml
app/src/test/java/com/dilip/btlab/
└── UtilsTest.kt                            # Unit tests for formatting & state helpers
docs/
└── LEARNING.md                             # AAOS Bluetooth study guide, AOSP map & 8-week plan
```

---

## Build & Run

### Prerequisites
- Android Studio (Ladybug or newer recommended)
- **JDK 17 or 21** (note: if Android Studio defaults to a newer JBR such as JDK 25, set **Gradle JDK** to JDK 17/21 in *Settings → Build, Execution, Deployment → Build Tools → Gradle*)
- A **real Android phone** (emulators do not have a real Bluetooth radio)

### Command Line
```bash
# Run unit tests and assemble the debug APK
./gradlew testDebugUnitTest assembleDebug

# Install on a connected device (USB or Wireless Debugging)
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.dilip.btlab/.MainActivity
```

On Windows PowerShell, use `.\gradlew.bat` instead of `./gradlew`.

### Verification
- Verified building cleanly with **Gradle `8.13`**, **AGP `8.5.2`**, **Kotlin `2.0.20`**, **Compose BOM `2024.09.00`**, and **JDK 21**.
- Unit tests (`UtilsTest`): 3/3 passed.
- Verified running on **CPH2781 (Android 17 / API 37)** via Wireless Debugging.

---

## Debugging Toolkit (Free)

- **Logcat**: `adb logcat -s "BtLab/*"`
- **Bluetooth service state dump**: `adb shell dumpsys bluetooth_manager`
- **HCI snoop log**: Enable in *Developer options → Enable Bluetooth HCI snoop log*, reproduce the issue, capture via `adb bugreport`, and inspect in **Wireshark** (`bthci_cmd`, `bthci_evt`, `btl2cap`, `btatt`, `btrfcomm`, `btavdtp`, `btavrcp`).

---

## Known Limitations & Notes

- **Public framework APIs only**: Car-side AAOS profile roles (`BluetoothA2dpSink`, `BluetoothHeadsetClient`, `BluetoothAvrcpController`, `BluetoothPbapClient`, `BluetoothMapClient`), the native stack (Fluoride / Gabeldorsche), and HAL/HCI live inside an AOSP/AAOS build—see [`docs/LEARNING.md`](docs/LEARNING.md) for the full map.
- **AGP version notice**: AGP `8.5.2` prints a warning because it was tested up to `compileSdk 34` while this project targets `35`; builds succeed cleanly.
- **Minor code items worth improving next**:
  - `ACTION_STATE_CHANGED` in `BtController.kt` reads `BluetoothProfile.EXTRA_STATE` instead of `BluetoothAdapter.EXTRA_STATE` (logs `STATE(-1)` on adapter state changes).
  - `EventLog.fmt` (`SimpleDateFormat`) and the server `subscribers` / `connectedClients` sets are accessed across main and Binder threads without synchronization.
  - `echoChar` in `BtController.kt` is assigned on start but not read or cleared in `stopServer()`.

---

## Permissions

| Android Version | Permissions |
|---|---|
| Android 11 and below (API ≤ 30) | `BLUETOOTH`, `BLUETOOTH_ADMIN`, `ACCESS_FINE_LOCATION` |
| Android 12+ (API 31+) | `BLUETOOTH_SCAN` (`neverForLocation`), `BLUETOOTH_CONNECT`, `BLUETOOTH_ADVERTISE` |
