# Lab 3 - Bluetooth chat

One device waits as the server, the other connects as the client. The code is marked with comments such as `// Task 1`.
Installing the app: [main README](../README.md#installing-the-apps).

## Where each task is implemented

| Task | Points | Where |
|---|---|---|
| 0. Pairing the devices | - | system settings |
| 1. Permission and turning Bluetooth on | 1 | `AndroidManifest.xml`, `MainActivity.enableBluetooth()`, `bluetoothPermissionRequest`, `requestEnableBluetooth` |
| 2. List of paired devices | 1 | `MainActivity.loadPairedDevices()` |
| 3. UUID | 0 | `APP_UUID` in `ChatListener.kt` |
| 4. Connection | 1 | `Server.kt`, `Client.kt`, `MainActivity.startServer()` and `startClient()` |
| 5. Messages and history | 2 | `Connection.kt`, `MainActivity.sendMessage()` and `addToHistory()` |
| Extra: sound and vibration, with a switch | 1 | `MainActivity.notifyIncomingMessage()`, `notifySwitch` in `activity_main.xml` |

## How it works

- `accept()`, `connect()` and reading block, so they run in separate threads (`Server`, `Client`, `Connection`).
  Sending has its own thread too.
- The threads report events through `ChatListener`; `MainActivity` handles them on the UI thread.
- Every message is one line of UTF-8 text.
- `configChanges` in the manifest keeps the connection and the history when the screen rotates.

## Testing on phones

Two phones are needed.

1. Pair the phones in the system Bluetooth settings (task 0). Do it before starting the app, because the list is
   loaded at startup.
2. Turn Bluetooth off and start the app: it asks for the permission and to turn Bluetooth on (task 1).
3. Choose the other phone in the drop-down list (task 2). It contains all paired devices, also headphones.
4. Press **Wait (server)** on one phone, then **Connect** on the other (task 4).
5. Send messages in both directions: both phones show the history (task 5).
6. An incoming message makes a sound and vibrates; the switch turns it off (extra task).
7. Rotate the screen: the connection and the history stay.
8. Press **Disconnect**: the other phone shows "Connection lost". Connect again with the roles swapped.

To see the permission request again, reinstall the app.

## Testing on emulators

An emulator cannot connect to a real phone, but two emulators running on the same computer can use virtual Bluetooth:

1. Start two emulators (tested with the Android 13 Google APIs image).
2. On both open **Settings > Connected devices > Pair new device**. If they do not see each other, turn Bluetooth off
   and on again on both.
3. On one of them choose the other emulator and confirm the code on both.
4. Continue from step 2 of the phone test. Vibration cannot be felt, but it is listed by
   `adb -s emulator-5554 shell dumpsys vibrator_manager`.
