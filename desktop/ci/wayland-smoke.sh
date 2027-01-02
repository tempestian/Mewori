#!/usr/bin/env bash
# Starts sway without Xwayland, runs the packaged app, and checks for a native Wayland window.
set -euo pipefail

export XDG_RUNTIME_DIR="$(mktemp -d)"
export XDG_DATA_HOME="$(mktemp -d)"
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

# run <screen> <selftest: 1 or empty>
run() {
    local log="smoke/app-$1.log" found=
    env MEWORI_SCREEN="$1" ${2:+MEWORI_SELFTEST=1} desktop/build/portable/mewori > "$log" 2>&1 &
    app_pid=$!
    for _ in $(seq 60); do
        swaymsg -t get_tree > smoke/tree.json
        if jq -e '.. | objects | select(.shell? == "xdg_shell" and .pid != null)' smoke/tree.json > /dev/null; then
            found=1
            break
        fi
        kill -0 "$app_pid" || break
        sleep 1
    done
    [ -n "$found" ] || { echo "FAIL: no native Wayland window for $1"; cat "$log"; exit 1; }
    sleep 8
    kill -0 "$app_pid" || { echo "FAIL: app exited on $1"; cat "$log"; exit 1; }
    if [ -n "$2" ]; then grep "SELFTEST OK" "$log"; fi
    grim "smoke/$1.png"
    echo "SHOT_BEGIN $1"; grim - | convert png:- -resize 60% -quality 60 jpg:- | base64 -w 76; echo "SHOT_END"
    cat "$log"
    if grep -E "Exception|Error:" "$log"; then echo "FAIL: errors in the log of $1"; exit 1; fi
    kill "$app_pid"
    wait "$app_pid" || true
    sleep 2
}

# Start from an old Android database, so the shared migrations have to run.
python3 -I desktop/ci/old-db.py create "$XDG_DATA_HOME/mewori"
run DAY 1
python3 -I desktop/ci/old-db.py check "$XDG_DATA_HOME/mewori"
run CALENDAR ""
run SETTINGS ""
echo "OK: native Wayland window, shared data layer works"
