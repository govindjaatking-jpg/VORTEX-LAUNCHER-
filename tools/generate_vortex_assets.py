#!/usr/bin/env python3
"""Generate VORTEX LAUNCHER's original pixel-art skin pack and intro sound.

Only Python's standard library is used so the assets can be reproduced on any
machine. The Minecraft skins use the modern 64x64 Java Edition UV layout.
"""
from __future__ import annotations

import json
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
        ("verdant", {"skin": "#C68B63", "shade": "#8A5A3D", "hair": "#17251C", "eye": "#7CF7C8", "shirt": "#0F5C3A", "dark": "#0A3D28", "accent": "#8B5CF6", "pants": "#101713", "boots": "#050806"}),
        ("obsidian", {"skin": "#B97C57", "shade": "#7D4E37", "hair": "#0A0F12", "eye": "#C6FF4A", "shirt": "#12181A", "dark": "#050807", "accent": "#C6FF4A", "pants": "#0B1114", "boots": "#020304"}),
        ("ember", {"skin": "#D29A73", "shade": "#956344", "hair": "#2A1512", "eye": "#FFB199", "shirt": "#3A1512", "dark": "#1F0B0A", "accent": "#FF6B4A", "pants": "#171314", "boots": "#080606"}),
        ("frost", {"skin": "#E0B89A", "shade": "#AA8068", "hair": "#E8F5F2", "eye": "#8FF3FF", "shirt": "#DCEFEA", "dark": "#9FBDB6", "accent": "#8FF3FF", "pants": "#23413F", "boots": "#0B1C1B"}),
        ("amethyst", {"skin": "#A97054", "shade": "#71452F", "hair": "#1C1029", "eye": "#E9D5FF", "shirt": "#2A163D", "dark": "#170C26", "accent": "#C084FC", "pants": "#120D19", "boots": "#060408"}),
    ]
    for variant, (name, palette) in enumerate(palettes):
        make_skin(name, palette, variant)


def generate_wordmark() -> None:
    """Render an original crisp pixel wordmark with no external dependencies."""
    glyphs = {
        "V": ["10001", "10001", "10001", "10001", "10001", "01010", "00100"],
        "O": ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
        "R": ["11110", "10001", "10001", "11110", "10100", "10010", "10001"],
        "T": ["11111", "00100", "00100", "00100", "00100", "00100", "00100"],
        "E": ["11111", "10000", "10000", "11110", "10000", "10000", "11111"],
        "X": ["10001", "10001", "01010", "00100", "01010", "10001", "10001"],
        "L": ["10000", "10000", "10000", "10000", "10000", "10000", "11111"],
        "A": ["01110", "10001", "10001", "11111", "10001", "10001", "10001"],
        "U": ["10001", "10001", "10001", "10001", "10001", "10001", "01110"],
        "N": ["10001", "11001", "11001", "10101", "10011", "10011", "10001"],
        "C": ["01111", "10000", "10000", "10000", "10000", "10000", "01111"],
        "H": ["10001", "10001", "10001", "11111", "10001", "10001", "10001"],
    }
    width, height = 680, 210
    pixels = bytearray(width * height * 4)

    def rect(x: int, y: int, w: int, h: int, color: tuple[int, int, int, int]) -> None:
        for py in range(max(0, y), min(height, y + h)):
            for px in range(max(0, x), min(width, x + w)):
                offset = (py * width + px) * 4
                pixels[offset:offset + 4] = bytes(color)

    def text(value: str, y: int, scale: int, spacing: int, color: tuple[int, int, int, int], shadow: bool) -> None:
        text_width = len(value) * 5 * scale + (len(value) - 1) * spacing
        x = (width - text_width) // 2
        if shadow:
            for char in value:
                pattern = glyphs[char]
                for row, line in enumerate(pattern):
                    for col, bit in enumerate(line):
                        if bit == "1":
                            rect(x + col * scale + 6, y + row * scale + 6, scale, scale, (42, 29, 77, 255))
                x += 5 * scale + spacing
            x = (width - text_width) // 2
        for char in value:
            pattern = glyphs[char]
            for row, line in enumerate(pattern):
                for col, bit in enumerate(line):
                    if bit == "1":
                        rect(x + col * scale, y + row * scale, scale, scale, color)
            x += 5 * scale + spacing

    text("VORTEX", 22, 16, 16, (245, 243, 255, 255), True)
    text("LAUNCHER", 150, 4, 6, (198, 255, 74, 255), False)

    def chunk(kind: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

    rows = bytearray()
    for y in range(height):
        rows.append(0)
        rows.extend(pixels[y * width * 4:(y + 1) * width * 4])
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(bytes(rows), 9))
    png += chunk(b"IEND", b"")
    output = ROOT / "ZalithLauncher/src/main/res/drawable/app_name_title.png"
    output.write_bytes(png)
    (BRAND_DIR / "vortex_wordmark.png").write_bytes(png)


def generate_control_layout() -> None:
    """Original compact touch layout: one joystick and a small glass action cluster."""
    def button(name: str, key: int, x: str, y: str, *, toggle: bool = False) -> dict:
        return {
            "bgColor": 0x66101823,
            "cornerRadius": 100,
            "dynamicX": x,
            "dynamicY": y,
            "height": 48,
            "isDynamicBtn": False,
            "isHideable": False,
            "isSwipeable": False,
            "isToggle": toggle,
            "keycodes": [key, 0, 0, 0],
            "name": name,
            "opacity": 0.92,
            "passThruEnabled": False,
            "strokeColor": 0x668B5CF6,
            "strokeWidth": 1.2,
            "width": 48,
            "displayInGame": True,
            "displayInMenu": True,
        }

    layout = {
        "mControlDataList": [
            button("Keyboard", -1, "${margin}", "${margin}"),
            button("Chat", 84, "${margin} * 2 + ${width}", "${margin}"),
            button("GUI", -2, "${right}", "${margin}"),
            button("Sneak", 341, "${right} - ${margin} * 2 - ${width} * 2", "${bottom} - ${margin} * 3 - ${height} * 3"),
            button("Sprint", 340, "${right} - ${margin} - ${width}", "${bottom} - ${margin} * 3 - ${height} * 3", toggle=True),
            button("Jump", 32, "${right} - ${margin} - ${width}", "${bottom} - ${margin} * 2 - ${height} * 2"),
            button("Use", 69, "${right} - ${margin} * 2 - ${width} * 2", "${bottom} - ${margin} * 2 - ${height} * 2"),
            button("Inv", 69, "${right} - ${margin} * 2 - ${width} * 2", "${bottom} - ${margin} - ${height}"),
            button("Attack", -3, "${right} - ${margin} - ${width}", "${bottom} - ${margin} - ${height}"),
        ],
        "mControlInfoDataList": {
            "author": "Vortex",
            "desc": "Original VORTEX Velocity touch controls with a compact joystick and action cluster",
            "name": "VORTEX Velocity",
            "version": "2.0",
        },
        "mDrawerDataList": [],
        "mJoystickDataList": [{
            "absolute": False,
            "bgColor": 0x55101823,
            "cornerRadius": 100,
            "dynamicX": "${margin}",
            "dynamicY": "${bottom} - ${margin} - ${height}",
            "displayInGame": True,
            "displayInMenu": True,
            "forwardLock": True,
            "height": 116,
            "isDynamicBtn": False,
            "isHideable": True,
            "isSwipeable": False,
            "isToggle": False,
            "keycodes": [0, 0, 0, 0],
            "name": "Move",
            "opacity": 0.9,
            "passThruEnabled": False,
            "strokeColor": 0x558B5CF6,
            "strokeWidth": 1.2,
            "width": 116,
        }],
        "scaledAt": 100.0,
        "version": 8,
    }
    content = json.dumps(layout, separators=(",", ":"))
    (ASSET_DIR / "default.json").write_text(content, encoding="utf-8")
    (ASSET_DIR / "vortex_controls.json").write_text(content, encoding="utf-8")


def generate_intro_sound() -> None:
    """A soft, warm three-note startup chime with no noise or hard impacts."""
    sample_rate = 44100
    duration = 2.8
    count = int(sample_rate * duration)
    samples = [0.0] * count

    # Quiet warm pad under the chime.
    for i in range(count):
        t = i / sample_rate
        fade = min(1.0, t / 0.45) * min(1.0, (duration - t) / 0.85)
        pad = math.sin(2 * math.pi * 130.81 * t) * 0.035
        pad += math.sin(2 * math.pi * 196.00 * t) * 0.018
        samples[i] += pad * fade

    # A major arpeggio: rounded sine tones, slow attack and smooth exponential decay.
    for start, frequency in ((0.35, 440.00), (0.62, 554.37), (0.89, 659.25)):
        start_i = int(start * sample_rate)
        length = int(1.65 * sample_rate)
        for i in range(start_i, min(count, start_i + length)):
            t = (i - start_i) / sample_rate
            attack = 1.0 - math.exp(-t * 55.0)
            env = attack * math.exp(-t * 3.1)
            tone = math.sin(2 * math.pi * frequency * t)
            tone += math.sin(2 * math.pi * frequency * 2.0 * t) * 0.12
            samples[i] += tone * env * 0.16

    # Gentle high shimmer, kept well below the main notes.
    for start, frequency in ((1.05, 880.00), (1.32, 1108.73)):
        start_i = int(start * sample_rate)
        length = int(1.2 * sample_rate)
        for i in range(start_i, min(count, start_i + length)):
            t = (i - start_i) / sample_rate
            env = (1.0 - math.exp(-t * 70.0)) * math.exp(-t * 4.2)
            samples[i] += math.sin(2 * math.pi * frequency * t) * env * 0.035

    peak = max(abs(value) for value in samples) or 1.0
    gain = 0.58 / peak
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
  <path fill="#080B12" d="M24 28h20v12h10v12h10v12h10v16H58v-8H48v-12H38V48H28V36h-4z"/>
  <path fill="#080B12" d="M64 28h20v8h-4v-8h-8v12H64v12H54v12H44v12h-6V72h10V60h10V48h10V36z"/>
  <path fill="#7C8494" d="M20 24h20v12h10v12h10v12h10v12h-6V60H54V48H44V36H34V24z"/>
  <path fill="#D7DCE7" d="M20 20h16v8h10v12h10v12h10v12h-6V52H50V40H40V28H30V20z"/>
  <path fill="#63B84A" d="M20 16h16v4h-6v8h-10z"/>
  <path fill="#3E7D36" d="M20 28h10v4H20z"/>
  <path fill="#D7DCE7" d="M72 20h16v8h-10v-8h-6zM68 28h10v8H68zM58 36h10v8H58zM48 44h10v8H48zM38 52h10v8H38z"/>
  <path fill="#63B84A" d="M72 16h16v4H72z"/>
  <path fill="#3E7D36" d="M78 20h10v4H78z"/>
  <path fill="#8B5CF6" d="M48 68h12v8h8v8H40v-8h8z"/>
  <path fill="#C6FF4A" d="M52 72h4v8h-4z"/>
</svg>
"""
    wordmark = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1400 260" fill="none">
  <text x="700" y="166" text-anchor="middle" font-family="DejaVu Sans, Arial, sans-serif" font-size="180" font-weight="700" letter-spacing="28" fill="#F5F3FF">VORTEX</text>
  <text x="700" y="232" text-anchor="middle" font-family="DejaVu Sans, Arial, sans-serif" font-size="42" font-weight="700" letter-spacing="18" fill="#C6FF4A">LAUNCHER</text>
</svg>
"""
    (BRAND_DIR / "vortex_master_logo.svg").write_text(mark, encoding="utf-8")
    (BRAND_DIR / "vortex_wordmark.svg").write_text(wordmark, encoding="utf-8")


if __name__ == "__main__":
    generate_skins()
    generate_wordmark()
    generate_control_layout()
    generate_intro_sound()
    generate_svg_masters()
    print("Generated five 64x64 skins, pixel wordmark, compact controls, intro WAV, and SVG brand masters.")
