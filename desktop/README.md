# Mewori desktop (Linux, native Wayland)

Runs on the Nucleus Tao backend, so neither AWT nor Xwayland is involved.
The database, repositories, models and translations are compiled straight from the Android app's sources.

Needs JDK 21, GTK 3, EGL and libxkbcommon. Reminders use `notify-send` and only fire while the app is open.

    ./gradlew :desktop:run                       # run from source
    ./gradlew :desktop:portable                  # build a folder with a launcher
    desktop/build/portable/mewori

Data lives in `$XDG_DATA_HOME/mewori` (default `~/.local/share/mewori`).

Not ported yet: drawings, stickers, photos and videos, voice notes, PDF export, widgets, app lock,
full-screen alarms, backup export, encrypted backups.
