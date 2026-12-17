#!/usr/bin/env python3
"""Apply the VORTEX Native development overlay to an exact upstream checkout.

This is NOT a release rebranding tool. Service/identity review remains a release gate.
Original Java class/JNI names deliberately remain intact.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess

ROOT = Path(__file__).resolve().parent
PALETTE = {
    'page': '120d0a', 'plate_soft': '211711', 'plate': '302117',
    'surface': '211711', 'rule': '493326', 'ink': 'f4e8d9',
    'ink_soft': 'b99a7d', 'muted': 'b99a7d', 'accent': 'c58d62',
    'on_accent': '120d0a', 'danger': 'dba08e', 'success': 'b5ba8b',
    'side': '211711', 'panel': '302117', 'raised': '493326',
    'button': '654735', 'button_bevel': '805b43', 'well': '211711',
    'bevel': '493326', 'lip': '120d0a', 'outline': '493326',
    'face': '654735', 'face_bevel': 'a77b59', 'face_lip': '211711',
    'on_face': 'f4e8d9', 'warn': 'c58d62',
}
THEME_FILE = 'crates/horizon-theme/src/lib.rs'
BUILD_FILE = 'packaging/android/build_apk.py'
ACTIVITY_FILE = 'packaging/android/java/io/github/juanluci/starling/StarlingActivity.java'


def replace_once(text, before, after):
    if text.count(before) != 1:
        raise ValueError('Upstream structure mismatch: ' + before[:80])
    return text.replace(before, after, 1)


def theme_overlay(source):
    for name, typ in [('LIGHT', 'Palette'), ('DARK', 'Palette'),
                      ('BLOCKS_LIGHT', 'Blocks'), ('BLOCKS_DARK', 'Blocks')]:
        pattern = rf'(pub const {name}: {typ} = {typ} \{{)(.*?)(\n\}};)'
        match = re.search(pattern, source, re.S)
        if not match:
            raise ValueError('Missing palette: ' + name)
        body = match[2]
        def recolor(m):
            if m[1] not in PALETTE:
                raise ValueError('Unmapped theme token: ' + m[1])
            return m[1] + ': 0x' + PALETTE[m[1]]
        body = re.sub(r'(\w+): 0x[0-9a-fA-F]{6}', recolor, body)
        # Both preference modes retain a dark background/appropriate derived styling.
        body = body.replace('dark: false', 'dark: true')
        source = source[:match.start(2)] + body + source[match.end(2):]
    return source


def prepare(files):
    """Validate all changes before writing any file."""
    build = replace_once(files[BUILD_FILE],
        'APPLICATION_ID = "io.github.juanluci.starling"',
        'APPLICATION_ID = "io.github.govindjaatking.vortex.nativeclient"')
    build = replace_once(build, 'LABEL = "Starling"',
        'LABEL = "VORTEX Native (based on Starling)"')
    activity = replace_once(files[ACTIVITY_FILE],
        'String name = id.endsWith(".dev") ? "StarlingDev"\n'
        '                : id.endsWith(".preview") ? "StarlingPreview" : "Starling";',
        'String name = id.endsWith(".dev") ? "VortexNativeDev"\n'
        '                : id.endsWith(".preview") ? "VortexNativePreview" : "VortexNative";')
    return {THEME_FILE: theme_overlay(files[THEME_FILE]),
            BUILD_FILE: build, ACTIVITY_FILE: activity}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path)
    parser.add_argument('--check', action='store_true', help='validate without modifying files')
    args = parser.parse_args()
    source = args.source.resolve()
    pin = json.loads((ROOT/'upstream.json').read_text())['commit']
    actual = subprocess.check_output(['git', '-C', str(source), 'rev-parse', 'HEAD'], text=True).strip()
    if actual != pin:
        raise SystemExit('Refusing unpinned source: ' + actual)
    files = {p: (source/p).read_text() for p in (THEME_FILE, BUILD_FILE, ACTIVITY_FILE)}
    # Require pristine input, rather than modifying unknown user changes.
    for path, text in files.items():
        original = subprocess.check_output(['git', '-C', str(source), 'show', f'HEAD:{path}'], text=True)
        if text != original:
            raise SystemExit('Refusing modified input: ' + path)
    changes = prepare(files)
    report = {'upstream': pin, 'stage': 'development-overlay-not-release-ready',
              'changes': {p: hashlib.sha256(t.encode()).hexdigest() for p,t in changes.items()}}
    if not args.check:
        from brand_assets import write_icons
        write_icons(source)
        for path, text in changes.items():
            (source/path).write_text(text)
        (source/'vortex-overlay-report.json').write_text(json.dumps(report, indent=2)+'\n')
    print(json.dumps(report, indent=2))

if __name__ == '__main__':
    main()
