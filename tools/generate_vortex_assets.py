#!/usr/bin/env python3
"""Generate VORTEX LAUNCHER's original pixel-art skin pack and intro sound.

Only Python's standard library is used so the assets can be reproduced on any
machine. The Minecraft skins use the modern 64x64 Java Edition UV layout.
"""
from __future__ import annotations

import math
import random
import struct
import wave
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SKIN_DIR = ROOT / "ZalithLauncher/src/main/assets/skins"
ASSET_DIR = ROOT / "ZalithLauncher/src/main/assets"
BRAND_DIR = ROOT / "assets/branding"


def rgba(hex_color: str) -> tuple[int, int, int, int]:
    value = hex_color.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


class Skin:
    def __init__(self) -> None:
        self.pixels = bytearray(64 * 64 * 4)

    def set(self, x: int, y: int, color: tuple[int, int, int, int]) -> None:
        if 0 <= x < 64 and 0 <= y < 64:
            offset = (y * 64 + x) * 4
            self.pixels[offset:offset + 4] = bytes(color)

    def rect(self, x: int, y: int, w: int, h: int, color: str) -> None:
        c = rgba(color)
        for py in range(y, y + h):
            for px in range(x, x + w):
                self.set(px, py, c)

    def clear_rect(self, x: int, y: int, w: int, h: int) -> None:
        for py in range(y, y + h):
            for px in range(x, x + w):
                offset = (py * 64 + px) * 4
                self.pixels[offset:offset + 4] = b"\0\0\0\0"

    def png(self, path: Path) -> None:
        def chunk(kind: bytes, data: bytes) -> bytes:
            return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

        rows = bytearray()
        for y in range(64):
            rows.append(0)  # PNG filter: None
            rows.extend(self.pixels[y * 64 * 4:(y + 1) * 64 * 4])
        png = b"\x89PNG\r\n\x1a\n"
        png += chunk(b"IHDR", struct.pack(">IIBBBBB", 64, 64, 8, 6, 0, 0, 0))
        png += chunk(b"IDAT", zlib.compress(bytes(rows), 9))
        png += chunk(b"IEND", b"")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(png)


def add_face(skin: Skin, skin_tone: str, shade: str, hair: str, eye: str) -> None:
    # Front face lives at (8,8); the hat layer is 32 pixels to the right.
    skin.rect(9, 10, 2, 1, "#F4F8F5")
    skin.rect(13, 10, 2, 1, "#F4F8F5")
    skin.rect(10, 10, 1, 1, eye)
    skin.rect(13, 10, 1, 1, eye)
    skin.rect(11, 13, 2, 1, shade)
    skin.rect(8, 8, 8, 1, shade)
    # Hair / hood frame on the outer layer.
    skin.rect(40, 8, 8, 2, hair)
    skin.rect(40, 10, 1, 4, hair)
    skin.rect(47, 10, 1, 4, hair)
    skin.rect(41, 8, 2, 1, skin_tone)


def add_outfit(skin: Skin, shirt: str, dark: str, accent: str, pants: str, boots: str) -> None:
    # Base body panels.
    skin.rect(16, 16, 24, 16, shirt)
    skin.rect(40, 16, 16, 16, shirt)
    skin.rect(0, 16, 16, 16, pants)
    skin.rect(32, 48, 16, 16, shirt)
    skin.rect(16, 48, 16, 16, pants)

    # Tailoring: dark shoulders, emerald/cyan stitch lines, cuffs and boots.
    skin.rect(16, 16, 24, 2, dark)
    skin.rect(40, 16, 16, 2, dark)
    skin.rect(32, 48, 16, 2, dark)
    skin.rect(24, 18, 2, 12, accent)
    skin.rect(20, 22, 8, 1, dark)
    skin.rect(20, 25, 8, 1, dark)
    skin.rect(44, 18, 2, 10, accent)
    skin.rect(36, 50, 2, 10, accent)
    skin.rect(4, 18, 2, 10, dark)
    skin.rect(20, 50, 2, 10, dark)
    skin.rect(0, 27, 16, 2, boots)
    skin.rect(16, 59, 16, 2, boots)

    # Outer jacket layer: opaque shell with a crisp accent yoke.
    skin.rect(16, 32, 24, 16, dark)
    skin.clear_rect(20, 36, 16, 12)
    skin.rect(16, 32, 24, 2, accent)
    skin.rect(16, 34, 2, 12, accent)
    skin.rect(38, 34, 2, 12, accent)


def make_skin(name: str, palette: dict[str, str], variant: int) -> None:
    skin = Skin()
    skin.rect(0, 0, 32, 16, palette["skin"])
    skin.rect(0, 0, 32, 2, palette["shade"])
    skin.rect(0, 2, 2, 14, palette["shade"])
    skin.rect(30, 2, 2, 14, palette["shade"])
    add_face(skin, palette["skin"], palette["shade"], palette["hair"], palette["eye"])
    add_outfit(skin, palette["shirt"], palette["dark"], palette["accent"], palette["pants"], palette["boots"])

    # Variant-specific silhouette details kept on the outer layer.
    if variant == 0:  # Verdant hood
        skin.rect(32, 0, 32, 8, palette["dark"])
        skin.rect(40, 8, 8, 1, palette["accent"])
    elif variant == 1:  # Obsidian techwear
        skin.rect(32, 0, 32, 8, palette["hair"])
        skin.rect(43, 8, 4, 1, palette["accent"])
        skin.rect(32, 32, 4, 4, palette["accent"])
    elif variant == 2:  # Ember scarf
        skin.rect(32, 0, 32, 8, palette["hair"])
        skin.rect(40, 14, 8, 2, palette["accent"])
        skin.rect(20, 32, 8, 2, palette["accent"])
    elif variant == 3:  # Frost fur hood
        skin.rect(32, 0, 32, 8, palette["hair"])
        skin.rect(40, 8, 8, 2, palette["hair"])
        skin.rect(40, 10, 1, 3, palette["hair"])
        skin.rect(47, 10, 1, 3, palette["hair"])
    else:  # Amethyst crown/hood
        skin.rect(32, 0, 32, 8, palette["hair"])
        skin.rect(40, 7, 2, 2, palette["accent"])
        skin.rect(44, 5, 2, 4, palette["accent"])
        skin.rect(48, 7, 2, 2, palette["accent"])

    skin.png(SKIN_DIR / f"{name}.png")


def generate_skins() -> None:
    palettes = [
        ("verdant", {"skin": "#C68B63", "shade": "#8A5A3D", "hair": "#17251C", "eye": "#7CF7C8", "shirt": "#0F5C3A", "dark": "#0A3D28", "accent": "#3DDC84", "pants": "#101713", "boots": "#050806"}),
        ("obsidian", {"skin": "#B97C57", "shade": "#7D4E37", "hair": "#0A0F12", "eye": "#67E8F9", "shirt": "#12181A", "dark": "#050807", "accent": "#67E8F9", "pants": "#0B1114", "boots": "#020304"}),
        ("ember", {"skin": "#D29A73", "shade": "#956344", "hair": "#2A1512", "eye": "#FFB199", "shirt": "#3A1512", "dark": "#1F0B0A", "accent": "#FF6B4A", "pants": "#171314", "boots": "#080606"}),
        ("frost", {"skin": "#E0B89A", "shade": "#AA8068", "hair": "#E8F5F2", "eye": "#8FF3FF", "shirt": "#DCEFEA", "dark": "#9FBDB6", "accent": "#8FF3FF", "pants": "#23413F", "boots": "#0B1C1B"}),
        ("amethyst", {"skin": "#A97054", "shade": "#71452F", "hair": "#1C1029", "eye": "#E9D5FF", "shirt": "#2A163D", "dark": "#170C26", "accent": "#C084FC", "pants": "#120D19", "boots": "#060408"}),
    ]
    for variant, (name, palette) in enumerate(palettes):
        make_skin(name, palette, variant)


def generate_intro_sound() -> None:
    sample_rate = 44100
    duration = 3.6
    count = int(sample_rate * duration)
    rng = random.Random(141403)
    samples = [0.0] * count

    # Low cinematic bed.
    for i in range(count):
        t = i / sample_rate
        bed = math.sin(2 * math.pi * 55 * t) * 0.10 + math.sin(2 * math.pi * 82.5 * t) * 0.035
        samples[i] += bed * min(1.0, t / 0.35) * min(1.0, (duration - t) / 0.65)

    # Filtered-noise riser into the logo reveal.
    previous = 0.0
    for i in range(count):
        t = i / sample_rate
        if 0.25 <= t <= 1.85:
            noise = rng.uniform(-1.0, 1.0)
            previous = previous * 0.86 + noise * 0.14
            env = ((t - 0.25) / 1.6) ** 2
            samples[i] += previous * env * 0.55

    # Soft impact at the wordmark arrival.
    impact_start = int(1.9 * sample_rate)
    for i in range(impact_start, min(count, impact_start + int(1.1 * sample_rate))):
        t = (i - impact_start) / sample_rate
        env = math.exp(-t * 5.2)
        samples[i] += math.sin(2 * math.pi * (68 - 18 * t) * t) * env * 0.42
        samples[i] += rng.uniform(-1.0, 1.0) * env * 0.08

    # Three clean confirmation tones.
    for start, frequency in ((2.02, 523.25), (2.24, 659.25), (2.46, 783.99)):
        start_i = int(start * sample_rate)
        length = int(0.85 * sample_rate)
        for i in range(start_i, min(count, start_i + length)):
            t = (i - start_i) / sample_rate
            env = (1 - math.exp(-t * 90)) * math.exp(-t * 5.8)
            samples[i] += math.sin(2 * math.pi * frequency * t) * env * 0.12

    # Final airy tail.
    tail_start = int(2.85 * sample_rate)
    previous = 0.0
    for i in range(tail_start, count):
        t = (i - tail_start) / sample_rate
        noise = rng.uniform(-1.0, 1.0)
        previous = previous * 0.93 + noise * 0.07
        samples[i] += previous * math.sin(math.pi * min(1.0, t / 0.75)) * 0.10

    peak = max(abs(value) for value in samples) or 1.0
    gain = 0.82 / peak
    pcm = bytearray()
    for value in samples:
        sample = int(max(-1.0, min(1.0, value * gain)) * 32767)
        pcm.extend(struct.pack("<h", sample))

    with wave.open(str(ASSET_DIR / "vortex_intro.wav"), "wb") as output:
        output.setnchannels(1)
        output.setsampwidth(2)
        output.setframerate(sample_rate)
        output.writeframes(pcm)


def generate_svg_masters() -> None:
    BRAND_DIR.mkdir(parents=True, exist_ok=True)
    mark = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" fill="none">
  <path fill="#3DDC84" d="M18 22h20l22 44 22-44h12L65 88H49L18 22Z"/>
  <path fill="#67E8F9" d="M47 22h8l11 27-8 16-11-43Z"/>
  <path fill="#3DDC84" d="M82 14h8v8h-8z"/>
</svg>
"""
    wordmark = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1400 260" fill="none">
  <text x="700" y="166" text-anchor="middle" font-family="DejaVu Sans, Arial, sans-serif" font-size="180" font-weight="700" letter-spacing="28" fill="#F4F8F5">VORTEX</text>
  <text x="700" y="232" text-anchor="middle" font-family="DejaVu Sans, Arial, sans-serif" font-size="42" font-weight="700" letter-spacing="18" fill="#3DDC84">LAUNCHER</text>
</svg>
"""
    (BRAND_DIR / "vortex_master_logo.svg").write_text(mark, encoding="utf-8")
    (BRAND_DIR / "vortex_wordmark.svg").write_text(wordmark, encoding="utf-8")


if __name__ == "__main__":
    generate_skins()
    generate_intro_sound()
    generate_svg_masters()
    print("Generated five 64x64 skins, intro WAV, and SVG brand masters.")
