import hashlib
from pathlib import Path
import tempfile
import unittest
from package_app_update import manifest
from check_project import check

class ReleaseTest(unittest.TestCase):
    def metadata(self):
        return dict(packageName='com.backrt.gameontv',versionCode=2,versionName='1.0.1',minSdk=21,signingCertificateSha256='a'*64)

    def test_release_metadata_matches_real_file_and_dedicated_github_asset(self):
        with tempfile.TemporaryDirectory() as folder:
            file=Path(folder)/'test.apk';file.write_bytes(b'actual-artifact-bytes')
            value=manifest(file,self.metadata())
            self.assertEqual(file.stat().st_size,value['sizeBytes'])
            self.assertEqual(hashlib.sha256(file.read_bytes()).hexdigest(),value['sha256'])
            self.assertEqual('https://github.com/backrt-dotcom/game_on_tv/releases/download/gameontv-v1.0.1/gameontv-1.0.1.apk',value['url'])

    def test_desktop_package_and_malformed_version_cannot_be_published(self):
        with tempfile.TemporaryDirectory() as folder:
            file=Path(folder)/'test.apk';file.write_bytes(b'a')
            for field,value in [('packageName','com.gentv.tv'),('versionName','../desktop')]:
                metadata=self.metadata();metadata[field]=value
                with self.assertRaises(ValueError):manifest(file,metadata)

    def test_empty_release_artifact_is_rejected(self):
        with tempfile.TemporaryDirectory() as folder:
            file=Path(folder)/'test.apk';file.touch()
            with self.assertRaises(ValueError):manifest(file,self.metadata())

    def test_project_boundary(self):
        self.assertTrue(check().startswith('PASS:'))

if __name__=='__main__':unittest.main()
