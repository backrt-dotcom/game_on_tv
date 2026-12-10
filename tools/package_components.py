"""Package signed GameOnTV components and static update manifests; never uploads files."""
import argparse,hashlib,json,os,re,shutil,subprocess,zipfile
from apk_metadata import sha256
from pathlib import Path
from urllib.parse import urlparse

def main():
 p=argparse.ArgumentParser();p.add_argument('--sdk',required=True);p.add_argument('--variant',choices=['debug','release'],default='release');p.add_argument('--base-url',required=True);p.add_argument('--asset-base-url');p.add_argument('--kart-apk');p.add_argument('--arcade-apk');p.add_argument('--out',required=True);p.add_argument('--allow-debug',action='store_true');a=p.parse_args()
 parsed=urlparse(a.base_url)
 if not a.base_url.endswith('/') or parsed.username or parsed.fragment or parsed.query or not parsed.hostname or not (parsed.scheme=='https' or a.allow_debug and parsed.scheme=='http' and parsed.hostname=='127.0.0.1'):raise SystemExit('HTTPS base URL required (debug: explicit loopback permitted)')
 if a.asset_base_url and not re.fullmatch(r'https://github\.com/backrt-dotcom/game_on_tv/releases/download/[A-Za-z0-9._-]+/',a.asset_base_url):raise SystemExit('GitHub Release asset base required')
 root=Path(__file__).resolve().parents[1];out=Path(a.out).resolve();sdk=Path(a.sdk)/'build-tools'/'34.0.0'
 def run(tool,*args):return subprocess.check_output([str(sdk/tool),*map(str,args)],stderr=subprocess.STDOUT).decode('utf-8',errors='replace')
 def identity(file):
  aapt='aapt.exe' if os.name=='nt' else 'aapt'
  s=run(aapt,'dump','badging',file);m=re.search("package: name='([^']+)' versionCode='([0-9]+)' versionName='([^']+)'",s)
  if not m:raise ValueError('APK identity not found')
  xml=run(aapt,'dump','xmltree',file,'AndroidManifest.xml')
  if not a.allow_debug and re.search(r'android:debuggable.*0xffffffff',xml):raise ValueError('Debug APK requires --allow-debug')
  cert=run('apksigner.bat' if os.name=='nt' else 'apksigner','verify','--print-certs',file);digest=re.search(r'Signer #1 certificate SHA-256 digest: ([a-fA-F0-9]+)',cert)
  if not digest:raise ValueError('One verified APK signer required')
  return dict(packageName=m[1],versionCode=int(m[2]),versionName=m[3],signingCertificateSha256=digest[1].lower())
 def export(file,path,name):
  dest=out/('release-assets/'+name) if a.asset_base_url else out/path;dest.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(file,dest)
  return dict(name=name,url=a.asset_base_url+name if a.asset_base_url else a.base_url+path.as_posix(),sizeBytes=dest.stat().st_size,sha256=sha256(dest))
 def write(path,value):
  f=out/path;f.parent.mkdir(parents=True,exist_ok=True);f.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
 app=root/'app/build/outputs/apk'/a.variant/('app-'+a.variant+'.apk');host=identity(app)
 if host['packageName']!='com.backrt.gameontv':raise ValueError('Wrong application package')
 for abi in ['armeabi-v7a','arm64-v8a']:
  file=root/'runtime/build/outputs/apk'/a.variant/('runtime-'+abi+'-'+a.variant+'.apk');m=identity(file)
  if m['packageName']!='com.backrt.gameontv.runtime' or m['signingCertificateSha256']!=host['signingCertificateSha256']:raise ValueError('Wrong runtime identity/signer')
  with zipfile.ZipFile(file) as z:
   if 'lib/'+abi+'/libxul.so' not in z.namelist():raise ValueError('Engine ABI is missing')
  name='game_base_'+abi.replace('-','_')+'.apk';path=Path('releases/runtime')/str(m['versionCode'])/abi/name
  m.update(hostPackageName=host['packageName'],hostApiVersion=4,minHostVersionCode=host['versionCode'],maxHostVersionCode=2147483647,abi=abi,plugin=export(file,path,name));write(Path('runtime')/abi/'manifest.json',m)
 file=Path(a.kart_apk) if a.kart_apk else root/'kart/build/outputs/apk'/a.variant/('kart-'+a.variant+'.apk');m=identity(file)
 if m['packageName']!='com.backrt.gameontv.kart.plugin' or m['signingCertificateSha256']!=host['signingCertificateSha256']:raise ValueError('Wrong game identity/signer')
 if a.asset_base_url and m['versionCode']==2 and sha256(file)!='59c468013b8530b0fdda6a290c3686ed17975e2d333e551232f52f3b63308e61':raise ValueError('Kart 1.0.1 must reuse the previously published APK')
 with zipfile.ZipFile(file) as z:
  if any(n.startswith('lib/') for n in z.namelist()):raise ValueError('Game must not duplicate the native engine')
 name='game_kart.apk';path=Path('releases/games/kart')/str(m['versionCode'])/name
 m.update(id='kart',entryClass='com.backrt.gameontv.kart.KartGamePlugin',baseApiVersion=1,minBaseVersionCode=1,maxBaseVersionCode=2147483647,plugin=export(file,path,name));write(Path('games/kart/manifest.json'),m)
 file=Path(a.arcade_apk) if a.arcade_apk else root/'arcade/build/outputs/apk'/a.variant/('arcade-'+a.variant+'.apk');m=identity(file)
 if m['packageName']!='com.backrt.gameontv.arcade.plugin' or m['signingCertificateSha256']!=host['signingCertificateSha256']:raise ValueError('Wrong arcade identity/signer')
 if a.asset_base_url and m['versionCode']==4 and sha256(file)!='f5b1bd5b3d4ba405d1dc8cfea9488ac8670d28c022fd6e4d57f5f03cbc8ca189':raise ValueError('Arcade 1.0.3 must reuse the previously published APK')
 with zipfile.ZipFile(file) as z:
  if any(n.startswith('lib/') for n in z.namelist()):raise ValueError('Arcade must not duplicate the native engine')
 name='game_arcade.apk';path=Path('releases/games/arcade')/str(m['versionCode'])/name
 plugin=export(file,path,name)
 catalog=json.loads((root/'app/src/main/assets/game_base_catalog.json').read_text(encoding='utf-8'))
 arcade_games=[game for game in catalog['games'] if game.get('pluginId')=='arcade']
 for game in arcade_games:
  if game['packageName']!=m['packageName'] or not game['entryClass'].startswith('com.backrt.gameontv.arcade.'):
   raise ValueError('Invalid arcade entry: '+game['id'])
  manifest=dict(m,id=game['id'],entryClass=game['entryClass'],baseApiVersion=1,minBaseVersionCode=1,maxBaseVersionCode=2147483647,plugin=plugin)
  write(Path('games')/game['id']/'manifest.json',manifest)
 write(Path('catalog.json'),catalog)
 notices=out/'licenses';notices.mkdir(parents=True,exist_ok=True)
 for source in [root/'LICENSE',root/'licenses/Mozilla-MPL-2.0.txt',root/'licenses/Apache-2.0.txt',root/'licenses/OpenGames-MIT.txt',root/'licenses/GH-Arcade-MIT.txt',root/'licenses/LittleJS-Arcade-MIT.txt',root/'licenses/NightRun-MIT.txt',root/'licenses/Driftline-BSD-2-Clause.txt',root/'licenses/Brushwild-MIT.txt',root/'licenses/Cinderwatch-MIT.txt',*[root/'licenses'/name for name in ('StarterKitRacing-MIT.txt','StarterKitRacing-SOURCE-NOTICE.txt','PolyCity-MIT.txt','StillTime-Apache-2.0.txt','GravityForge-MIT.txt','Origin-MIT.txt','MedievalQuest-MIT.txt','VoidHarvest-MIT.txt','Emberfall-MIT.txt','Skyhook-MIT.txt','Mastermind-MIT.txt','Jeweled-MIT.txt','WebTennis-MIT.txt','ArcadeSoccer-MIT.txt','InklineTown-Apache-2.0.txt','FlatlandTD-MIT.txt')]]:
  shutil.copyfile(source,notices/source.name)
 shutil.copyfile(root/'THIRD_PARTY_NOTICES.md',out/'THIRD_PARTY_NOTICES.md')
 print('Packaged both runtime ABIs, kart and',len(arcade_games),'arcade entries; manifests use host',host['packageName'])
if __name__=='__main__':main()
