"""Check the game-only boundary, safe update source and self-contained build."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parents[1]

def check(root=ROOT):
    errors=[]
    for old in ('launcher','phone','server','skills','integrations','games'):
        if (root/old).exists():errors.append('Obsolete module remains: '+old)
    settings=(root/'settings.gradle').read_text(encoding='utf-8')
    for module in ('app','api','game-core','runtime','content-api','kart','arcade'):
        if "':"+module+"'" not in settings or not (root/module/'build.gradle').is_file():errors.append('Missing game module: '+module)
    for wrapper in ('gradlew','gradlew.bat','gradle/wrapper/gradle-wrapper.jar','gradle/wrapper/gradle-wrapper.properties'):
        if not (root/wrapper).is_file():errors.append('Missing standalone wrapper: '+wrapper)
    update=(root/'app/src/main/java/com/backrt/gameontv/AppUpdateManifest.java').read_text(encoding='utf-8')
    if 'https://raw.githubusercontent.com/backrt-dotcom/game_on_tv/update-manifest/gameontv/config.json' not in update:errors.append('GitHub app update URL changed')
    if 'AppUpdateManifest.URL' not in (root/'app/src/main/java/com/backrt/gameontv/AppUpdater.java').read_text():errors.append('App update must use its GitHub manifest')
    manifest=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot();android='{http://schemas.android.com/apk/res/android}'
    if any(n.get(android+'name')=='android.intent.category.HOME' for n in manifest.iter('category')):errors.append('The independent game app must not replace Home')
    provider=next((n for n in manifest.iter('provider') if n.get(android+'name')=='.AppUpdateProvider'),None)
    if provider is None or provider.get(android+'exported')!='false' or provider.get(android+'grantUriPermissions')!='true':errors.append('Unsafe installer provider')
    ignored=(root/'.gitignore').read_text()
    for pattern in ('keys/','work/','*.apk','**/signing.properties'):
        if pattern not in ignored:errors.append('Missing private/generated ignore: '+pattern)
    for module in ('app','api','game-core','runtime','content-api','kart','arcade'):
        for file in (root/module/'src').rglob('*'):
            if file.suffix not in ('.java','.xml','.json','.js','.html'):continue
            text=file.read_text(encoding='utf-8-sig')
            if re.search(r'api\.gentv\.|phone/keys|gentvApiBaseUrl|GENTV_API_BASE_URL',text):errors.append('Old service/build dependency: '+str(file.relative_to(root)))
            if file.suffix=='.xml':ET.parse(file)
            if file.suffix=='.java' and re.search(r'^package (?!com\.backrt\.gameontv(?:[.;]))',text,re.M):errors.append('Foreign own-code namespace: '+str(file.relative_to(root)))
    if errors:raise ValueError('\n'.join(errors))
    return 'PASS: game-only modules, standalone wrapper, GitHub app updates and private installer provider'

if __name__=='__main__':print(check())
