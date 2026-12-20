# STM
Sieciowe Technologie Mobilne | PG

| Lab | Project | How to test |
|---|---|---|
| 1 | Local Pong game | [Lab1/README.md](Lab1/README.md) |
| 2 | Network Pong game (client-server) | [Lab2/README.md](Lab2/README.md) |
| 3 | Bluetooth chat | [Lab3/README.md](Lab3/README.md) |
| 4 & 5 | Map web service (gRPC) and Android client | [Lab4-5/README.md](Lab4-5/README.md) |

## Installing the apps

All apps need Android 13 (API 33) or newer. Open the project folder of the lab in Android Studio,
choose the device and press **Run**, or use the command line:

```bash
cd Lab1                            # or Lab2, Lab3, Lab4-5
adb devices                        # names of the connected devices
./gradlew :app:assembleDebug
adb -s DEVICE install -r app/build/outputs/apk/debug/app-debug.apk
```

`adb` is in `platform-tools` in the Android SDK folder.

**Emulator:** create it in Android Studio: **Device Manager > Add a new device**.

**Phone over Wi-Fi** (phone and computer in the same network):

1. Turn on **Developer options > Wireless debugging** on the phone.
2. Choose **Pair device with pairing code** and run `adb pair IP:PORT CODE` with the values shown there.
3. If the phone is not listed by `adb devices`, run `adb connect IP:PORT` with the address from the main
   Wireless debugging screen (its port is different from the pairing port).
