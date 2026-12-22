#!/usr/bin/env bash
# Shows a pretended ad in a running emulator and checks that whosead names the app behind it.
# Usage: emulator-test.sh APP.apk BADAPP.apk OUTDIR
set -euo pipefail
me=io.github.z00mggwp.whosead; bad=io.github.z00mggwp.badapp; out=$3; mkdir -p "$out"
page() { adb shell uiautomator dump /sdcard/page.xml >/dev/null; adb shell cat /sdcard/page.xml; }
expect() { # words, name of the picture
  local xml=""
  for _ in $(seq 15); do xml=$(page || true); grep -qF "$1" <<<"$xml" && break; sleep 2; done
  adb exec-out screencap -p > "$out/$2.png"
  grep -qF "$1" <<<"$xml" || { echo "FAILED: '$1' is not on the screen"; grep -oE 'text="[^"]+"' <<<"$xml"; exit 1; }
  echo "ok: $1"
}
home() { adb shell input keyevent KEYCODE_HOME; sleep 3; }
start() { adb shell am start -W -n "$1" >/dev/null; sleep 3; }

adb install -r "$1"; adb install -r "$2"
home
start $me/.MainActivity
expect "An ad popped up" ask
adb shell appops set $me GET_USAGE_STATS allow
home; start $me/.MainActivity
expect "No ad caught" none
home
adb shell am start -W -a android.settings.SETTINGS >/dev/null; sleep 3
start $bad/com.applovin.adview.AppLovinFullscreenActivity
home; start $me/.MainActivity
expect "This one did it" found
expect "Super Flashlight" found
adb shell cmd uimode night yes; sleep 3
expect "This one did it" found-dark
