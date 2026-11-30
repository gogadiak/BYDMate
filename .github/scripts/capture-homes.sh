#!/usr/bin/env bash
# Lean build: captures the Graphite home, Automation and Settings at the car's screen size
# (2560x1208), RU. No demo data in this build: the home shows what a fresh install shows.
set -u
PKG=com.bydmate.app
APK=$(ls app/build/outputs/apk/debug/*.apk | head -1)
VER=$(grep -oP 'versionName = "\K[^"]+' app/build.gradle.kts | head -1)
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

put_pref() {
  printf "%s" "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$2</map>" > "/tmp/$1.xml"
  adb push "/tmp/$1.xml" "/data/local/tmp/$1.xml" >/dev/null
  adb shell chmod 644 "/data/local/tmp/$1.xml"
  adb shell "run-as $PKG sh -c 'mkdir -p shared_prefs && cp /data/local/tmp/$1.xml shared_prefs/$1.xml'"
}
launch() { adb shell am force-stop "$PKG"; adb shell am start -n "$PKG/.MainActivity" >/dev/null; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; echo "captured $1"; }

launch; sleep 15; adb shell am force-stop "$PKG"
put_pref bydmate_locale '<string name="app_language">ru</string><boolean name="setup_completed_mirror" value="true" />'
put_pref update_prefs "<string name=\"last_seen_version\">$VER</string>"
printf "%s" "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><locales application_locales=\"ru\" />" > /tmp/loc.xml
adb push /tmp/loc.xml /data/local/tmp/loc.xml >/dev/null; adb shell chmod 644 /data/local/tmp/loc.xml
adb shell "run-as $PKG sh -c 'mkdir -p files && cp /data/local/tmp/loc.xml files/androidx.appcompat.app.AppCompatDelegate.application_locales_record_file'"
adb shell input keyevent KEYCODE_WAKEUP; adb shell wm dismiss-keyguard

tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  local b
  b=$(adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep -F "text=\"$1\"" | head -1 | grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"')
  [ -z "$b" ] && { echo "no node '$1'"; return 1; }
  local n; n=$(echo "$b" | grep -oE '[0-9]+' | tr '\n' ' ')
  set -- $n
  adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 ))
}

launch; sleep 20
shot w1
tap_text "Далее"; sleep 4; shot w2
tap_text "Далее"; sleep 4; shot w3
tap_text "Запустить BYDMateLite"; sleep 30
cancel() { tap_text "Cancel" >/dev/null 2>&1; }
cancel; shot home
go() { launch; sleep 14; cancel; tap_text "$1"; sleep 6; cancel; }
go "Автоматизация"; tap_text "Места"; sleep 5; cancel; shot auto_places
tap_text "+ Добавить"; sleep 10; cancel; shot auto_place_new
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml > "$OUT/place_ui.xml"
go "Автоматизация"; tap_text "Журнал"; sleep 5; cancel; shot auto_journal
go "Автоматизация"; tap_text "+ Создать"; sleep 5; cancel; shot auto_new
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml > "$OUT/new_ui.xml"
i=0
for sec in "Мой автомобиль" "Дисплей" "Сервис и данные" "Внешний вид" "Приложение"; do
  i=$((i+1))
  go "Настройки"
  if tap_text "$sec"; then
    sleep 4; cancel; shot "set${i}_a"
    adb shell input swipe 1300 1050 1300 350 700; sleep 3; cancel; shot "set${i}_b"
    adb shell input swipe 1300 1050 1300 350 700; sleep 3; cancel; shot "set${i}_c"
  fi
done
go "Настройки"; tap_text "Дисплей"; sleep 4; cancel
tap_text "Проекция на лобовое (HUD)"; sleep 5; cancel; shot hud_a
adb shell input swipe 1300 1050 1300 350 700; sleep 3; cancel; shot hud_b
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml > "$OUT/last_ui.xml"
adb logcat -d -t 400 > "$OUT/logcat.txt" 2>&1 || true
ls -la "$OUT"
