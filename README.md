# Theme Switch

A plugin for JetBrains IDEs that switches between a light and a dark theme on its own, based on
where you are and the local time. You get the light theme between sunrise and sunset and the dark
theme for the rest of the day.

## Features

- **Follows the real sun.** Day and night come from the sun's position at your location, worked out
  locally. This also works where the sun doesn't set or rise for weeks (polar day and polar night).
- **You choose the themes.** Pick any installed theme for the day and any for the night. If you don't
  pick one, the IDE's default light and dark themes are used.
- **Your manual choice is kept.** The plugin only switches at sunrise and sunset. If you change the
  theme by hand, it stays until the next sunrise or sunset.
- **Three location modes:**
  1. **Set manually**: enter latitude and longitude yourself.
  2. **Detect automatically once**: the location is found the first time and then kept.
  3. **Detect automatically on every IDE start up**: if detection fails, the last known location is used.
- **Works offline** once the location is known.
- **Can follow your system instead.** If another program already switches your system between light
  and dark, choose **Switch by: System's light / dark preference** and the IDE follows it. On Windows
  the switch is instant; on macOS and Linux (GNOME `color-scheme`) it is checked every minute.
- **Switch right now.** Press <kbd>Shift</kbd> <kbd>Shift</kbd> and run **Switch to Light Theme Now**
  or **Switch to Dark Theme Now**. The theme stays until the next automatic switch.

## Installation

1. Download `theme-switch-<version>.zip` from [Releases](../../releases), or [build it yourself](#building).
2. In the IDE, open **Settings | Plugins | ⚙ | Install Plugin from Disk...** and select the zip.
3. Restart the IDE.

Requires a JetBrains IDE **2026.2 or newer** (build 262+).

## Usage

Open **Settings | Appearance & Behavior | Theme Switch**.

| Setting           | Description                                                           |
|-------------------|-----------------------------------------------------------------------|
| Switch theme...   | Turns automatic switching on or off                                   |
| Switch by         | Sunrise and sunset at your location, or the system's light / dark preference |
| Location          | How your location is found (manual / detect once / detect on start up) |
| Latitude          | Degrees, north is positive (e.g. `50.0755`)                           |
| Longitude         | Degrees, east is positive (e.g. `14.4378`)                            |
| Detect Now        | Fills in the coordinates from your public IP address                  |
| Day / Night theme | The theme used during the day / night                                 |

Below the settings you can see today's sunrise and sunset times for your location and whether it
is day or night right now.

> **Note:** The plugin turns off **Sync with OS** in the Appearance settings when it switches
> themes. Otherwise the IDE would switch the theme straight back.

## How it works

- Every minute, the plugin works out how high the sun is above the horizon. It uses a simplified
  NOAA formula that is accurate to about 0.01°. Above −0.833° counts as day; that angle includes the
  sun's size and how the atmosphere bends its light.
- When it changes from day to night (or back), the matching theme is applied together with its
  editor color scheme.
- Sunrise and sunset times in the settings are found by checking the sun's height minute by minute
  across the day.

## Privacy

Location detection is optional. If you turn it on, your public IP address is sent to
[ipapi.co](https://ipapi.co), with [ipwho.is](https://ipwho.is) as a fallback. Nothing else is sent.
City-level accuracy is enough, because sunrise moves by only about 4 minutes per degree of longitude.
If you don't want any network requests, choose **Set manually**.

## Building

Requirements: JDK 25 or newer.

Run the tests and build the plugin zip (it ends up in `build/distributions/`):

```shell
./gradlew test buildPlugin
```

Start a test IDE with the plugin installed:

```shell
./gradlew runIde
```

On Windows `cmd`, use `gradlew.bat` instead of `./gradlew`. In the IDE's Gradle tool window
(Execute Gradle Task), enter only the task names, e.g. `test buildPlugin`.

Build settings in `gradle.properties`:

| Property               | Description                                                                         |
|------------------------|-------------------------------------------------------------------------------------|
| `platformVersion`      | IntelliJ IDEA version to compile against (downloaded if needed)                     |
| `platformLocalPath`    | Path to an installed IDE. If it exists, it is used instead of downloading `platformVersion` |
| `javaToolchainVersion` | Installed JDK to compile with. The output still targets Java 25                     |

## Project structure

```
src/main/java/com/captsiro/themeswitch/
├── ThemeSwitcher.java         # app service: checks every minute and applies themes
├── ThemeSwitchStartup.java    # finds the location and starts the switcher when the IDE starts
├── Themes.java                # lists installed themes and applies one
├── PhaseSource.java          # sun or system preference decides day / night
├── actions/                   # "Switch to Light / Dark Theme Now" actions
├── system/                    # reads the system's light / dark preference
├── location/                  # Location, LocationMode, IP-based LocationDetector
├── settings/                  # saved settings + settings page
└── solar/                     # sun position and sunrise / sunset calculation
```

## License

[MIT](LICENSE)
