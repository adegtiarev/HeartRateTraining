# Heart Rate Training

Heart Rate Training is an Android app for recording rides with a Bluetooth chest strap. It shows live heart rate over a map in the color of your current zone, records while the phone is locked and keeps saved rides in local History.

Initial development is complete. Feedback from rides guides bug fixes and improvements. You can build the app from the source in this repository. [Build instructions](#run-the-app)

## Workout preview

| Workout in progress | Workout history | Workout results |
| :---: | :---: | :---: |
| [![Home showing 141 BPM in zone 3 during recording](docs/screenshots/home.png)](docs/screenshots/home.png) | [![History with the 48-minute interval ride at the top](docs/screenshots/workout-history.png)](docs/screenshots/workout-history.png) | [![Four intervals on the heart rate chart and time in all five zones](docs/screenshots/workout-results.png)](docs/screenshots/workout-results.png) |

This simulated 48-minute ride includes a warm-up, four intervals and a cool-down. The first entry in History opens the results shown here. The ride averaged 135 BPM and peaked at 167 BPM.

## Try live heart rate

Put on the strap, open the app and grant access to nearby devices. Android 10 and 11 request location access for discovery. Tap **Find chest strap** and choose your device. Home shows live BPM as soon as the first measurement arrives. A dash appears if readings stop or the sensor reports poor contact. The app remembers the last working strap and looks for it on the next launch.

If the connected strap reports its battery level, Home shows the percentage next to its name. Below 10%, the percentage blinks twice per second. Disconnecting the strap clears the battery reading.

Home shows the pulse and zone in a circular dial. Turn the phone sideways to keep the dial centered on the left and the strap controls and workout actions together on the right.

Select **Keep screen on** to keep the display awake while Home or the floating pulse window is visible. The phone uses its usual screen timeout when you clear the checkbox or leave Home with the overlay hidden. You can still lock the phone with the power button. The checkbox is off by default, and the app remembers your choice.

**Disconnect** releases the strap for the rest of the current visit. Use **Connect** to reconnect manually or **Choose another strap** to select a replacement. Open **Settings** to choose zone colors or fill in your rider profile, including before pairing a strap. The interface is available in English (default), Russian and Spanish.

## Record and review a ride

Tap **Start workout** on Home. The pulse dial shows the recording status and active time below the live reading. The start button changes to **Pause**, and the overlay control appears beside it. You can visit History or Settings during a ride. The workout notification brings you back to Home. On Android 13 and later you can decline notification permission and continue recording. A first ride with unconfigured zones still records pulse and time.

**Pause** freezes the timer and recording while live BPM stays visible. **Resume** continues the same ride. A lost signal leaves the active timer running and creates a break in the chart. From Pause, choose **Finish** to review average and maximum BPM, the timeline and time in each zone. Average BPM is the arithmetic mean of recorded readings. Percentages use the observed time assigned to zones. The ride keeps the boundaries and colors captured at Start.

**Save** adds the ride to **History**. Each row shows its date, active duration and average BPM. Tap any row to reopen its results. **Discard** removes the draft and its readings. If Android stops the app during a ride, the next launch offers the same choices for the captured portion.

In portrait, the History card shows the two measurements below the start date and time. In landscape, the date, active duration and average BPM line up in columns for comparison across rides.

## See your pulse over a map

Start a workout on Home and tap **Show overlay**. The first time, tap **Open settings** and allow the app to display over other apps. If Android shows a list, select Heart Rate Training. Return to Home, then open your navigator. The circular dial shows live BPM in the same bold digits as Home. A thin rim frames the current zone's color. TalkBack can read the BPM and zone together. [See the dial over Google Maps](docs/screenshots/workout-overlay.png)

The window first opens in the upper-right corner with large digits. Drag it with one finger to leave your map controls clear. Double-tap to enlarge the dial and its digits by 10%, up to half the available screen width. Further double-taps leave the size as it is. Spread two fingers on the dial to enlarge it beyond that limit if space allows, or pinch to shrink it. The app remembers the position and size when you hide the window, start another workout or restart the app. Rotating the phone keeps the window in the same relative part of the screen.

Touch and hold the dial over your navigator to bring the current workout to the foreground. Recording continues until you tap **Pause**. If the ride is already paused, **Resume** and **Finish** are available.

If the ride began with unconfigured zones, the digits appear on black. A white dash on black means the app is waiting for a fresh reading. The window keeps showing live pulse during Pause. To hide it, open Home and tap **Hide overlay**. Recording continues. **Finish** removes the window, and each new ride starts with it hidden.

When the strap battery drops below 10%, the overlay alternates between its usual background and white twice per second. A white zone alternates with black so the warning stays visible. The digits keep their contrast in both phases. At 10% or higher the background stays steady.

## Rider workflow

1. **Put on the strap and open the app.** On first use, choose the strap from nearby devices and connect it to the phone. On later launches, the app looks for the remembered strap and connects automatically when it is available. You can also disconnect it manually. The app uses the standard Bluetooth Low Energy Heart Rate Service and has been tested with the Coospo H9Z. [Bluetooth Heart Rate Service](https://www.bluetooth.com/specifications/specs/heart-rate-service-1-0/) · [Coospo H9Z](https://www.coospo.com/products/h9z-chest-heart-rate-monitor)
2. **Check your pulse on Home.** Before you start recording, the home screen shows a large heart rate reading in beats per minute (BPM). The screen background takes the color of your current zone. A large **Start workout** button is the main action. **History** opens the list of saved workouts. **Settings** opens your zone boundaries, colors and optional rider profile.
3. **Start the workout.** Home keeps the pulse dial, strap panel and navigation in place. Recording continues while another app is in front or the screen is off. Enable the optional overlay to see BPM over the navigator. [Overlay controls](#see-your-pulse-over-a-map)
4. **Pause, then resume or finish.** Home keeps showing live BPM during **Pause** and freezes the active timer. **Resume** continues recording into the same workout. **Finish** ends the workout and opens its results. A lost signal leaves the timer running during recording. The overlay shows a dash on a black background until fresh readings return.
5. **Review the results and choose Save or Discard.** See the heart rate timeline, the zones reached and time in each zone before deciding. **Save** adds the workout to History in the local database. **Discard** removes the draft and its readings.

## Zone colors

Open **Settings** on Home. The table shows each zone's color, start and end. Enter the starting BPM of zones 2 through 5. The previous row's end updates as you type. Zone 1 starts at zero, and the ∞ symbol marks zone 5's open end.

To fill in all four starts at once, open **Calculate thresholds** below the table. Enter a known maximum heart rate or an adult age, then tap **Apply to draft**. For age, the app estimates maximum heart rate using `208 − 0.7 × age`. It calculates thresholds at 60%, 70%, 80% and 90% of the maximum and keeps the colors you picked. For example, a maximum of 180 gives thresholds of 108, 126, 144 and 162 BPM. Exactly 126 BPM belongs to zone 3. [Tanaka study](https://pubmed.ncbi.nlm.nih.gov/11153730/) · [Five-zone percentages](https://support.polar.com/e_manuals/polar-360/polar-360-flow-user-manual-english/heart-rate-zones.htm)

The default palette runs from the lowest to the highest intensity.

| Zone | 1 | 2 | 3 | 4 | 5 |
| --- | --- | --- | --- | --- | --- |
| Background | Gray | Green | Blue | Orange | Red |

Tap a color to select a swatch or enter a six-digit RGB value. **Save** applies all four boundaries and five colors together. **Cancel** discards your edits. Home stays neutral until you save your zones. With a fresh reading, Home shows the zone number and fills the screen with its saved color. Before a workout, saving settings updates the dial immediately. During a workout, the dial and overlay use the configuration captured at Start. When the signal expires, Home returns to a neutral background and a dash. Settings survive a restart.

## Estimated calories

In **Settings**, scroll below the zones to **Rider profile**. Enter your sex, age in whole years (18 or older) and weight in kilograms, then tap **Save**. You can save a profile with the zones section empty. Each new ride captures the profile at Start, so its results reflect the weight you entered for that ride. To turn estimates off for future rides, tap **Clear profile** and **Save**.

**Workout results** shows an estimate of total calories burned, including resting energy, for the portion of active time with usable pulse data. The app uses the Keytel equation for aerobic exercise and adds up the energy between consecutive positive readings less than five seconds apart. Pauses and signal loss break the calculation. The time below the estimate shows how much of the ride contributed a positive estimate. When there is too little data, Results says so. Rides started with an empty profile, including rides saved before this feature, show their usual pulse and time statistics. [Keytel et al., Journal of Sports Sciences](https://pubmed.ncbi.nlm.nih.gov/15966347/)

## Run the app

Open the project root in Android Studio and sync Gradle. The current app module supports Android 10 (API 29) and later. Use the compile SDK configured in the [app build file](app/build.gradle.kts) and the JDK selected by the [Gradle daemon toolchain](gradle/gradle-daemon-jvm.properties). Select the `app` run configuration and a device or emulator.

To build a debug APK and run the local unit tests on Windows, use the Gradle wrapper from the project root.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

On macOS or Linux, run `./gradlew assembleDebug testDebugUnitTest`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Project documents

The step documents preserve the original implementation and test procedures for reference.

- [Implementation record](IMPLEMENTATION_PLAN.md) — completed milestones and verification results.
- [Step 1 — Connect a chest strap and display live heart rate](docs/step-01-live-heart-rate.md) — implementation sequence and checks for the first working sensor connection.
- [Step 2 — Configure heart rate zones](docs/step-02-heart-rate-zones.md) — zone rules, settings and verification.
- [Step 3 — Record a workout](docs/step-03-record-workout.md) — background recording, draft recovery and ride verification.
- [Step 4 — Ride with the heart rate overlay](docs/step-04-workout-overlay.md) — overlay behavior, permission flow and cross-app verification.
- [Contributor and agent instructions](AGENTS.md) — architecture, language conventions and verification.

## License

The project's original code and documentation are in the public domain under The Unlicense. Anyone may use, modify, sell and redistribute them for any purpose, without attribution. The Gradle Wrapper and third-party libraries carry their own licenses. [License text](LICENSE)

Home and History include Rubik and IBM Plex Mono under the SIL Open Font License. [Rubik license](app/src/main/assets/licenses/Rubik-OFL.txt) · [IBM Plex Mono license](app/src/main/assets/licenses/IBM-Plex-Mono-OFL.txt)
