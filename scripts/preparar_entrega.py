"""Exporta el APK, informes y ZIP de fuentes sin cachés, rutas SDK ni secretos."""
from pathlib import Path
import hashlib
import shutil
import zipfile

root=Path(__file__).resolve().parents[1]
out=root/'entrega';out.mkdir(exist_ok=True)
apk=root/'app/build/outputs/apk/debug/app-debug.apk'
if not apk.exists():raise SystemExit('Primero ejecutar gradlew assembleDebug testDebugUnitTest connectedDebugAndroidTest lintDebug.')
target=out/'SkinMarket-Android-debug.apk';shutil.copy2(apk,target)
reports=root/'docs/informes';reports.mkdir(parents=True,exist_ok=True)
for source,name in [('app/build/reports/tests/testDebugUnitTest','unitarias'),('app/build/reports/androidTests/connected/debug','dispositivo')]:
    p=root/source
    if p.exists():shutil.copytree(p,reports/name,dirs_exist_ok=True)
for name in ['lint-results-debug.html','lint-results-debug.txt']:
    p=root/'app/build/reports'/name
    if p.exists():shutil.copy2(p,reports/name)
shots=root/'docs/capturas';shots.mkdir(parents=True,exist_ok=True)
for p in (root/'app/build/outputs/connected_android_test_additional_output').rglob('*.png'):
    if not p.name.startswith('debug-'):shutil.copy2(p,shots/p.name)
excluded={'.git','.gradle','.kotlin','.idea','build','tmp','entrega'}
files=[p for p in root.rglob('*') if p.is_file() and not any(part in excluded for part in p.relative_to(root).parts) and p.name!='local.properties' and p.suffix.lower() not in {'.log','.jks','.keystore','.p12','.pfx'}]
archive=out/'SkinMarketAndroid-Codigo.zip'
with zipfile.ZipFile(archive,'w',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
    for p in sorted(files):
        name='SkinMarketAndroid/'+p.relative_to(root).as_posix()
        if p.name=='gradlew':
            info=zipfile.ZipInfo(name);info.external_attr=0o100755<<16;info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,p.read_bytes())
        else:z.write(p,name)
with zipfile.ZipFile(archive) as z:
    assert z.testzip() is None
    assert not any(n.endswith('/local.properties') or '/.gradle/' in n for n in z.namelist())
hashes='\n'.join(f'{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.name}' for p in [target,archive])+'\n'
(out/'SHA256.txt').write_text(hashes,encoding='utf-8')
print(f'APK: {target.stat().st_size/1024/1024:.1f} MB; fuentes: {len(files)} archivos; ZIP: {archive.stat().st_size/1024/1024:.1f} MB.')
