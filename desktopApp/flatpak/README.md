# Linux Flatpak development build

This is an experimental way to test the desktop app on Linux, including ARM64
postmarketOS phones. It is not a release or a Flathub submission. The JVM code can
be compiled on macOS; the native dependencies and Java runtime must match the
Linux target.

## Stage the app

With the project's normal Java and Android SDK prerequisites installed, run from
the repository root:

```sh
./gradlew -I desktopApp/flatpak/stage.gradle :desktopApp:stageFlatpak -PflatpakArch=arm64
```

Use `-PflatpakArch=x64` for x86-64 Linux. The output is
`desktopApp/build/flatpak/app`. Re-running staging replaces the app files while
preserving an existing `files/jre` directory. The init script changes runtime
dependency selection for this invocation only; do not use it for normal host
launches or packaging.

Place a Linux glibc Java 25 runtime for the target architecture at
`desktopApp/build/flatpak/app/files/jre`, with `bin/java` directly below it.
Use a trusted distribution and verify its checksum. The runtime needs `java.desktop`,
`java.prefs`, `jdk.unsupported`, and `jdk.security.auth`; a full Java 25 JRE or
JDK also works.

## Install on Linux

Copy the staged directory, including the Java runtime, to `app` in a working
directory on the Linux device. Install Flatpak and the matching Freedesktop 25.08
runtime first. Then run in that working directory:

```sh
flatpak build-finish app
flatpak build-export repo app
flatpak remote-add --user --if-not-exists --no-gpg-verify streetcomplete-dev "$PWD/repo"
flatpak install --user streetcomplete-dev de.westnordost.streetcomplete.desktop
flatpak run de.westnordost.streetcomplete.desktop
```

The unsigned local remote is only for development. For subsequent builds, replace
the staged files, export again, and use `flatpak update --user
de.westnordost.streetcomplete.desktop`. Do not run `build-finish` a second time on
an already finalized directory. Close running app instances before updating.

To uninstall:

```sh
flatpak uninstall --user de.westnordost.streetcomplete.desktop
```

## Packaging details and limitations

- MapLibre Compose `0.22.0` ships a unified Linux native runtime supporting both
  Vulkan and OpenGL; Vulkan renders at native scale on Turnip (Adreno 630).
- Display density is read lazily from Compose (`LocalDensity`) rather than AWT's
  `GraphicsEnvironment`, avoiding `libawt_xawt.so` forcing GTK onto X11/XWayland.
  The Flatpak uses `sockets=wayland;fallback-x11;pulseaudio;`.
- Java preferences are rooted in `$XDG_CONFIG_HOME` so onboarding, settings, and
  other preferences survive sandbox restarts. Databases use FileKit's persistent
  application data directory.
- Location uses the XDG Location portal. GeoClue must be available and system
  location services enabled. A GTK portal fallback can disable location via
  `org.gnome.system.location enabled`, even in Plasma Mobile. Enabling it is an
  explicit user/system setting, not something this launcher changes.
- Known upstream issues on Phosh / Phoc (wlroots):
  - Startup location portal initialization currently triggers a fatal Wayland
    `zxdg_exporter_v2.export_toplevel` protocol error on unmapped Nucleus windows
    (tracked in maplibre/maplibre-compose#2167).
  - GTK3 draws a 48dp client-side titlebar on Wayland when `undecorated = false`
    because Phoc advertises client-side decorations by default.
- Permission approval does not guarantee a precise GPS fix. Wi-Fi/IP positioning
  can be coarse; modem/GNSS support and satellite reception are separate issues.
- Location recovery after services/permission changes and automatic on-screen
  keyboard appearance need further investigation.

Tested on a OnePlus 6 with postmarketOS v26.06, Phosh (Wayland, 3× scale,
Turnip Adreno 630 Vulkan), Freedesktop 25.08, and Temurin Java 25. The x86-64
path has not been tested on a device.
