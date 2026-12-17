#!/usr/bin/env python3
"""Archive corresponding modified sources only, never caches, credentials or game assets."""
import subprocess
import sys
import tarfile
from pathlib import Path

source, overlay, output = map(lambda p: Path(p).resolve(), sys.argv[1:])
tracked = subprocess.check_output(['git','-C',str(source),'ls-files','-z']).decode().split('\0')
with tarfile.open(output,'w:gz') as archive:
    for name in sorted(filter(None,tracked)):
        path=source/name
        if path.is_file() or path.is_symlink():
            archive.add(path,arcname='vortex-native/'+name,recursive=False)
    for path in sorted((source/'vortex-notices').rglob('*')):
        if path.is_file(): archive.add(path,arcname='vortex-native/'+str(path.relative_to(source)))
    archive.add(source/'vortex-overlay-report.json',arcname='vortex-native/vortex-overlay-report.json')
    for path in sorted(overlay.rglob('*')):
        if path.is_file() and '__pycache__' not in path.parts and path.suffix != '.pyc':
            archive.add(path,arcname='vortex-native/vortex-build-overlay/'+str(path.relative_to(overlay)))
print(output)
