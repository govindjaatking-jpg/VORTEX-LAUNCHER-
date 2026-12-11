"""Regression guard for injected JVM defaults; no Android SDK required."""
import pathlib
import unittest

SOURCE = pathlib.Path('ZalithLauncher/src/main/java/net/kdt/pojavlaunch/utils/JREUtils.java').read_text()

class LaunchDefaultsTest(unittest.TestCase):
    def test_no_injected_experimental_g1_flags(self):
        self.assertNotIn('userArgs.add("-XX:G1NewSizePercent', SOURCE)
        self.assertNotIn('userArgs.add("-XX:G1MaxNewSizePercent', SOURCE)
        self.assertNotIn('userArgs.add("-XX:+UseG1GC', SOURCE)

    def test_initial_heap_never_exceeds_maximum(self):
        self.assertIn('Math.min(maxHeapMb, Math.max(64, maxHeapMb / 2))', SOURCE)
        for configured in (1, 32, 64, 128, 256, 512, 1024, 4096, 8192):
            maximum = max(1, configured)
            initial = min(maximum, max(64, maximum // 2))
            self.assertGreater(initial, 0)
            self.assertLessEqual(initial, maximum)

if __name__ == '__main__':
    unittest.main()
