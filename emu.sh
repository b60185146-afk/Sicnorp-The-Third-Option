#!/bin/bash
S=com.piyan.sicnorpthird
R=$PWD/results; mkdir -p $R; : > $R/report.txt
say() { echo "$*" | tee -a $R/report.txt; }
shot() { adb exec-out screencap -p > $R/$1.png; }
adb root; sleep 5
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g fakewa/build/outputs/apk/debug/fakewa-debug.apk
adb shell cmd notification allow_listener $S/$S.SicnorpNotificationListener
adb shell appops set $S SYSTEM_ALERT_WINDOW allow
# rehbere sahte kisi ve WhatsApp arama kaydi
adb shell "content insert --uri content://com.android.contacts/raw_contacts --bind account_type:n: --bind account_name:n:"
RID=$(adb shell content query --uri content://com.android.contacts/raw_contacts --projection _id | tail -1 | sed 's/.*_id=//' | tr -d '\r')
adb shell "content insert --uri content://com.android.contacts/data --bind raw_contact_id:i:$RID --bind mimetype:s:vnd.android.cursor.item/phone_v2 --bind data1:s:+905000000000"
adb shell "content insert --uri content://com.android.contacts/data --bind raw_contact_id:i:$RID --bind mimetype:s:vnd.android.cursor.item/vnd.com.whatsapp.voip.call --bind data1:s:x"
say "raw_contact=$RID"
adb shell am start -W -n $S/.MainActivity; sleep 5
adb shell "run-as $S sh -c 'mkdir -p shared_prefs; echo \"<map><int name=\\\"delay_minutes\\\" value=\\\"1\\\" /><string name=\\\"lang\\\">en</string></map>\" > shared_prefs/sicnorp_prefs.xml'"
adb shell am force-stop $S; adb shell cmd notification disallow_listener $S/$S.SicnorpNotificationListener; adb shell cmd notification allow_listener $S/$S.SicnorpNotificationListener
adb shell am start -W -n $S/.MainActivity; sleep 6; shot 01_main_en
for round in open locked; do
  adb shell am force-stop com.whatsapp
  adb logcat -c
  adb shell input keyevent KEYCODE_HOME; sleep 2
  adb shell am start -n com.whatsapp/.Main --es mode callstyle; sleep 4; shot 02_${round}_notif
  adb shell am start -n $S/.InCallUiActivity --es command sicnorp; sleep 3; shot 03_${round}_toast
  adb shell am start -n com.whatsapp/.Main --es mode end; sleep 2
  adb shell input keyevent KEYCODE_HOME
  say "$round alarms: $(adb shell dumpsys alarm | grep -c "$S/.Callback")"
  [ $round = locked ] && adb shell input keyevent KEYCODE_SLEEP
  sleep 75
  adb shell input keyevent KEYCODE_WAKEUP; sleep 2; shot 04_${round}_after
  say "$round: $(adb logcat -d -s FAKEWA | grep -o 'PRESSED .*\|CALLBACK .*' | tr '\n' ' ')"
  adb logcat -d | grep -A15 -E "FATAL EXCEPTION" | head -30 >> $R/report.txt
  adb shell wm dismiss-keyguard; adb shell input keyevent KEYCODE_HOME; sleep 2
done
true
