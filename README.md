<p align="center">
  <img src="docs/logo.png" alt="Material Worlds FOSS logo" width="128">
</p>

# Material Worlds FOSS

Free and open-source Android wallpapers of floating low-poly islands, with a sky that follows the real sun and the real weather. Licensed under GPL-3.0-or-later. No ads, no trackers, no Google Play Services, no API keys.

## Inspiration: Material Islands

This project exists because of **[Material Islands](https://www.phonearena.com/news/Spotlight-Material-Islands-is-one-of-the-best-minimalistic-live-wallpapers-weve-seen_id85969)** by Jenny Hanell. Its idea of minimal, paper-cut floating islands whose palette shifts with the time of day is the direct inspiration for this app, and the look of these wallpapers owes it a great deal. Material Worlds FOSS is an independent implementation written from scratch in Kotlin. It is not affiliated with, endorsed by, or derived from the code or assets of Material Islands. If you like this style, please look at the original too.

## Previews

All twelve worlds, rendered at midday with clear weather:

![All twelve worlds](docs/previews_all_worlds.png)

One world (Emerald Forest) under different times of day and weather:

![Emerald Forest across times of day and weather](docs/preview_conditions.png)

## Features

- **Twelve original islands**: Emerald Forest, Alpine Peaks, Tropical Atoll, Red Mesa, Minimal Citadel, Volcanic Peak, Arctic Glacier, Solstice Lighthouse, Sakura Shrine, Astral Oasis, Monet Monolith, Autumn Mill.
- **Real solar cycle**: sunrise, noon and sunset follow your location (offline NOAA algorithm, refined with Open-Meteo daily data), driving sky colors, lighting and the sun and moon arc.
- **Real weather** via [Open-Meteo](https://open-meteo.com/) (no API key): clear, cloudy, fog, drizzle, rain, snow and thunderstorms, with wind-aware rain and lightning. Location comes from the AOSP `LocationManager` or from a manual city search, so GPS permission is optional. Weather can also be fixed manually.
- **Material You (Monet)**: system colors can be applied separately to auroras, glows and particles, water and clouds, and island vegetation. Other palettes are included (Nordic Frost, Synthwave, Solar Amber, Matcha Zen, custom seed color).
- **Any screen shape**: layout adapts to 1:1, 3:2, 16:9, 20:9 and 21:9 slabs, tablets and landscape without cropping or distortion.
- **Two modes**:
  - Live wallpaper (`WallpaperService`) at 15, 30 or 60 FPS, with parallax and native `WallpaperColors`, idle while the screen is off.
  - Static wallpaper that refreshes periodically with the current weather and sun phase, at no continuous battery cost. PNG export at several aspect ratios is included.

## Install

Download the APK from the [Releases](../../releases) page. Requires Android 8.0 (API 26) or later. The current release is a debug build signed with a debug key.

## Build

```bash
./gradlew testDebugUnitTest assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/MaterialWorldsFOSS-1.2.0-debug.apk`. To sign a release build, create `keystore.properties` (ignored by git) with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`, then run `./gradlew assembleRelease`.

## Credits

The app was co-authored with Gemini Orchestrator (Neon, Carbon and Opus). The repository packaging, previews and release notes were prepared with Claude.

## License

GPL-3.0-or-later. See [LICENSE](LICENSE).
