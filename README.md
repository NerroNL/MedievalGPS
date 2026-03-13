# MedievalGPS

An Android app that tells you the **medieval name** of your current location, down to neighbourhood level.

## How it works

1. **GPS** – The app fetches your current coordinates using the Android Fused Location Provider.
2. **Reverse geocoding** – Coordinates are sent to the [Nominatim](https://nominatim.openstreetmap.org/) (OpenStreetMap) API, which returns the modern place name at neighbourhood/suburb granularity.
3. **Medieval lookup** – The modern place name and coordinates are sent to the [Claude API](https://www.anthropic.com/) with a historian prompt. Claude returns the historical/medieval name of that area and a short explanatory note.

## Setup

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or newer
- Android SDK 34
- A Claude API key from [console.anthropic.com](https://console.anthropic.com)

### Build

```bash
git clone https://github.com/NerroNL/MedievalGPS.git
cd MedievalGPS
# Open in Android Studio and run, or:
./gradlew assembleDebug
```

### Configure your API key

On first launch, tap the **menu (⋮) → Settings** and paste your Claude API key (`sk-ant-…`). The key is stored locally in `SharedPreferences` and never transmitted except to `api.anthropic.com`.

## Project structure

```
app/src/main/
├── java/com/medievalgps/
│   ├── MainActivity.kt          # Main screen – permissions, UI updates
│   ├── ApiKeyActivity.kt        # Settings screen – save Claude API key
│   ├── MedievalGpsViewModel.kt  # Orchestrates location → geocode → Claude
│   ├── MedievalGpsApp.kt        # Application subclass
│   └── api/
│       ├── NominatimService.kt  # Retrofit client for OSM Nominatim
│       └── ClaudeService.kt     # OkHttp client for Anthropic Messages API
└── res/
    ├── layout/                  # activity_main, activity_api_key
    ├── values/                  # strings, colors, themes
    ├── drawable/                # ic_castle, ic_location vector drawables
    ├── menu/                    # main_menu (Settings overflow item)
    └── xml/                     # network_security_config
```

## Permissions

| Permission | Purpose |
|---|---|
| `ACCESS_FINE_LOCATION` | High-accuracy GPS fix |
| `ACCESS_COARSE_LOCATION` | Fallback coarse location |
| `INTERNET` | Nominatim + Claude API calls |

## Privacy

- Location data is sent to Nominatim (OpenStreetMap) for reverse geocoding and to Anthropic for the medieval name lookup.
- No data is stored on any server operated by this app.
- Your API key is stored locally on-device only.

## License

MIT
