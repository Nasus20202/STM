# Lab 4 & 5 - Map web service (gRPC)

A service that returns a part of a map of Gdańsk (1000 x 1000 px) and an Android client for it.
They communicate with gRPC (RPC, not REST).

| Module | Lab | Content |
|---|---|---|
| `server` | 4 (Part I) | web service |
| `app` | 5 (Part II) | Android client |
| `shared` | both | gRPC contract (`map_service.proto`) and coordinate conversion (`MapGeometry.kt`) |

## Where each task is implemented

The code is marked with comments such as `// Lab 4, task 1`.

### Lab 4 - web service (5 points)

| Task | Points | Where |
|---|---|---|
| 1. Parameters as pixel coordinates | 1 | `MapServiceImpl.getMapByPixels()` |
| 2. Parameters as geographic coordinates | 1 | `MapServiceImpl.getMapByMeters()` (meters, EPSG:3857), `MapServiceImpl.getMapByLatLon()` (longitude and latitude), conversion in `MapGeometry` |
| 3. Returning the right part of the image | 3 | `MapServiceImpl.crop()` |

### Lab 5 - Android client (5 points)

| Task | Points | Where |
|---|---|---|
| 1. Correct request to the service | 1 | `MapClient`, `MainActivity.getMap()` |
| 2. Rectangle on the scaled-down map | 1 | `OverviewMapView`: `onDraw()` shows it, `onTouchEvent()` lets the user draw it; `MainActivity.fillFields()` and `readSelection()` keep it in sync with the text fields |
| 3. Drawing the returned image | 1 | end of `MainActivity.getMap()`, `resultImage` in `activity_main.xml` |
| 4. Completeness, stability, friendly UI | 2 | `MainActivity.runRequest()` (no UI blocking, time limit, error messages), status always visible, selection survives rotation |

### Other requirements

| Requirement | Where |
|---|---|
| SOAP, RPC or similar, not REST | `map_service.proto` |
| Coordinates entered in text fields | `activity_main.xml` |
| Area selected by drawing a rectangle | `OverviewMapView.onTouchEvent()` |
| City map, max 1000 x 1000 px | `server/src/main/resources/map.png`, `MapSource.kt` |

## Testing

Installing the app: [main README](../README.md#installing-the-apps).

Start the server on the computer first. It prints the addresses to use in the app and every request it receives:

```bash
./gradlew :server:run
```

Automatic tests of the server: `./gradlew :server:test`

### On the emulator

Keep the default server address `10.0.2.2`, which means the computer running the emulator, and press **Connect**.

### On a phone

1. Connect the phone to the same network as the computer.
2. Enter the address of the computer printed by the server and press **Connect**.
3. On Android 17 allow access to the local network.

If it does not connect, the firewall may block port 50051 or the Wi-Fi network may separate the devices.
In the second case connect the computer to the hotspot of the phone and restart the server to see the new address.

### What to check

1. After connecting, the scaled-down map with a selected rectangle appears (lab 5, task 2).
2. Draw a rectangle on the map: the text fields change. Edit a text field: the rectangle changes (lab 5, task 2).
3. Press **Get map**: the selected part of the map is shown (lab 4, tasks 1 and 3; lab 5, tasks 1 and 3).
4. Choose **Meters** and **Lat/Lon** and press **Get map** again: the same area is returned (lab 4, task 2).
5. In **Pixels** enter `1500` as the right X: an error is shown and the app keeps working (lab 5, task 4).
6. Stop the server and press **Get map**: "the server is not available" is shown (lab 5, task 4).

## How it works

- An area is given by its top-left and bottom-right pixel. Both are included, so (0, 0) - (999, 999) is the whole map.
- Geographic coordinates are converted to the pixel that contains the given point. The map uses the
  Web Mercator projection, so meters are a linear function of pixels, while latitude needs the Mercator formula.
- Wrong parameters (outside the map, corners in the wrong order) are rejected with the gRPC status `INVALID_ARGUMENT`.
- Android 17 asks for access to the local network (`ACCESS_LOCAL_NETWORK`) before the first connection.

## Changing the city

Run `server/create_map.sh LAT LON [ZOOM]` and copy the printed values and the city name to `MapSource.kt`.

Map data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright).
