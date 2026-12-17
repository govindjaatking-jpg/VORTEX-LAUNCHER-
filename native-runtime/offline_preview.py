#!/usr/bin/env python3
"""Isolate the first downloadable test build from all runtime network services."""
import sys
from pathlib import Path
from apply_overlay import replace_once


def changes(source):
    manifest_path = source/'packaging/android/AndroidManifest.xml'
    activity_path = source/'packaging/android/java/io/github/juanluci/starling/StarlingActivity.java'
    build_path = source/'packaging/android/build_apk.py'
    manifest = replace_once(manifest_path.read_text(),
        '    <uses-permission android:name="android.permission.INTERNET" />',
        '    <!-- VORTEX offline preview: no app network access. -->')
    activity = replace_once(activity_path.read_text(),
        '    public boolean openLink(String url) {\n        if (!url.startsWith("https://")) {',
        '    public boolean openLink(String url) {\n'
        '        // Only the attribution page is allowed; no login/service handoff in this build.\n'
        '        if (!"https://github.com/starling-client/starling".equals(url)) return false;\n'
        '        if (!url.startsWith("https://")) {')
    build = replace_once(build_path.read_text(),
        'LABEL = "VORTEX Native (based on Starling)"',
        'LABEL = "VORTEX Offline (based on Starling)"')
    # Embed required notices and limitations. No proprietary Minecraft resources are included.
    build = replace_once(build, '    folder.mkdir()\n    fonts = folder / "diagnostic-fonts"',
        '    folder.mkdir()\n'
        '    shutil.copytree(ROOT / "vortex-notices", folder / "vortex-notices")\n'
        '    fonts = folder / "diagnostic-fonts"')
    return {manifest_path: manifest, activity_path: activity, build_path: build}


def main():
    source = Path(sys.argv[1]).resolve()
    result = changes(source)
    for p,t in result.items(): p.write_text(t)
    import shutil
    notices=source/'vortex-notices'
    notices.mkdir(exist_ok=True)
    for name in ('LICENSE','THIRD_PARTY_NOTICES.md'):
        shutil.copyfile(source/name, notices/name)
    shutil.copyfile(Path(__file__).parent/'OFFLINE-PREVIEW.md', notices/'README.md')
    print('Offline preview enforced: no INTERNET permission, no login browser handoff; notices embedded.')

if __name__ == '__main__': main()
