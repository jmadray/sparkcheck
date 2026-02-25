# SparkCheck 🔧

**Instant trip evaluation for Spark Driver.** No more mental math under pressure.

SparkCheck runs in the background and automatically analyzes Spark delivery offers as they appear. A floating bubble tells you whether to **TAKE**, **SKIP**, or **MAYBE** — with $/hour, $/mile, and net pay after gas.

## How It Works

1. Enable the accessibility service (one-time setup)
2. Grant overlay permission (one-time setup)
3. Open Spark and drive — SparkCheck monitors automatically
4. When an offer appears, a verdict bubble overlays the screen:
   - 🟢 **TAKE** — meets your thresholds
   - 🟡 **MAYBE** — borderline, your call
   - 🔴 **SKIP** — below your standards
5. Tap the bubble to dismiss

## What It Parses

From the Spark offer screen:
- **Pay estimate** ($33.75)
- **Stops, miles, time** (2 stops • 24.2 miles • 1 hr, 3 mins)
- **Trip type** (Shopping vs Pickup)
- **Drop-off count**
- **Tags** (Express Shopping, 40-50 lb item)
- **Store name**

## Smart Evaluation

- Calculates **$/hour** and **$/mile** after gas costs
- Adds **time buffer for Shopping trips** (Spark underestimates in-store time)
- Warns about **heavy items** and **Express Shopping** time pressure
- Notes **multi-dropoff** trips
- Configurable thresholds for min $/hour and $/mile
- Gas cost based on your vehicle's MPG and local gas price

## Settings

- Min $/hour (default: $15.00)
- Min $/mile (default: $0.50)
- Vehicle MPG (default: 25.0)
- Gas price per gallon (default: $3.00)

## Requirements

- Android 8.0+ (API 26)
- Accessibility service permission
- Overlay (draw over other apps) permission

## Building

Open in Android Studio and build, or:

```bash
./gradlew assembleDebug
```

APK will be at `app/build/outputs/apk/debug/app-debug.apk`

## Tech Stack

- Kotlin
- Jetpack Compose (main UI)
- Android Accessibility Service (screen reading)
- WindowManager overlay (floating bubble)
- SharedPreferences (settings)

---

Built by Ratchet 🔧 for Candice.
