#!/usr/bin/env bash
# Captures the home screen in every style on an emulator, in DEMO mode, at the car's
# screen size (2560x1208). Output: screens/<style>.png
set -u
PKG=com.bydmate.app
APK=$(ls app/build/outputs/apk/debug/*.apk | head -1)
VER=$(grep -oP 'versionName = "\K[^"]+' app/build.gradle.kts | head -1)
echo "APK=$APK VER=$VER"
OUT=screens
mkdir -p "$OUT"

adb wait-for-device
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 0
adb shell wm density 320
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb install -r -g "$APK" || { echo "install failed"; exit 1; }

put_pref() { # file-name xml-body
  printf "%s" "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$2</map>" > "/tmp/$1.xml"
  adb push "/tmp/$1.xml" "/data/local/tmp/$1.xml" >/dev/null
  adb shell chmod 644 "/data/local/tmp/$1.xml"
  adb shell "run-as $PKG sh -c 'mkdir -p shared_prefs && cp /data/local/tmp/$1.xml shared_prefs/$1.xml'"
}

launch() {
  adb shell am force-stop "$PKG"
  adb shell am start -n "$PKG/.MainActivity" >/dev/null
}

# First launch creates the app's data dir.
launch; sleep 15; adb shell am force-stop "$PKG"

put_pref bydmate_demo '<boolean name="demo_on" value="true" />'
put_pref bydmate_locale '<string name="app_language">ru</string><boolean name="setup_completed_mirror" value="true" />'
put_pref update_prefs "<string name=\"last_seen_version\">$VER</string>"

# Seed the demo database once (it is built on the first demo start).
launch; sleep 40

set_lang() { # ru | en: the app's own language, as its language switch stores it
  adb shell am force-stop "$PKG"
  put_pref bydmate_locale "<string name=\"app_language\">$1</string><boolean name=\"setup_completed_mirror\" value=\"true\" />"
  # AppCompat keeps the per-app locale in this file (autoStoreLocales); without it the
  # resources would follow the emulator's system language.
  printf "%s" "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><locales application_locales=\"$1\" />" > /tmp/loc.xml
  adb push /tmp/loc.xml /data/local/tmp/loc.xml >/dev/null; adb shell chmod 644 /data/local/tmp/loc.xml
  adb shell "run-as $PKG sh -c 'mkdir -p files && cp /data/local/tmp/loc.xml files/androidx.appcompat.app.AppCompatDelegate.application_locales_record_file'"
  adb shell input keyevent KEYCODE_WAKEUP; adb shell wm dismiss-keyguard
}

for lang in ${LANGS:-ru en}; do
  set_lang "$lang"
  for style in ${STYLES:-standard kenwood onkyo cdrive graphite}; do
    put_pref bydmate_home "<string name=\"home_style\">$style</string>"
    launch
    sleep 30
    adb exec-out screencap -p > "$OUT/${style}_$lang.png"
    echo "captured ${style}_$lang: $(stat -c %s "$OUT/${style}_$lang.png") bytes"
  done
done
# Route guidance shown in place of the photos (demo route, screens branch only).
for lang in ${LANGS:-ru en}; do
  set_lang "$lang"
  adb shell "run-as $PKG sh -c 'touch files/demo_nav'"
  put_pref bydmate_home "<string name=\"home_style\">graphite</string>"
  launch; sleep 30
  adb exec-out screencap -p > "$OUT/graphite_nav_$lang.png"
done
adb logcat -d -t 400 > "$OUT/logcat.txt" 2>&1 || true
ls -la "$OUT"
