"""Generate the GitHub-only app update config from an actual APK. Never uploads files."""
import argparse
import json
from pathlib import Path
import re
import shutil
from apk_metadata import inspect,sha256

PREFIX='https://github.com/backrt-dotcom/game_on_tv/releases/download/'

def manifest(apk,metadata):
    if metadata['packageName']!='com.backrt.gameontv':raise ValueError('Wrong app package')
    name=metadata['versionName']
    if not re.fullmatch(r'[0-9]+\.[0-9]+\.[0-9]+',name):raise ValueError('Semantic version name required')
    size=Path(apk).stat().st_size
    if size<=0 or size>256*1024*1024:raise ValueError('Invalid APK size')
    return dict(metadata,url=PREFIX+'gameontv-v'+name+'/gameontv-'+name+'.apk',sha256=sha256(apk),sizeBytes=size,
                forceUpdate=False,minSupportedVersionCode=0)

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--sdk',required=True);parser.add_argument('--apk',default='app/build/outputs/apk/release/app-release.apk')
    parser.add_argument('--out',default='work/gameontv/github');args=parser.parse_args()
    apk=Path(args.apk).resolve();value=manifest(apk,inspect(apk,args.sdk))
    output=Path(args.out);config=output/'update-manifest/gameontv/config.json';config.parent.mkdir(parents=True,exist_ok=True)
    config.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    assets=output/('release-assets/gameontv-v'+value['versionName']);assets.mkdir(parents=True,exist_ok=True)
    shutil.copy2(apk,assets/('gameontv-'+value['versionName']+'.apk'))
    print('Generated GitHub app config and release asset; upload is still required.')

if __name__=='__main__':main()
