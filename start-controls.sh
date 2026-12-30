#!/bin/bash
set -eu
adb -d shell 'pkg=dev.orbit.home
path=$(pm path "$pkg" | head -1 | cut -d: -f2)
test -f "$path" || exit 1
if pidof orbit.controls >/dev/null; then echo "Orbit controls already running"; exit 0; fi
CLASSPATH=$path nohup app_process /system/bin --nice-name=orbit.controls dev.orbit.home.Control </dev/null >/dev/null 2>&1 &
sleep 2
pidof orbit.controls'
