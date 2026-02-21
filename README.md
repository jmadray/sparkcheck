# SparkCheck

**Automatically evaluate Spark delivery offers and make smart decisions**

SparkCheck is a native Android app that uses Android's Accessibility Service to read Spark's offer screen and display a floating overlay with a verdict: take it or skip it. Never miss a good offer or waste time on bad ones again.

![SparkCheck Logo](https://img.shields.io/badge/SparkCheck-v1.0-green)
![Android](https://img.shields.io/badge/Android-API%2026+-brightgreen)
![Kotlin](https://img.shields.io/badge/Kotlin-100%25-purple)

## What SparkCheck Does (Simple Terms)

SparkCheck is your personal delivery offer evaluator. Here's what it does:

1. **Watches the Spark app** - Monitors for new delivery offers automatically
2. **Reads the details** - Extracts pay, miles, and estimated time from each offer
3. **Does the math** - Calculates your actual $/hour and $/mile after gas costs
4. **Shows you the verdict** - Displays a floating bubble with:
   - 🟢 **TAKE** - This offer meets your standards
   - 🟡 **MAYBE** - Borderline offer, your judgment call
   - 🔴 **SKIP** - Not worth your time and gas

No more mental math while deciding on offers. SparkCheck does it instantly and shows you exactly what each trip is worth to you.

## How It Works Technically

SparkCheck uses Android's Accessibility Service framework to monitor the Spark driver app. Here's the technical flow:

### Core Architecture

```
┌─────────────────┐    ┌──────────────────┐    ┌─────────────────┐
│   Spark App     │    │ Accessibility    │    │ Overlay Service │
│                 │────│ Service          │────│                 │
│ (Offer Screen)  │    │                  │    │ (Verdict Bubble)│
└─────────────────┘    └──────────────────┘    └─────────────────┘
                                │
                                ▼
                       ┌──────────────────┐
                       │ Trip Evaluator   │
                       │                  │
                       │ • Parse offer    │
                       │ • Calculate $/hr │
                       │ • Apply thresholds│
                       │ • Generate verdict│
                       └──────────────────┘
```

### Key Components

1. **SparkAccessibilityService** - Monitors Spark app for `TYPE_WINDOW_CONTENT_CHANGED` events
2. **SparkScreenParser** - Extracts offer data from accessibility node tree using regex patterns
3. **TripEvaluator** - Business logic for calculating metrics and applying user thresholds
4. **OverlayService** - Floating bubble using `TYPE_APPLICATION_OVERLAY` window type
5. **PreferencesManager** - SharedPreferences wrapper for user settings

### Parsing Strategy

The app searches for common patterns in accessibility text:
- **Pay**: `$XX.XX` patterns
- **Miles**: `XX.X miles` or `XX.X mi` patterns  
- **Time**: `XX min` or `X hr XX min` patterns

*Note: Parsing logic includes TODOs for screen layout specifics once the actual Spark UI is analyzed.*

### Calculation Logic

```kotlin
gasCost = (miles * 2) / vehicleMPG * gasPricePerGallon  // Round trip
netPay = grossPay - gasCost
netDollarsPerHour = netPay / (estimatedMinutes / 60.0)
dollarsPerMile = grossPay / miles

verdict = when {
    netPay <= 0 -> SKIP
    netDollarsPerHour < (minDollarsPerHour * 0.8) -> SKIP
    dollarsPerMile < (minDollarsPerMile * 0.8) -> SKIP
    netDollarsPerHour >= minDollarsPerHour && dollarsPerMile >= minDollarsPerMile -> TAKE
    else -> MARGINAL
}
```

## Setup & Build Instructions

### Prerequisites

- **Android Studio** Electric Eel (2022.1.1) or later
- **Android SDK** with API level 34
- **Kotlin** 1.9.10+
- **Gradle** 8.2+

### Build Steps

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd sparkcheck
   ```

2. **Open in Android Studio**
   - Launch Android Studio
   - Click "Open an Existing Project"
   - Navigate to the `sparkcheck` directory
   - Click "OK"

3. **Sync Gradle**
   - Android Studio should automatically prompt to sync
   - If not, click "Sync Now" in the yellow banner
   - Wait for dependencies to download

4. **Build the project**
   ```bash
   ./gradlew build
   ```

5. **Install on device**
   ```bash
   ./gradlew installDebug
   ```

### Manual Installation Steps

1. **Enable Unknown Sources** (if installing APK)
   - Settings → Security → Unknown Sources → Enable

2. **Grant Overlay Permission**
   - Settings → Apps → SparkCheck → Display over other apps → Allow

3. **Enable Accessibility Service**
   - Settings → Accessibility → SparkCheck → Turn On
   - Confirm "OK" in the dialog

4. **Configure your thresholds**
   - Open SparkCheck app
   - Tap "Settings" 
   - Set your minimum $/hour, $/mile, MPG, and gas price

## Current Status and Roadmap

### ✅ Completed (v1.0)

- [x] Complete project structure with Gradle Kotlin DSL
- [x] Material Design 3 UI with Compose
- [x] Accessibility service framework
- [x] Overlay service with floating bubble
- [x] Trip evaluation logic with gas cost calculations
- [x] User preferences with validation
- [x] Permission handling (overlay + accessibility)
- [x] Clean architecture with separation of concerns

### 🚧 TODO (Future Versions)

#### v1.1 - Screen Parsing Refinement
- [ ] **Analyze actual Spark UI** - Install Spark driver app and analyze accessibility tree
- [ ] **Refine parsing patterns** - Update regex and node traversal for accurate data extraction
- [ ] **Add package name detection** - Auto-detect correct Spark package name
- [ ] **Handle UI variations** - Support different screen layouts and offer formats

#### v1.2 - Enhanced Features  
- [ ] **Offer history** - Track and store evaluated offers for analysis
- [ ] **Statistics dashboard** - Show acceptance rate, average earnings, etc.
- [ ] **Smart notifications** - Alert for unusually good offers
- [ ] **Batch evaluation** - Handle multiple simultaneous offers

#### v1.3 - Advanced Logic
- [ ] **Dynamic thresholds** - Adjust standards based on time of day, day of week
- [ ] **Market analysis** - Factor in demand/supply for smarter decisions  
- [ ] **Route optimization** - Consider traffic and optimal delivery routes
- [ ] **Integration testing** - Comprehensive testing with live Spark app

### 🐛 Known Limitations

1. **Screen parsing is placeholder** - Current parsing logic is generic and needs refinement for actual Spark UI
2. **Package name assumption** - May need adjustment based on actual Spark driver app package
3. **UI variations** - Spark may update their interface, requiring parser updates
4. **Network dependency** - Doesn't account for real-time traffic or delivery complications

### 🏗️ Technical Debt

- Add comprehensive unit tests for evaluation logic
- Implement integration tests with mock accessibility events  
- Add error handling for malformed accessibility data
- Optimize battery usage of accessibility service
- Add telemetry for parsing success rates

## Project Structure

```
sparkcheck/
├── app/
│   ├── build.gradle.kts              # App module dependencies
│   └── src/main/
│       ├── AndroidManifest.xml       # App permissions and components
│       ├── java/com/ratchet/sparkcheck/
│       │   ├── SparkCheckApp.kt      # Application class
│       │   ├── service/              # Background services
│       │   │   ├── SparkAccessibilityService.kt  # Monitors Spark app
│       │   │   └── OverlayService.kt             # Floating verdict bubble
│       │   ├── model/               # Data classes and business logic
│       │   │   ├── TripOffer.kt     # Trip offer data structure
│       │   │   └── TripEvaluator.kt # Evaluation algorithms
│       │   ├── ui/                  # User interface
│       │   │   ├── MainActivity.kt   # Setup and status screen
│       │   │   ├── SettingsActivity.kt # Threshold configuration
│       │   │   └── theme/Theme.kt    # Material Design theme
│       │   └── util/                # Helper utilities
│       │       ├── SparkScreenParser.kt   # Screen parsing logic
│       │       └── PreferencesManager.kt # Settings storage
│       └── res/                     # Android resources
│           ├── layout/              # XML layouts
│           ├── values/              # Strings, colors, themes
│           ├── drawable/            # Vector graphics and backgrounds
│           └── xml/                 # Accessibility service config
├── build.gradle.kts                 # Project-level build configuration
├── settings.gradle.kts              # Gradle settings
├── gradle.properties               # Build properties
└── README.md                       # This file
```

## Contributing

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/amazing-feature`
3. Commit your changes: `git commit -m 'Add amazing feature'`
4. Push to the branch: `git push origin feature/amazing-feature`
5. Open a Pull Request

### Development Guidelines

- Follow Kotlin coding conventions
- Add unit tests for new features
- Update README.md for significant changes
- Test with actual Spark app when possible

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Disclaimer

SparkCheck is an independent tool and is not affiliated with, endorsed by, or connected to Walmart, Spark, or any related companies. Use at your own discretion and in accordance with Spark's Terms of Service.

## Support

For questions, issues, or feature requests:
- Open an issue on GitHub
- Check existing issues before creating new ones
- Include device info and Android version for bug reports

---

**Made with ❤️ for Spark drivers who want to make smarter delivery decisions**