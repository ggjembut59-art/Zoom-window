#!/usr/bin/env bash
# Zoom Window: pengendali pembesar asli Android.
set -e
DIR=android/app/src/main/java/com/demo/zoomwin
RES=android/app/src/main/res
mkdir -p "$DIR" "$RES/drawable" "$RES/mipmap-anydpi-v26" "$RES/xml"

cp tools/java/*.java "$DIR/"
rm -f "$DIR/ZoomService.java"

cat > "$RES/xml/magnifier_config.xml" <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityEventTypes="typeWindowStateChanged"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagDefault"
    android:canControlMagnification="true"
    android:description="@string/zw_desc"
    android:notificationTimeout="100" />
XML

cat > "$RES/drawable/ic_logo_fg.xml" <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#00000000"
        android:strokeColor="#FFB020"
        android:strokeWidth="5"
        android:strokeLineCap="round"
        android:pathData="M50,50m-16,0a16,16 0 1,0 32,0a16,16 0 1,0 -32,0" />
    <path
        android:fillColor="#00000000"
        android:strokeColor="#FF7A1A"
        android:strokeWidth="5"
        android:strokeLineCap="round"
        android:pathData="M62,62L75,75M44,50L56,50M50,44L50,56" />
</vector>
XML

for n in ic_launcher ic_launcher_round; do
cat > "$RES/mipmap-anydpi-v26/$n.xml" <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@android:color/black" />
    <foreground android:drawable="@drawable/ic_logo_fg" />
</adaptive-icon>
XML
done

python3 - <<'PY'
import re
p = 'android/app/src/main/AndroidManifest.xml'
s = open(p, encoding='utf-8').read()
if 'MagService' not in s:
    svc = ('    <service android:name=".MagService" android:exported="true" '
           'android:label="Zoom Window" '
           'android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE">\n'
           '            <intent-filter>\n'
           '                <action android:name="android.accessibilityservice.AccessibilityService" />\n'
           '            </intent-filter>\n'
           '            <meta-data android:name="android.accessibilityservice" '
           'android:resource="@xml/magnifier_config" />\n'
           '        </service>\n'
           '    </application>')
    s = s.replace('</application>', svc, 1)
s = s.replace('@style/AppTheme.NoActionBarLaunch', '@android:style/Theme.DeviceDefault.NoActionBar')
open(p, 'w', encoding='utf-8').write(s)

q = 'android/app/src/main/res/values/strings.xml'
t = open(q, encoding='utf-8').read()
t = re.sub(r'(<string name="app_name">).*?(</string>)', r'\1Zoom Window\2', t)
t = re.sub(r'(<string name="title_activity_main">).*?(</string>)', r'\1Zoom Window\2', t)
if 'zw_desc' not in t:
    t = t.replace('</resources>',
                  '    <string name="zw_desc">Mengendalikan pembesaran layar dari panel melayang.</string>\n</resources>')
open(q, 'w', encoding='utf-8').write(t)
print('Zoom Window dipatch')
PY
