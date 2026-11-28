🌐 **English** | [Italiano](README.it.md)

# <img src="src/main/resources/net/suppressio/lcdtray/icons/lcdtray-64.png" width="40" alt=""> LCDtray

A small Linux desktop app to manage an [LCDproc](https://lcdproc.org) display: start and stop the `LCDd` service and the `lcdproc` client, and choose which information screens (CPU, memory, disks, clock, ...) appear on the LCD, without editing `/etc/lcdproc.conf` by hand.

- English and Italian interface (follows the system language).
- Lives in the system tray: closing the window keeps it running, *Exit* is in the tray menu.
- Can start itself at login, with a checkbox.

---

## Install

You need `lcdproc` (LCDd and the `lcdproc` client: `sudo apt install lcdproc` on Debian/Ubuntu) and a desktop session (X11 or Wayland) with a polkit agent, which KDE and GNOME already run.

Download from [Releases](https://github.com/suppressio/LCDtray/releases):

- **`lcdtray_<version>_amd64.deb`** (recommended): includes its own Java runtime, installs under `/opt/lcdtray` and adds a menu entry.

  ```bash
  sudo apt install ./lcdtray_<version>_amd64.deb
  ```

- **`lcdtray-<version>.jar`**: a single jar for any Linux x86_64 system with Java 11 or later: `java -jar lcdtray-<version>.jar`. To add a menu entry by hand:

  ```bash
  mkdir -p ~/.local/share/applications ~/.local/share/icons/hicolor/256x256/apps
  unzip -p /path/to/lcdtray-<version>.jar net/suppressio/lcdtray/icons/lcdtray-256.png \
    > ~/.local/share/icons/hicolor/256x256/apps/lcdtray.png
  cat > ~/.local/share/applications/lcdtray.desktop <<EOF
  [Desktop Entry]
  Type=Application
  Name=LCDtray
  Comment=GUI for LCDd/LCDproc
  Exec=java -jar /path/to/lcdtray-<version>.jar
  Icon=$HOME/.local/share/icons/hicolor/256x256/apps/lcdtray.png
  Terminal=false
  Categories=System;
  EOF
  ```

## Usage

The window has three tabs.

**Status**
- **LCDd service**: whether the systemd service is running and enabled at boot, since when, with *Start*, *Stop* and *Restart*.
- **lcdproc client**: the program that actually draws the screens on the LCD. It runs as a systemd user service (`lcdtray-client.service`), so it keeps running when LCDtray is closed. A start/stop button, and *Start the client automatically at login*: with it the LCD shows its screens after boot without opening LCDtray. A client started outside LCDtray is shown as such, and *Start* takes it over.
- **Startup**: launch LCDtray automatically at login.
- **Active modules**: turn the *lcdproc Client* and *Custom Client* tabs on or off; LCDtray remembers the choice.

**lcdproc Client**
- One checkbox per screen (CPU, SMP CPU, CPU graph, load, memory, process size, disk, network interfaces, battery, time and date, clocks, uptime, about); hover a checkbox for a description.
- *Reload* reads `/etc/lcdproc.conf` again, *Save* writes it. The client reads its configuration only at startup, so after saving LCDtray offers to restart it.
- *Connection...*: LCDd server and port, and the client's runtime settings (report level, syslog, foreground, PID file, display name).

**Custom Client**: the installed modules, extra screens that rotate on the LCD with the lcdproc ones. A module is a folder in `~/.local/share/lcdtray/modules/` (or installed by a package); how to write one: [docs/MODULES.md](docs/MODULES.md).
- Each module runs as its own systemd user service, like the client: *Start*/*Stop* and *Start the selected module at login*.
- *Settings...* (or a double click) opens the module's own settings; saving restarts the module if it runs.
- *Reload* finds modules copied in or removed while LCDtray is open.

Controlling the service and saving `/etc/lcdproc.conf` need root: LCDtray asks through `pkexec`, so the usual graphical password prompt appears.

---

## Development

Building from source, tests and the release pipeline: [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).

## License

[MIT](LICENSE) © 2022 Daniele 'suppressio'.
