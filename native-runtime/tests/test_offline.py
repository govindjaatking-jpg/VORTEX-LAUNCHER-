import importlib.util
import sys
from pathlib import Path
import tempfile
import unittest
sys.path.insert(0,str(Path(__file__).parents[1]))
from offline_preview import changes

class OfflineTests(unittest.TestCase):
    def test_removes_network_and_restricts_browser(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)
            m=root/'packaging/android/AndroidManifest.xml';m.parent.mkdir(parents=True)
            m.write_text('    <uses-permission android:name="android.permission.INTERNET" />')
            a=root/'packaging/android/java/io/github/juanluci/starling/StarlingActivity.java';a.parent.mkdir(parents=True)
            a.write_text('    public boolean openLink(String url) {\n        if (!url.startsWith("https://")) {')
            b=root/'packaging/android/build_apk.py'
            b.write_text('LABEL = "VORTEX Native (based on Starling)"\n    folder.mkdir()\n    fonts = folder / "diagnostic-fonts"')
            result=changes(root)
            self.assertNotIn('android.permission.INTERNET',result[m])
            self.assertIn('equals(url)) return false',result[a])
            self.assertIn('vortex-notices',result[b])
            self.assertIn('android.permission.INTERNET',m.read_text())
