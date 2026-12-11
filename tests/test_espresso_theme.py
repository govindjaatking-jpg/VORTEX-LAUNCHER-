"""Resource/contrast guards for the Espresso presentation layer."""
from pathlib import Path
import unittest
import xml.etree.ElementTree as ET
R = Path('ZalithLauncher/src/main/res')

def colors(path):
    return {e.attrib['name']: e.text for e in ET.parse(path).getroot() if e.tag == 'color'}

def luminance(h):
    rgb = [int(h[i:i+2], 16) / 255 for i in (1, 3, 5)]
    rgb = [x/12.92 if x <= .04045 else ((x+.055)/1.055)**2.4 for x in rgb]
    return sum(x*w for x,w in zip(rgb, (.2126,.7152,.0722)))

def contrast(a,b):
    a,b=sorted((luminance(a),luminance(b)))
    return (b+.05)/(a+.05)

class EspressoThemeTests(unittest.TestCase):
    def test_xml_parses(self):
        for path in R.rglob('*.xml'):
            with self.subTest(path=path): ET.parse(path)

    def test_day_night_share_palette(self):
        self.assertEqual(colors(R/'values/colors.xml'), colors(R/'values-night/colors_night.xml'))

    def test_text_contrast(self):
        c=colors(R/'values/espresso_colors.xml')
        for surface in ['bg','secondary','card','elevated','button','accent_secondary']:
            self.assertGreaterEqual(contrast(c['espresso_text'], c['espresso_'+surface]),4.5,surface)
        for surface in ['bg','secondary','card']:
            self.assertGreaterEqual(contrast(c['espresso_text_secondary'],c['espresso_'+surface]),4.5,surface)

    def test_settings_share_tokens(self):
        for value in colors(R/'values/horizon_colors.xml').values():
            self.assertTrue(value.startswith('@color/'), value)

    def test_layouts_have_no_hardcoded_colors(self):
        import re
        for path in (R/'layout').glob('*.xml'):
            self.assertFalse(re.search(r'"#[0-9a-fA-F]{3,8}"',path.read_text()),path)

if __name__ == '__main__': unittest.main()
