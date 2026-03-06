# Project 4 - Flight Detection App

Nathaniel Powers & Carter Moore

---

## Overview

The **Flight Detection App** is an Android application designed to automatically identify when a user is taking off on airplane. The app uses accelerometer and GPS data (hardware sensors) as well as location-proximity (virtual sensor) to detect the unique acceleration patterns of an aircraft during takeoff and to check that the user is near an airport. 

The primary goal is to improve the travel experience by prompting users to enable Airplane Mode and automatically adjusting device settings—such as lowering screen brightness—to conserve battery during the flight.

## Sensor Logic

The app's detection algorithm is derived from a research paper titled flyDetect (linked at bottom). The sensor data is analyzed in viewmodel/DetectionService.kt and collected, calculated, and processed in model/DetectionMath.kt, model/PhysicalSensors.kt, and model/VirtualSensors.kt.

*   **Physical Sensors:**
    *   **Accelerometer:** Collects 3D acceleration data at 20Hz. The app calculates the magnitude of the acceleration vector to ensure detection works regardless of device orientation.
        *   **Rolling Metrics:** The app maintains a 60-second window of data, calculating **Rolling Averages** and **Rolling Variances**. 
           *   **Takeoff Roll:** Detected when acceleration stays between ~9.95 and ~10.42 m/s² for at least 17 seconds.
           *   **Liftoff:** Detected when acceleration increases to between ~10.6 and ~12.0 m/s² for at least 5 seconds.
        *   **Noise Filtering:** High variance in acceleration (e.g., from walking or running) is classified as "noise" and ignored, as aircraft takeoffs are characteristically smooth.
    *   **GPS:** The app uses the FusedLocationProviderClient to get the devices location when the accelerometer detects takeoff.

*   **Virtual Sensors (GPS):**
    *   To prevent false detections from high-speed activities, the app uses the GPS location to check if the device is within a 2-mile radius of known major airports (e.g., Boston Logan, LAX, JFK).

## Instructions

1.  **Launch & Permissions:**
    *   Upon opening the app, grant the requested **Location** and **Notification** permissions. These are required for airport proximity checks and background status updates.
    *   You must also set the emulator location of the device to within 2 miles of any of the following airports: Boston Logan, LAX, and JFK.
2.  **Background Monitoring:** The app starts a foreground service that monitors sensors even when the app is in the background. A persistent notification will alert the user that the app is monitoring sensor data.
3.  **Dashboard:** The main screen shows a live reading of acceleration magnitude and the app's current status (e.g., "Analyzing for takeoff," "Flying"). It also shows how many flights have been detected by the app.
4.  **Observe Sensor Logic:**
    *   Navigate to the **Logic** tab to see a graph of acceleration magnitude over time.
    *   This screen also shows which indicators of takeoff validation have been verified. A "flight detected" banner will appear when all three takeoff conditions are met.
    *   The noise filter indicator at the bottom illuminates when the variance of the acceleration indicates that the movement is from everyday activity, not a takeoff.
5.  **Modify Settings:** 
    *   The Dark Mode toggle changes the theme of the app (and overwrites system theme settings).
    *   The reset button for the flight counter will set your number of detected flights back to 0.
    *   If the **Lower Brightness** setting is enabled, the app will automatically dim your screen to 10% brightness once a flight is confirmed.
        * This setting requires special permission to modify your system settings and will prompt you for access to that permission when toggled on.
        * The virtual Android device in the emulator will not show a dimmer screen when this setting takes effect. You can see the modified screen brightness by opening the phone's control center and observing a decreased value on the slider.
6.  **Run Simulations:**
    1. Simulate Noise: From the dashboard screen, the simulate noise button will show high acceleration variance. You can observe the value changing on the logic screen graph and you will see the "Noise Filter" indicator illuminate red.
    2. Simulate Takeoff: From the dashboard screen, the takeoff logic simulation button will start with 30 seconds of ~9.8m/s^2 of acceleration. After 30 seconds you will observe 20 seconds of ~10.20m/s^2 of acceleration to simulate the takeoff roll (accelerating down the runway). Finally, you will observe 10 seconds of ~12.2m/s^2 of acceleration to simulate liftoff. You can observe the changing values on the logic screen graph and the first three indicators should illuminate green. You will also see a "Flight Confirmed" banner below the graph when finished. Upon takeoff confirmed you will also get a notification to enable airplane mode, and your screen brightness will dim (view this in control center). 
       

## Limitations

* To avoid pushing API keys and fetching issues we decided to use a few hard-coded airport locations to use for the virtual sensor check.
* The emulator does not have the means to simulate the right acceleration values over time that correspond to the takeoff of an airplane. For grading purposes, we have included simulation buttons that inject sensor data to the detection algorithm.
* While we originally wanted to turn on Airplane Mode for the user automatically, Android does not allow applications to change that setting. So we have used a push notification to prompt the user instead.

## Resources

*   **flyDetect Paper:** https://www.mdpi.com/1424-8220/24/18/6158
*   **Screen Brightness Tutorial:** https://www.geeksforgeeks.org/android/how-to-increase-decrease-screen-brightness-in-steps-programmatically-in-android/

