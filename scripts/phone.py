#!/usr/bin/env python3
"""Walk through an app on an emulator: take the store screenshots and catch crashes.

Usage: phone.py <out-folder>
CI starts the emulator and installs the app first. The walk is scripts/walk.txt, one step per line:

  tap Play the phone      tap the element with this text or description (exact first, then "contains")
  tap 50% 80%             tap a place on the screen
  hold 90% 10%            press for two seconds, on a place or on an element as with tap
  swipe 50% 80% 50% 30%   drag from one place to another
  type 12                 type into the focused field, then close the keyboard if it is open
  back                    the system Back button
  wait 2                  seconds
  see Final count         fail unless this is on the screen within 10 seconds
  gate                    solve the sum that keeps children out, and go on to what is behind it
  restart                 kill the app and open it again, to prove that nothing is lost
  turn sideways           lay the phone on its side. "turn upright" puts it back
  shot board              save the screen as a store screenshot. The order in the file is the order in the store
  look dark               from here on: dark, light, large-text or normal-text
  check settings          save the screen as check-settings.png, for a look and not for the store
  screen off            turn the screen off, "screen on" wakes it
  alarms 5              fail unless Android holds at least this many alarms of ours
  reboot                restart the whole phone, to prove that alarms come back
  allow                 allow notifications, as a tap on Allow would
  front RingActivity    fail unless this screen of ours is in front
  shell <command>       run a command on the phone
  # comment

The phone is offline, so no ad or consent form is in the pictures. The size is 1080x1920.
After the walk it opens the app as it is, in landscape, in dark mode and with text at 200%, for a look (check-*.png).
"""
import pathlib
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
WIDTH, HEIGHT = 1080, 1920
STEPS = {"tap", "hold", "swipe", "type", "back", "wait", "see", "gate", "restart", "shot", "turn", "look", "check", "screen", "alarms", "reboot", "allow", "shell", "front"}
LOOKS = {
    "dark": "cmd uimode night yes",
    "light": "cmd uimode night no",
    "large-text": "settings put system font_scale 2.0",
    "normal-text": "settings put system font_scale 1.0",
}
# The screens that are opened after every walk have these names.
OPENED = {"start", "landscape", "dark", "large-text"}


def read_steps(path):
    """[(line number, verb, rest)]. Raises ValueError on a line it doesn't understand."""
    steps, names = [], set()
    for number, raw in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        verb, _, rest = line.partition(" ")
        rest = rest.strip()
        if verb not in STEPS:
            raise ValueError(f"line {number}: no step called {verb!r}")
        if (verb in {"back", "gate", "restart", "reboot", "allow"}) == bool(rest):
            raise ValueError(f"line {number}: wrong use of {verb}")
        if verb in {"shot", "check"}:
            if not re.fullmatch(r"[a-z0-9-]+", rest) or (verb, rest) in names or (verb == "check" and rest in OPENED):
                raise ValueError(f"line {number}: a {verb} needs its own name in lowercase, digits and hyphens")
            names.add((verb, rest))
        if verb == "look" and rest not in LOOKS:
            raise ValueError(f"line {number}: look takes one of {', '.join(LOOKS)}")
        if verb == "wait":
            float(rest)
        if verb == "turn" and rest not in {"sideways", "upright"}:
            raise ValueError(f"line {number}: turn sideways or turn upright")
        if verb == "swipe" and len(percents(rest)) != 4:
            raise ValueError(f"line {number}: {verb} needs places such as 50% 80%")
        steps.append((number, verb, rest))
    return steps


def percents(text):
    parts = text.split()
    return [float(p[:-1]) for p in parts] if parts and all(re.fullmatch(r"\d+(\.\d+)?%", p) for p in parts) else []


def product(labels):
    """The answer to core/ui's question for grown-ups, or None when it isn't asked."""
    for label in labels:
        sum_ = re.search(r"(\d+) × (\d+)", label)
        if sum_:
            return int(sum_.group(1)) * int(sum_.group(2))
    return None


def find(tree, wanted):
    """The bounds of the best match for a text or description, or None."""
    exact, part = None, None
    for node in tree.iter("node"):
        for label in (node.get("text") or "", node.get("content-desc") or ""):
            box = tuple(map(int, re.findall(r"-?\d+", node.get("bounds") or "")))
            if len(box) != 4 or box[2] <= box[0] or box[3] <= box[1]:
                continue
            if label.strip().lower() == wanted.lower():
                exact = exact or box
            elif wanted.lower() in label.lower():
                part = part or box
    return exact or part


class Phone:
    def __init__(self, package):
        self.package = package

    def adb(self, *args, binary=False, check=True):
        done = subprocess.run(["adb", *args], capture_output=True, timeout=90)
        if check and done.returncode:
            raise RuntimeError(f"adb {' '.join(args)}: {done.stderr.decode(errors='replace').strip()}")
        return done.stdout if binary else done.stdout.decode("utf-8", errors="replace")

    def shell(self, command, check=True):
        return self.adb("shell", command, check=check)

    def prepare(self):
        for command in ("cmd connectivity airplane-mode enable", f"wm size {WIDTH}x{HEIGHT}", "wm density 420",
                        "settings put system accelerometer_rotation 0", "settings put system user_rotation 0",
                        "settings put secure show_ime_with_hard_keyboard 0", "settings put global sysui_demo_allowed 1",
                        "settings put global hide_error_dialogs 1"):
            self.shell(command)
        self.adb("root", check=False)
        time.sleep(3)
        subprocess.run(["adb", "wait-for-device"], timeout=60)
        self.shell("settings put global auto_time 0; settings put global auto_time_zone 0; setprop persist.sys.timezone Europe/Berlin", check=False)
        self.shell("date 011217202027.00", check=False)
        self.shell("logcat -b all -c", check=False)

    def tidy_bar(self):
        """An empty status bar: no clock, no icons. A change of text size or theme resets it, so do it before each picture."""
        self.shell("cmd statusbar send-disable-flag clock system-icons notification-icons", check=False)
        time.sleep(0.5)

    def open(self):
        name = self.shell(f"cmd package resolve-activity --brief {self.package}").strip().splitlines()[-1]
        self.shell(f"am start -W -n {name}")
        time.sleep(3)

    def held(self):
        text = self.shell("dumpsys alarm", check=False)
        ours = [line for line in text.splitlines() if re.match(r"\s*(RTC|ELAPSED)\w* #\d+: Alarm\{", line) and self.package in line]
        if not ours:
            print("\n".join(line for line in text.splitlines() if self.package in line)[:3000])
        return len(ours)

    def close(self):
        # Home first, so the app saves as it would for a person.
        self.shell("input keyevent KEYCODE_HOME")
        time.sleep(1)
        self.shell(f"am force-stop {self.package}")

    def tree(self):
        for _ in range(5):
            text = self.shell("uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; cat /sdcard/ui.xml; rm -f /sdcard/ui.xml", check=False)
            if "<hierarchy" in text:
                return ET.fromstring(text[text.index("<hierarchy"):])
            time.sleep(1)
        raise RuntimeError("the screen never came to rest, so it couldn't be read. Use places such as tap 50% 80%")

    def labels(self):
        found = [(n.get("text") or n.get("content-desc") or "").strip() for n in self.tree().iter("node")]
        return [label for label in dict.fromkeys(found) if label]

    def wait_for(self, wanted, seconds, scroll=False):
        end = time.time() + seconds
        tries = 0
        while True:
            tree = self.tree()
            box = find(tree, wanted)
            if box:
                return box
            if self.wave_away(tree):
                end = time.time() + seconds  # what was under it gets its full time
            if time.time() > end and (not scroll or tries >= 8):
                raise RuntimeError(f"{wanted!r} isn't on the screen. What is there: {self.labels()[:40]}")
            if scroll and time.time() > end - seconds / 2:
                tries += 1
                self.shell(f"input swipe {WIDTH // 2} {HEIGHT * 3 // 4} {WIDTH // 2} {HEIGHT * 2 // 5} 400")
            time.sleep(0.7)

    def wave_away(self, tree):
        """Returns whether something was in the way. What the phone itself puts over the app: a launcher that hangs, or a note about full screen. Neither says anything about the app."""
        hung = next((n.get("text") for n in tree.iter("node") if "isn't responding" in (n.get("text") or "")), None)
        button = find(tree, "Wait") if hung else None
        if button and not self.crash():
            print(f"Dismissed: {hung}")
            self.shell(f"input tap {(button[0] + button[2]) // 2} {(button[1] + button[3]) // 2}")
            return True
        # Android explains full screen once, but not on every run. A walk may still tap "Got it" itself.
        note = find(tree, "Got it") if find(tree, "Viewing full screen") else None
        if note:
            print("Dismissed: Android's note about full screen")
            self.shell(f"input tap {(note[0] + note[2]) // 2} {(note[1] + note[3]) // 2}")
            return True
        return False

    def crash(self):
        text = self.adb("logcat", "-d", "-b", "crash", check=False)
        if self.package in text:
            lines = [re.sub(r"^.*AndroidRuntime: ", "", line) for line in text.splitlines()]
            causes = [line for line in lines if line.startswith("Caused by")]
            return "\n".join(lines[1:6] + causes)
        frozen = [line for line in self.adb("logcat", "-d", "-b", "system", check=False).splitlines()
                  if "ANR in " + self.package in line]
        return frozen[0] if frozen else None

    def picture(self, path):
        from PIL import Image
        import io
        self.tidy_bar()
        image = Image.open(io.BytesIO(self.adb("exec-out", "screencap", "-p", binary=True)))
        image.convert("RGB").save(path)  # Play wants no transparency

    def do(self, verb, rest):
        spots = percents(rest) if verb in {"tap", "hold", "swipe"} else []
        xy = [round(p / 100 * (WIDTH, HEIGHT)[i % 2]) for i, p in enumerate(spots)]
        if verb in {"tap", "hold"} and not xy:
            box = self.wait_for(rest, 8, scroll=True)
            xy = [(box[0] + box[2]) // 2, (box[1] + box[3]) // 2]
        if verb == "tap":
            self.shell(f"input tap {xy[0]} {xy[1]}")
            time.sleep(0.8)
        elif verb == "hold":
            self.shell(f"input swipe {xy[0]} {xy[1]} {xy[0]} {xy[1]} 2000")
        elif verb == "swipe":
            self.shell("input swipe {} {} {} {} 500".format(*xy))
            time.sleep(0.8)
        elif verb == "type":
            self.shell("input text '" + rest.replace("'", "").replace(" ", "%s") + "'")
            time.sleep(0.5)
            if "mInputShown=true" in self.shell("dumpsys input_method", check=False):
                self.shell("input keyevent KEYCODE_BACK")
                time.sleep(0.5)
        elif verb == "back":
            self.shell("input keyevent KEYCODE_BACK")
            time.sleep(0.8)
        elif verb == "wait":
            time.sleep(float(rest))
        elif verb == "turn":
            self.shell(f"cmd window user-rotation lock {1 if rest == 'sideways' else 0}")
            time.sleep(2)
        elif verb == "see":
            self.wait_for(rest, 10)
        elif verb == "gate":
            self.wait_for("×", 8)
            answer = product(self.labels())
            self.do("tap", "Answer")
            self.do("type", str(answer))
            self.do("tap", "Continue")
        elif verb == "look":
            self.shell(LOOKS[rest])
            time.sleep(2)
        elif verb == "screen":
            self.shell("input keyevent " + ("KEYCODE_SLEEP" if rest == "off" else "KEYCODE_WAKEUP"))
            time.sleep(1)
        elif verb == "alarms":
            held = self.held()
            print(f"Android holds {held} alarms")
            if held < int(rest):
                raise RuntimeError(f"Android holds {held} alarms of ours, expected at least {rest}")
        elif verb == "front":
            # Works on a phone that is still locked, where the words on the screen can't be read.
            top = [line for line in self.shell("dumpsys activity activities", check=False).splitlines() if "ResumedActivity" in line]
            if not any(rest in line for line in top):
                raise RuntimeError(f"{rest} isn't in front: {top}")
        elif verb == "shell":
            print(self.shell(rest, check=False).strip()[:500])
            time.sleep(1)
        elif verb == "allow":
            self.shell(f"pm grant {self.package} android.permission.POST_NOTIFICATIONS")
        elif verb == "reboot":
            self.adb("reboot")
            time.sleep(15)
            subprocess.run(["adb", "wait-for-device"], timeout=240)
            for _ in range(90):
                if self.shell("getprop sys.boot_completed", check=False).strip() == "1":
                    break
                time.sleep(2)
            time.sleep(25)
            self.shell("input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard", check=False)
        elif verb == "restart":
            self.close()
            self.open()


def run(package, out):
    out.mkdir(parents=True, exist_ok=True)
    phone = Phone(package)
    phone.prepare()
    phone.open()
    count = 0
    walk = ROOT / "scripts/walk.txt"
    # An app without a walk still gets opened, which is enough to catch a release build that crashes at once.
    for number, verb, rest in read_steps(walk) if walk.exists() else []:
        try:
            if verb == "shot":
                time.sleep(0.8)
                count += 1
                phone.picture(out / f"{count}-{rest}.png")
            elif verb == "check":
                time.sleep(0.8)
                phone.picture(out / f"check-{rest}.png")
            else:
                phone.do(verb, rest)
            problem = phone.crash()
        except Exception as error:  # noqa: BLE001 - every failure needs the picture
            problem = phone.crash() or str(error)
        if problem:
            phone.picture(out / "failed.png")
            return f"walk.txt line {number} ({verb} {rest}): {problem}"
    looks = {
        "start": ("true", "true"),
        "landscape": ("cmd window user-rotation lock 1", "cmd window user-rotation lock 0"),
        "dark": ("cmd uimode night yes", "cmd uimode night no"),
        "large-text": ("settings put system font_scale 2.0", "settings put system font_scale 1.0"),
    }
    for name, (on, off) in looks.items():
        phone.close()
        phone.shell(on)
        phone.open()
        if name == "landscape":
            phone.shell(on)  # again, because the home screen can turn it back
            time.sleep(2)
        phone.picture(out / f"check-{name}.png")
        problem = phone.crash()
        phone.shell(off)
        if problem:
            return f"opening the app with {name}: {problem}"
    return None


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    failure = run("com.inkfernstudio.shiftcalendar", pathlib.Path(sys.argv[1]))
    if failure:
        print(f"e: {failure}")
        safe = failure.replace("%", "%25").replace("\n", "%0A")
        print(f"::error title=Phone run::{safe}")
        sys.exit(1)
    print("Walk finished without a crash")
