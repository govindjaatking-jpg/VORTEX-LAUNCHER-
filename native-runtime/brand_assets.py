#!/usr/bin/env python3
"""Generate original VORTEX PNG icons with the standard library (no upstream artwork)."""
import struct
import zlib
from pathlib import Path


def chunk(kind, data):
    return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff)


def icon_png(size):
    rows = []
    # A cream V with a bronze inset on espresso. Coordinates are resolution-independent.
    for y in range(size):
        row = bytearray()
        for x in range(size):
            u, v = (x + .5) / size, (y + .5) / size
            color = (18, 13, 10, 255)
            if .24 <= v <= .78:
                half = .32 * (.78 - v) / .54
                distance = abs(u - .5)
                if max(0, half - .105) <= distance <= half:
                    color = (244, 232, 217, 255)
            if .26 <= v <= .43 and abs(u - .5) < .12 * (.43 - v) / .17:
                color = (167, 123, 89, 255)
            row.extend(color)
        rows.append(b'\0' + row)
    return b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', size, size, 8, 6, 0, 0, 0)) + chunk(b'IDAT', zlib.compress(b''.join(rows), 9)) + chunk(b'IEND', b'')


def write_icons(source):
    for size in (48, 128, 256):
        path = source / f'packaging/icons/hicolor/{size}x{size}/apps/horizon.png'
        if not path.is_file():
            raise ValueError('Missing expected upstream launcher icon: ' + str(path))
    for size in (48, 128, 256):
        path = source / f'packaging/icons/hicolor/{size}x{size}/apps/horizon.png'
        path.write_bytes(icon_png(size))
