🌐 **English** | [Italiano](MODULES.it.md)

# Writing a module

> How to write a module that shows its own screen on the LCD next to the `lcdproc` screens. Current for the module format; LCDtray finds and runs modules, while the list in the *Custom Client* tab comes in a later release. The design choices are in [issue LCD#27](https://github.com/suppressio/LCDtray/issues/27).

A module is a separate LCDproc client: any program, in any language, that connects to LCDd and adds its screens. LCDd already mixes and rotates the screens of all its clients, so LCDtray only finds modules, runs each one as a systemd user service and edits its settings.

## Where modules live

Each module is a folder named after its id, holding a `module.conf` manifest and its program:

| Folder | Who puts it there |
|---|---|
| `~/.local/share/lcdtray/modules/<id>/` | the user, by copying the folder |
| `/usr/share/lcdtray/modules/<id>/` | a `.deb` package, e.g. of the app the module describes |

The folders follow the XDG Base Directory Specification (`$XDG_DATA_HOME`, then each entry of `$XDG_DATA_DIRS`). With the same id the user's folder wins, so a copy in your home overrides an installed module. To remove a module, delete its folder.

The id may hold letters, digits, `-` and `_`, and starts with a letter or a digit: it becomes part of a service name and a file name.

## The manifest: `module.conf`

An INI file, like `/etc/lcdproc.conf`:

```ini
[Module]
Name=Clock
Exec=./clock

[Setting FORMAT]
Label=Time format (date +FORMAT)
Type=string
Default=%H:%M:%S
```

- `[Module]`
  - `Name`: the name LCDtray shows. Defaults to the id.
  - `Exec`: the command to run. When its first word starts with `./` or `../` it is a path inside the module folder; otherwise it is an absolute path or a command systemd finds by itself (e.g. `python3 clock.py`). Required.
- `[Setting KEY]`: one section per setting LCDtray lets the user change. `KEY` holds letters, digits and `_`.
  - `Label`: the text next to the field. Defaults to `KEY`.
  - `Type`: `string`, `bool` (`true`/`false`) or `int`. Defaults to `string`; an unknown type is treated as `string`.
  - `Default`: the value until the user changes it. Defaults to empty.

A folder whose manifest lacks `Exec`, or has an invalid id or key, is skipped; the reason is printed on LCDtray's standard error.

## How a module runs

LCDtray writes `~/.config/systemd/user/lcdtray-module-<id>.service` and controls it with `systemctl --user`, without root, like the `lcdproc` client:

- The program runs in the module folder.
- It is restarted 5 seconds after it exits, with no limit (`Restart=always`, `StartLimitIntervalSec=0`). At login LCDd may not be up yet: a module that cannot connect simply exits, and systemd tries again.
- *At login* means `systemctl --user enable`.

So a module does not need to retry or reconnect on its own: exiting on any error is enough. Its output goes to the user journal: `journalctl --user -u lcdtray-module-<id>`.

## Settings

The environment variable `LCDTRAY_MODULE_CONFIG` holds the path of the module's settings file, `~/.config/lcdtray/modules/<id>.conf`. LCDtray writes every declared setting in its `[Settings]` section before it starts the module, so the module always finds all of them:

```ini
[Settings]
FORMAT=%H:%M:%S
```

LCDtray only touches the declared keys in `[Settings]`. Everything else in the file belongs to the module and is kept as it is: a module can store there settings LCDtray does not manage, such as lists or other sections. After the user saves the settings, LCDtray restarts the module, so a module reads the file only when it starts.

## Talking to LCDd

LCDd speaks a text protocol on TCP port 13666 (`localhost`); you can try it with `telnet localhost 13666`. The full protocol is in the [LCDproc developer's guide](https://lcdproc.sourceforge.net/docs/current-dev.html). The essentials:

1. `hello` → LCDd answers `connect LCDproc … wid 20 hgt 4 …` with the display size.
2. `client_set -name <name>`, then `screen_add <screen>` and `widget_add <screen> <widget> string`.
3. `widget_set <screen> <widget> <x> <y> "<text>"` each time the text changes.
4. Read LCDd's replies (`success`, or `huh?` with the error), or discard them; leaving them unread fills the socket buffer over time.

A Java module can use the `lcdjava` library already vendored in this repo; other languages speak the protocol directly.

### Priority and duration

`screen_set <screen> -priority <class> -duration <n>`:

- `info` (default): the screen rotates with the `lcdproc` screens and the other modules. Use it.
- `hidden`: when there is nothing to show (e.g. no audio playing), so the screen leaves the rotation.
- `foreground` only for short alerts: LCDd shows only the highest class present, so a `foreground` screen hides all the `info` ones.
- `-duration` is in eighths of a second (`32` = 4 seconds). Without it LCDd uses `WaitTime` from `LCDd.conf`, 4 seconds by default.

## Example: a clock

The folder [`examples/clock/`](examples/clock/) is a complete module in bash, with no dependencies: [`module.conf`](examples/clock/module.conf) above, and [`clock`](examples/clock/clock), which connects through bash's `/dev/tcp`, adds a screen and updates the time every second in the `FORMAT` setting.

To try it:

```bash
mkdir -p ~/.local/share/lcdtray/modules
cp -r docs/examples/clock ~/.local/share/lcdtray/modules/
```

LCDtray then finds the `clock` module. Until the *Custom Client* tab lists modules ([LCD#33](https://github.com/suppressio/LCDtray/issues/33)), you can run it by hand, with the default format:

```bash
LCDTRAY_MODULE_CONFIG=/dev/null ~/.local/share/lcdtray/modules/clock/clock
```
