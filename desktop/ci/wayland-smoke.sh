#!/usr/bin/env bash
# Starts sway without Xwayland, runs the app, and checks that it opened a native Wayland window.
set -euo pipefail

export XDG_RUNTIME_DIR="$(mktemp -d)"
export WLR_BACKENDS=headless WLR_RENDERER=pixman WLR_LIBINPUT_NO_DEVICES=1
export LIBGL_ALWAYS_SOFTWARE=1
unset DISPLAY

mkdir -p smoke
printf 'xwayland disable\noutput HEADLESS-1 resolution 1280x800\n' > smoke/sway.conf
sway -c smoke/sway.conf > smoke/sway.log 2>&1 &
sway_pid=$!
app_pid=
trap 'kill $app_pid $sway_pid 2>/dev/null || true' EXIT

for _ in $(seq 30); do
    sock="$(find "$XDG_RUNTIME_DIR" -maxdepth 1 -type s -name 'wayland-*' | head -n1)"
    [ -n "$sock" ] && break
    sleep 1
done
export WAYLAND_DISPLAY="$(basename "$sock")"
export SWAYSOCK="$(find "$XDG_RUNTIME_DIR" -maxdepth 1 -type s -name 'sway-ipc.*' | head -n1)"

./gradlew :desktop:run --no-daemon > smoke/app.log 2>&1 &
app_pid=$!

for _ in $(seq 180); do
    swaymsg -t get_tree > smoke/tree.json
    if jq -e '.. | objects | select(.shell? == "xdg_shell" and .pid != null)' smoke/tree.json > /dev/null; then
        sleep 5
        kill -0 "$app_pid"
        grim smoke/window.png
        jq -c '.. | objects | select(.pid? != null) | {name, shell, app_id, rect}' smoke/tree.json
        echo "SHOT_BEGIN"; grim -s 0.5 - | base64 -w 76; echo "SHOT_END"
        echo "OK: native Wayland window is open"
        exit 0
    fi
    kill -0 "$app_pid" || break
    sleep 1
done

echo "FAIL: no native Wayland window"
cat smoke/app.log
exit 1
