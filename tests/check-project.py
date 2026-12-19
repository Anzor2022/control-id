from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
src=root/'app/src/main'
for p in src.rglob('*.xml'): ET.parse(p)
manifest=ET.parse(src/'AndroidManifest.xml').getroot()
assert not manifest.findall('uses-permission'), 'No permissions allowed'
app=manifest.find('application')
assert len(app.findall('activity'))==1
for forbidden in ['service','receiver','provider','meta-data']:
    assert not app.findall(forbidden), forbidden
for p in src.rglob('*.java'):
    s=p.read_text()
    for token in ('AccessibilityService','dispatchTouchEvent','onTouchEvent','Runtime.getRuntime','ProcessBuilder','getSerial(','getImei(','ANDROID_ID','System.loadLibrary','openConnection('):
        assert token not in s, (p,token)
assert 'android-actions/setup-android@v4' in (root/'.github/workflows/android.yml').read_text()
print('PASS: XML, permission-free manifest, no services/touch interception, SDK setup.')
