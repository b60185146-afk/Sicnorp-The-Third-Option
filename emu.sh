#!/bin/bash
S=com.piyan.sicnorpthird
R=$PWD/results; mkdir -p $R; : > $R/report.txt
say() { echo "$*" | tee -a $R/report.txt; }
shot() { adb exec-out screencap -p > $R/$1.png; }
ours() { adb shell dumpsys notification --noredact | grep -c "NotificationRecord.*pkg=$S .*id=1001"; }
adb root; sleep 5
adb install -g app/build/outputs/apk/debug/app-debug.apk
adb install -g fakewa/build/outputs/apk/debug/fakewa-debug.apk
adb shell cmd notification allow_listener $S/$S.SicnorpNotificationListener
adb shell am start -W -n $S/.MainActivity; sleep 6; shot 01_main
for mode in actions callstyle; do
  for cmd in answer decline; do
    adb logcat -c
    adb shell input keyevent KEYCODE_HOME; sleep 1
    adb shell am start -n com.whatsapp/.Main --es mode $mode; sleep 4
    say "$mode/$cmd: sicnorp_notification=$(ours)"
    shot 02_${mode}_${cmd}_headsup
    adb shell am start -W -n $S/.InCallUiActivity --es command show; sleep 3; shot 03_${mode}_${cmd}_screen
    adb shell am start -n $S/.InCallUiActivity --es command $cmd; sleep 3
    say "$mode/$cmd: pressed=$(adb logcat -d -s FAKEWA | grep -o 'PRESSED .*' | tr '\n' ' ')"
    adb logcat -d | grep -A15 -E "FATAL EXCEPTION|Bad notification|Couldn't inflate|RemoteServiceException" | head -40 >> $R/report.txt
    adb shell am start -n com.whatsapp/.Main --es mode end; sleep 3
    say "$mode/$cmd: after_end=$(ours)"
  done
done
adb shell input keyevent KEYCODE_HOME
adb shell am start -n com.whatsapp/.Main --es mode actions; sleep 2
adb shell cmd statusbar expand-notifications; sleep 3; shot 04_shade
adb shell cmd statusbar collapse
adb shell am start -n com.whatsapp/.Main --es mode end; sleep 2
adb shell input keyevent KEYCODE_SLEEP; sleep 3
adb shell am start -n com.whatsapp/.Main --es mode actions; sleep 5
adb shell input keyevent KEYCODE_WAKEUP; sleep 2; shot 05_locked
adb shell run-as $S cat shared_prefs/sicnorp_log.xml >> $R/report.txt
true
