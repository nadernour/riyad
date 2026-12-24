"""Screenshot the app's main screens on one device, light theme then dark.

    python3 tools/screenshots.py SERIAL APK OUTDIR

SERIAL is a device from `adb devices`, such as emulator-5554. The script
installs APK, clears the app's data, bookmarks the first hadith, then saves
OUTDIR/{light,dark}-N-NAME.png for 7 screens: hadith, menu, chapters, search
(for hadith 12), bookmarks, about and the text panel. Both themes are chosen in that
panel, since Android before 10 has no system dark mode.

It finds buttons by their labels in a uiautomator dump, so it follows the
app's labels: change the constants below when the app's labels change.

The test devices (emulators, in ~/.android/avd):
    Old_Phone_API_24        Android 7.0, 1080x1920
    Medium_Phone_API_37.0   Android API 37, 1080x2400
    Tablet_API_36           Android 16, 2560x1600
`python3 tools/dev.py screenshots DEVICE` builds the app, starts the emulator and
runs this script, with ANDROID_HOME set to the SDK's folder: set it yourself to run
this by hand. To start an emulator by hand, without a window:
    android emulator start --headless Medium_Phone_API_37.0
"""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

SERIAL, APK, OUT = sys.argv[1:4]
ADB = os.path.join(os.environ["ANDROID_HOME"], "platform-tools", "adb")
PKG = "com.nad.riyadalsalheen"

# The app's labels (ui/): menu, bookmark, search, then the menu's items
MENU = "القائمة"
BOOKMARK = "المفضلة"
SEARCH = "بحث"
CHAPTERS = "الأبواب"
ABOUT = "حول التطبيق"
TEXT = "حجم الخط والمظهر"
THEMES = {"light": "فاتح", "dark": "داكن"}


def adb(*args, out=False):
    cmd = [ADB, "-s", SERIAL, *args]
    if out:
        return subprocess.run(cmd, capture_output=True, check=True).stdout
    subprocess.run(cmd, capture_output=True, check=True)


def dump():
    for _ in range(5):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        xml = adb("exec-out", "cat", "/sdcard/ui.xml", out=True)
        if xml.strip().startswith(b"<?xml"):
            return ET.fromstring(xml)
        time.sleep(1)
    raise RuntimeError("no ui dump")


def find(label, exact=True, attrs=("content-desc", "text")):
    for node in dump().iter("node"):
        for attr in attrs:
            v = node.get(attr) or ""
            if (v == label) if exact else v.startswith(label):
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
                return (x1 + x2) // 2, (y1 + y2) // 2
    return None


def tap(label, exact=True, wait=1.5, **where):
    pos = None
    for _ in range(6):
        pos = find(label, exact, **where)
        if pos:
            break
        time.sleep(1)
    if not pos:
        raise RuntimeError(f"not found: {label.encode('unicode_escape').decode()}")
    adb("shell", "input", "tap", str(pos[0]), str(pos[1]))
    time.sleep(wait)


def tap_row(label, wait):
    """A row of the menu: by its text, since a button behind the menu can have the same label."""
    tap(label, wait=wait, attrs=("text",))


def back(wait=1.5):
    adb("shell", "input", "keyevent", "4")
    time.sleep(wait)


def keyboard_shown():
    ims = adb("shell", "dumpsys", "input_method", out=True)
    return b"mInputShown=true" in ims


def shot(name):
    png = adb("exec-out", "screencap", "-p", out=True)
    png = png[png.find(b"\x89PNG"):]
    with open(os.path.join(OUT, name + ".png"), "wb") as f:
        f.write(png)
    print("  ", name)


def screens(theme):
    tap(TEXT)
    tap(THEMES[theme])
    back()
    shot(f"{theme}-1-hadith")
    tap(MENU)
    shot(f"{theme}-2-drawer")
    tap_row(CHAPTERS, wait=2.5)
    shot(f"{theme}-3-chapters")
    back()
    tap(SEARCH)
    adb("shell", "input", "keyevent", "123", *["67"] * 10)  # v1 keeps the last search: end, then delete
    time.sleep(1)
    adb("shell", "input", "text", "12")
    time.sleep(2.5)
    if keyboard_shown():
        back()  # hides the keyboard only
    shot(f"{theme}-4-search")
    back()
    tap(MENU)
    tap_row(BOOKMARK, wait=2)
    shot(f"{theme}-5-bookmarks")
    back()
    tap(MENU)
    tap_row(ABOUT, wait=2)
    shot(f"{theme}-6-about")
    back()
    tap(TEXT)
    shot(f"{theme}-7-text-panel")
    back()


os.makedirs(OUT, exist_ok=True)
adb("install", "-r", APK)
adb("shell", "pm", "clear", PKG)
if int(adb("shell", "getprop", "ro.build.version.sdk", out=True).strip()) >= 29:
    adb("shell", "cmd", "uimode", "night", "no")  # the system theme light
adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
time.sleep(8)  # first start copies the database
tap(BOOKMARK, wait=5)  # bookmark hadith 1, so the bookmarks screen has an entry; its message fades

for name in THEMES:
    print(name)
    screens(name)
