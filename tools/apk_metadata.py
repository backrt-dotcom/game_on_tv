"""Read actual signed APK identity without accessing or printing private signing material."""
import hashlib
import os
from pathlib import Path
import re
import subprocess

def sha256(path):
    digest=hashlib.sha256()
    with Path(path).open('rb') as stream:
        for chunk in iter(lambda:stream.read(65536),b''):
            digest.update(chunk)
    return digest.hexdigest()

def inspect(apk,sdk,allow_debug=False):
    apk=Path(apk).resolve();tool_dir=Path(sdk)/'build-tools/34.0.0'
    def run(name,*args):
        return subprocess.check_output([str(tool_dir/name),*map(str,args)],stderr=subprocess.STDOUT).decode('utf-8',errors='replace')
    aapt='aapt.exe' if os.name=='nt' else 'aapt'
    badging=run(aapt,'dump','badging',apk)
    package=re.search(r"package: name='([^']+)' versionCode='([0-9]+)' versionName='([^']+)'",badging)
    minimum=re.search(r"sdkVersion:'([0-9]+)'",badging)
    if not package or not minimum:raise ValueError('Cannot read APK identity')
    xml=run(aapt,'dump','xmltree',apk,'AndroidManifest.xml')
    if not allow_debug and re.search(r'android:debuggable.*0xffffffff',xml):raise ValueError('Release APK required')
    verified=run('apksigner.bat' if os.name=='nt' else 'apksigner','verify','--print-certs',apk)
    certificates=re.findall(r'Signer #\d+ certificate SHA-256 digest: ([a-fA-F0-9]{64})',verified)
    if len(certificates)!=1:raise ValueError('Exactly one verified APK signer is required')
    return dict(packageName=package[1],versionCode=int(package[2]),versionName=package[3],minSdk=int(minimum[1]),
                signingCertificateSha256=certificates[0].lower())
