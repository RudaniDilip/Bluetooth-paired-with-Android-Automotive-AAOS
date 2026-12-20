# Learning guide: Bluetooth for Android Automotive

Each row maps a requirement from the job description to (1) what this demo gives you, (2) where it lives in
AOSP, and (3) a concrete exercise. "AOSP" means you need a source build (see your AOSP roadmap).

> Source paths below are where things live in recent AOSP releases. Paths move between versions, so
> confirm with **cs.android.com** (Android Code Search) before relying on one.

## 1. Requirement map

| Requirement | Demo coverage | Where to look in AOSP | Exercise |
|---|---|---|---|
| Bluetooth for Android Automotive / infotainment | Partly (phone-side APIs only) | `packages/services/Car` (Car service and its Bluetooth connection policy), `packages/apps/Car` (Dialer, Media, Settings) | Boot an AAOS image; find which class decides which phone auto-connects |
| Android Bluetooth architecture: framework, Fluoride/Gabeldorsche, HAL/HCI, controller | No (needs AOSP) | `packages/modules/Bluetooth/` : `framework/` (public API), `android/app/` (Bluetooth app and profile services), `system/` (native stack: `bta`, `btif`, `stack`, `hci`, `gd` = Gabeldorsche), HAL in `hardware/interfaces/bluetooth/` | Trace one call, e.g. `connectGatt()`, from Java down to an HCI command |
| Classic, BLE, Core and Profile specs | Classic + BLE tabs | Specs are free to download from bluetooth.com | Read Core Vol 3 (L2CAP, ATT/GATT) and the HFP/A2DP/AVRCP specs; map each to a Log entry |
| HFP, A2DP, AVRCP, PBAP, MAP, GATT | A2DP + HFP states in Log, GATT fully | Car-side classes (system APIs): `BluetoothHeadsetClient`, `BluetoothA2dpSink`, `BluetoothAvrcpController`, `BluetoothPbapClient`, `BluetoothMapClient` | In AAOS, pair a phone and read each profile's state with `dumpsys bluetooth_manager` |
| Audio and telephony: SCO/eSCO, A2DP streaming, call management, routing | Log shows `[A2DP] playing` and `[SCO]` audio states | `system/btif` (A2DP/HFP handling), `system/audio_hal_interface`, `hardware/interfaces/bluetooth/audio` | Play music, then place a call; note the A2DP stop and SCO start order in the Log |
| Connection management, pairing, security, reconnection, multi-device, interoperability | Bonding + ACL + profile state in Log | Car connection policy in `packages/services/Car`; pairing in `system/stack/smp` and `btm` | Turn BT off/on and walk out of range; record the reconnect sequence |
| C/C++, Java, Kotlin | Kotlin demo; C++ is on you | `system/` is mostly C++ | Add a log line in the native stack, rebuild, observe it in logcat |
| Debug across framework, native stack, HAL/HCI, controller | Log timeline | see section 2 | Capture one failed pairing and locate the failing layer |
| Tools: ADB, Logcat, Wireshark, HCI snoop, Ellisys, Frontline | ADB/Logcat/snoop/Wireshark are free | Sniffers (Ellisys, Frontline) are paid hardware | Section 2 |
| OEM/Tier-1 collaboration, leading investigations, mentoring, ownership | Not codeable | n/a | Write a root-cause analysis note for each bug you solve; keep them as interview stories |

## 2. Debugging toolkit (all free)
- **Logcat:** `adb logcat -b all` and filter for Bluetooth. The BtLab Log tab shows the same events in-app.
- **Service state dump:** `adb shell dumpsys bluetooth_manager` shows adapter state, bonded devices and per-profile state.
- **HCI snoop log:** enable it in Developer options ("Enable Bluetooth HCI snoop log"), reproduce the issue,
  then collect it with `adb bugreport`. The log file location differs by Android version, so the bugreport is
  the reliable route.
- **Wireshark:** open the snoop file. Useful display filters: `bthci_cmd`, `bthci_evt`, `btl2cap`, `btatt`,
  `btrfcomm`, `btavdtp`, `btavrcp`.
- **Read an HCI trace the way a controller would:** find Inquiry/Connect, Authentication, Encryption, then
  L2CAP channel setup, then the profile layer. A failure at one layer rules out the layers above it.
- **Paid sniffers (Ellisys, Frontline):** capture over the air; know what they add (air-level view,
  controller-to-controller) even if you can't buy one. Free partial alternative for BLE: an nRF52840 dongle
  with Nordic's BLE sniffer and Wireshark.

## 3. Hands-on path in 8 weeks
| Week | Focus | Outcome |
|---|---|---|
| 1 | Read the Core spec overview; run BtLab; use the BLE and Server tabs between two phones | You can explain scan, advertise, connect, discover, read/write/notify |
| 2 | Classic: pair a headset or car kit; play music and place a call; study the Log | You can explain A2DP, HFP and SCO behavior from logs |
| 3 | HCI snoop + Wireshark: capture pairing, GATT read, A2DP start | You can identify each layer in a trace |
| 4 | Build AOSP; boot Cuttlefish (it uses a virtual Bluetooth controller called Rootcanal); read `packages/modules/Bluetooth` layout | You can navigate the Bluetooth module |
| 5 | AAOS image: Car service Bluetooth policy; `dumpsys bluetooth_manager`; trace phone auto-connect | You can explain how a car picks and reconnects phones |
| 6 | Car-side profiles: HFP client, A2DP sink, AVRCP controller, PBAP/MAP client: read the classes and the profile services | You can explain each profile's role in a head unit |
| 7 | Native debugging: add logs in `system/` code, rebuild, reproduce an issue; write a root-cause note | One real debugging story |
| 8 | Bonus topics: BlueZ and `btmon` on Linux, PTS/qualification overview, Android Auto/CarPlay projection basics, ASPICE basics | Interview-ready talking points |

## 4. Bonus topics (from the "nice to have" list)
- **Embedded Linux Bluetooth:** install BlueZ on Ubuntu with a USB Bluetooth adapter; use `bluetoothctl` and `btmon`
  (the Linux counterpart of the HCI snoop log).
- **Qualification (PTS, ICS/IXIT):** the Bluetooth SIG's Profile Tuning Suite tests profile implementations. It needs
  SIG membership and a supported dongle; check the SIG site for current requirements and costs. Learn what ICS
  (what you claim to support) and IXIT (implementation details) mean even if you can't run PTS yourself.
- **ASPICE:** process model for automotive software (requirements, design, test, traceability). Learn the V-model
  vocabulary; interviewers mostly check you've worked in a traceable process.
- **Projection (Android Auto, CarPlay):** understand which parts rely on Bluetooth and which on Wi-Fi or USB.
- **Interoperability testing:** build a matrix of phones and OS versions against your car image; log results.

## 5. Honest gaps this demo cannot close
- No native stack, HAL or controller work: you need AOSP builds and, ideally, real head-unit hardware.
- No PBAP or MAP: these are car-side client profiles, available only through system APIs.
- No sniffer hardware experience: you can only read recorded traces unless you buy a sniffer.
