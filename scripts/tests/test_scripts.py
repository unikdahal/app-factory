"""Run with: python3 -m unittest discover -s scripts/tests"""
import pathlib
import sys
import tempfile
import unittest
import xml.etree.ElementTree as ET

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent.parent))
from app_facts import facts  # noqa: E402
from check_app import AD_ID, ROOT, check, manifest_permissions  # noqa: E402
from phone_run import Phone, find, percents, product, read_steps  # noqa: E402


def steps(text):
    with tempfile.TemporaryDirectory() as folder:
        path = pathlib.Path(folder) / "shots.txt"
        path.write_text(text, encoding="utf-8")
        return read_steps(path)


class Walk(unittest.TestCase):
    def test_the_sum_for_grown_ups_is_solved(self):
        self.assertEqual(product(["Ask a grown-up", "What is 7 × 13?"]), 91)
        self.assertIsNone(product(["Answer", "2 x 3"]))

    def test_reads_steps(self):
        self.assertEqual(steps("# hi\n\ntap Play the phone\nback\nshot board\n"),
                         [(3, "tap", "Play the phone"), (4, "back", ""), (5, "shot", "board")])

    def test_rejects_bad_steps(self):
        for bad in ("jump", "tap", "back now", "shot Big Name", "shot a\nshot a", "swipe 1% 2%", "wait soon", "turn left"):
            with self.assertRaises(ValueError, msg=bad):
                steps(bad)

    def test_every_app_has_a_valid_walk_if_it_has_one(self):
        for path in ROOT.glob("apps/*/shots.txt"):
            read_steps(path)

    def test_looks_and_checks(self):
        self.assertEqual([s[1:] for s in steps("look dark\nshot a\ncheck a\nhold Home")],
                         [("look", "dark"), ("shot", "a"), ("check", "a"), ("hold", "Home")])
        for bad in ("look", "look sideways", "check start", "check a\ncheck a"):
            with self.assertRaises(ValueError, msg=bad):
                steps(bad)

    def test_waves_away_the_note_about_full_screen_and_nothing_else(self):
        phone, taps = Phone.__new__(Phone), []
        phone.shell = taps.append
        phone.wave_away(ET.fromstring('<hierarchy><node text="Got it" bounds="[0,0][10,20]"/></hierarchy>'))
        self.assertEqual(taps, [])
        phone.wave_away(ET.fromstring('<hierarchy><node text="Viewing full screen" bounds="[0,0][9,9]"/>'
                                      '<node text="Got it" bounds="[0,0][10,20]"/></hierarchy>'))
        self.assertEqual(taps, ["input tap 5 10"])

    def test_percents(self):
        self.assertEqual(percents("50% 7.5%"), [50.0, 7.5])
        self.assertEqual(percents("50% off"), [])

    def test_exact_match_wins(self):
        tree = ET.fromstring('<hierarchy><node text="Play again" bounds="[0,0][9,9]"/>'
                             '<node content-desc="play" bounds="[1,2][3,4]"/><node text="Play" bounds="[0,0][0,0]"/></hierarchy>')
        self.assertEqual(find(tree, "Play"), (1, 2, 3, 4))
        self.assertEqual(find(tree, "again"), (0, 0, 9, 9))
        self.assertIsNone(find(tree, "Stop"))


class Manifest(unittest.TestCase):
    def test_removed_is_not_asked(self):
        asked, removed = manifest_permissions(
            f'<!-- <uses-permission android:name="x.Commented"/> -->\n<uses-permission\n android:name="{AD_ID}" tools:node="remove" />'
            '<uses-permission android:name="android.permission.VIBRATE"/>')
        self.assertEqual((asked, removed), ({"android.permission.VIBRATE"}, {AD_ID}))

    def test_compiled_xml_in_build_is_skipped(self):
        folder = ROOT / "apps/mancala/app/build/test-scripts"
        folder.mkdir(parents=True, exist_ok=True)
        binary = folder / "compiled.xml"
        try:
            binary.write_bytes(b"\x03\x00\xca\x03")
            check("mancala", store=True)
        finally:
            binary.unlink()
            folder.rmdir()

    def test_facts_flag_location(self):
        with tempfile.TemporaryDirectory() as folder:
            path = pathlib.Path(folder) / "badging.txt"
            path.write_text('package: name=\'a.b.c\' versionCode=\'1\'\nminSdkVersion:\'26\'\ntargetSdkVersion:\'36\'\n'
                            'uses-permission: name=\'android.permission.ACCESS_FINE_LOCATION\'\n', encoding="utf-8")
            report, strange, bad = facts("mancala", path)
        self.assertIn("a.b.c", report)
        self.assertEqual(strange, ["android.permission.ACCESS_FINE_LOCATION"])
        self.assertEqual(len(bad), 1)


if __name__ == "__main__":
    unittest.main()
