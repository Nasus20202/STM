# Lab 2 - Network Pong game

The server (player 1, upper paddle) runs the game; the client (player 2, lower paddle) connects to it on TCP port 8080.
The code is marked with comments such as `// Task 1`. Installing the app: [main README](../README.md#installing-the-apps).

## Testing on emulators

Two emulators are needed. They cannot see each other directly, so the connection goes through the computer:

1. On emulator A press **Start as server**.
2. On the computer run `adb -s emulator-5554 forward tcp:8080 tcp:8080` (use the name of emulator A from `adb devices`).
3. On emulator B enter `10.0.2.2` and press **Connect as client**.
4. When finished, run `adb -s emulator-5554 forward --remove tcp:8080`.

## Testing on phones

1. Connect both phones to the same Wi-Fi network (or one to the hotspot of the other).
2. On the first phone press **Start as server**. Its address is shown as **My IP** in the menu.
3. On the second phone enter that address and press **Connect as client**.

With one phone and one emulator, use the phone as the server and enter its address on the emulator.

## What to check

- Before the client connects, the server shows "Waiting for client..." (task 1).
- Both devices show the same ball, paddles and score, and each player moves only their own paddle (task 2).
- The ball moves smoothly on the client (extra task).
- After **Back** on one device, the other one waits for a new connection.

## Known limitation

The app does not ask for the local network permission (`ACCESS_LOCAL_NETWORK`) required by Android 17,
so use devices with Android 13-16.
