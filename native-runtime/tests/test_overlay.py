import importlib.util
from pathlib import Path
import unittest

spec = importlib.util.spec_from_file_location('overlay', Path(__file__).parents[1]/'apply_overlay.py')
m = importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)

class OverlayTests(unittest.TestCase):
    def test_exact_replacements_fail_closed(self):
        for text in ('missing', 'xx'):
            with self.assertRaises(ValueError): m.replace_once(text, 'x', 'y')
        self.assertEqual(m.replace_once('x', 'x', 'y'), 'y')

    def test_all_modes_share_espresso(self):
        source = '\n'.join(f'pub const {n}: {t} = {t} {{\n    page: 0xffffff,\n    ink: 0x000000,\n    dark: false,\n}};'
            for n,t in [('LIGHT','Palette'),('DARK','Palette'),('BLOCKS_LIGHT','Blocks'),('BLOCKS_DARK','Blocks')])
        result = m.theme_overlay(source)
        self.assertEqual(result.count('page: 0x120d0a'), 4)
        self.assertEqual(result.count('ink: 0xf4e8d9'), 4)
        self.assertNotIn('dark: false', result)

    def test_missing_palette_rejected(self):
        with self.assertRaises(ValueError): m.theme_overlay('')

    def test_unknown_token_rejected(self):
        with self.assertRaises(ValueError):
            m.theme_overlay('pub const LIGHT: Palette = Palette {\n unknown: 0xffffff,\n};')

if __name__ == '__main__': unittest.main()
