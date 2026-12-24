"""Build, run and screenshot the app with one short command each.

    python3 tools/dev.py build [debug|release]
    python3 tools/dev.py run [android7|android10|android13|android17|tablet|pixel] [debug|release]
    python3 tools/dev.py screenshots [android7|android10|android13|android17|tablet|pixel]
    python3 tools/dev.py test [all|android7|android10|android13|android17|tablet|pixel] [debug|release]

Leave out a choice and the command lists them, and in a terminal asks which.

Google's Android CLI (`android`, in the SDK's cmdline-tools/latest/bin) does the
work; this script only adds the short device names and the project's own steps:
    build        android build :app@VARIANT
    run          starts the emulator (with a window) if it is off, then
                 android run --device=SERIAL :app@VARIANT (builds, installs, opens)
    screenshots  builds debug, starts the emulator without a window if it is off,
                 takes pictures of the main screens (ScreenshotsTest) into
                 build/screenshots/DEVICE/, then stops the emulator again if
                 this command started it
    test         on one device, or on all the emulators at the same time (all):
                 starts each without a window if it is off, runs the instrumented
                 tests with one gradlew connectedDebugAndroidTest, keeps the
                 report in build/test-reports/DEVICE/ (all: one report for
                 them all, in build/test-reports/all/), stops what it started, then
                 prints each device's passes, failures and the v2 targets
                 (tests marked @V2Target) it does not meet yet; then on each device
                 the upgrade test: installs v1, uses it (tools/upgrade/V1UseTest.kt),
                 installs this build over it as Play would, and checks that v1's
                 settings came through (UpgradeFromV1Test). v1 is built once, from
                 commit V1_COMMIT, into android/.cache/ (git ignores it).
                 test ... release instead installs the release APK, minified and signed
                 with the upload key, as uploaded to Play, and runs the main journeys on it with
                 UI Automator, from outside the app (releasetest/): before an upload,
                 and after adding or upgrading a library
Emulators start and stop through `android emulator start|stop`, which waits until
the device is ready. The CLI's docs: `android docs search "..."`, or
https://developer.android.com/tools/agents/android-cli.

The SDK is found through ANDROID_HOME.
Python 3.10 or newer, standard library only, so it runs on Windows too.
"""
import os
import re
import hashlib
import shutil
import subprocess
import sys
import tempfile
import threading
import time
import xml.etree.ElementTree as ET
from concurrent.futures import ThreadPoolExecutor
from contextlib import contextmanager
from pathlib import Path

ANDROID = Path(__file__).resolve().parent.parent   # the Gradle project, android/
PACKAGE = "com.nad.riyadalsalheen"
RUNNER = f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner"
V1_COMMIT = "6e0b63b5e7988474f9744c0e62a178a180392d71"   # v1's app as on Play, with v2's build tools
V1_USE = ANDROID / "tools" / "upgrade" / "V1UseTest.kt"
TEST_APK = "app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"
ON_DEVICE = "/data/local/tmp/riyad-screenshots"   # where ScreenshotsTest saves its pictures
RELEASE_TESTS = "releasetest/build/outputs/apk/debug/releasetest-debug.apk"   # the release run's UI Automator tests
RELEASE_PACKAGE = PACKAGE + ".releasetest"
APK = "app/build/outputs/apk/{0}/app-{0}.apk"   # in android/
VARIANTS = [("debug", "for testing, signed with the debug key"),
            ("release", "minified and signed with the upload key, as uploaded to Play")]
DEVICES = {   # short name: (AVD id, or None for a real phone; what it is)
    "android7": ("Phone_API_24", "1080x1920: the oldest the app supports"),
    "android10": ("Phone_API_29", "720x1280: a small screen"),
    "android13": ("Phone_API_33", "1440x3120: a large, sharp screen"),
    "android17": ("Phone_API_37", "1080x2400"),
    "tablet": ("Tablet_API_36", "Android 16, 2560x1600, landscape"),
    "pixel": (None, "the owner's Pixel 8, over Wi-Fi"),
}


def sdk():
    """The Android SDK's folder, from ANDROID_HOME."""
    home = os.environ.get("ANDROID_HOME")
    if not home or not Path(home).is_dir():
        sys.exit("The Android SDK wasn't found: set ANDROID_HOME to its folder.")
    return Path(home)


def tool(*parts):
    """A tool in the SDK, with the extension Windows gives it."""
    base = sdk().joinpath(*parts)
    for ext in ("", ".exe", ".bat", ".cmd"):
        if Path(str(base) + ext).exists():
            return str(base) + ext
    sys.exit(f"{base} wasn't found: install it with the SDK Manager.")


def android(*args, **kw):
    return subprocess.run([tool("cmdline-tools", "latest", "bin", "android"), *args], cwd=ANDROID, **kw)


def call(*args):
    """Run the Android CLI and stop this script if it fails."""
    if android(*args).returncode:
        sys.exit(1)


def emulators():
    """AVD id -> its adb serial while running, else None (from `android emulator list --long`)."""
    # If the next command starts adb's server itself, reading its output never ends on Windows.
    subprocess.run([tool("platform-tools", "adb"), "start-server"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    out = android("emulator", "list", "--long", capture_output=True, encoding="utf-8").stdout
    found = {}
    for line in out.splitlines()[1:]:   # columns: AVD ID, AVD Name, API Level, Status, Serial
        columns = re.split(r"\s{2,}", line.strip())   # names hold single spaces
        if len(columns) < 4:
            continue
        avd, status = columns[0], columns[3]
        serial = columns[4] if len(columns) > 4 else None
        found[avd] = serial if status == "Online" else None
    return found


def adb_devices():
    """(serial, state) for each device adb lists; the state is "device" once it is ready."""
    out = subprocess.run([tool("platform-tools", "adb"), "devices"], capture_output=True, encoding="utf-8").stdout
    return [tuple(line.split("\t")[:2]) for line in out.splitlines()[1:] if "\t" in line]


def connected_phone():
    """The serial of a real phone connected to adb, over Wi-Fi or USB, or None."""
    phones = [serial for serial, state in adb_devices() if state == "device" and not serial.startswith("emulator-")]
    return phones[0] if phones else None


def choose(what, options):
    """Ask for one of options, [(value, description)]; outside a terminal, list them and stop."""
    print(f"Choose a {what}:")
    for i, (value, desc) in enumerate(options, 1):
        print(f"  {i}. {value:12}{desc}")
    if not sys.stdin.isatty():
        sys.exit(2)
    answer = input("Number or name: ").strip()
    for i, (value, _) in enumerate(options, 1):
        if answer in (str(i), value):
            return value
    sys.exit(f"Not a choice: {answer}")


def pick(args, what, options):
    """The next argument if given (and valid), else a choice."""
    if args:
        value = args.pop(0)
        if value not in [v for v, _ in options]:
            sys.exit(f"No {what} called {value}. Choices: {', '.join(v for v, _ in options)}")
        return value
    return choose(what, options)


def device_options():
    running = emulators()
    phone = connected_phone()
    status = {name: ("connected" if phone else "not connected") if avd is None
              else ("running" if running.get(avd) else "off") for name, (avd, _) in DEVICES.items()}
    return [(name, f"{desc} ({status[name]})") for name, (_, desc) in DEVICES.items()]


def start(name, window):
    """The device's serial, starting its emulator if it is off; and whether this call started it."""
    avd = DEVICES[name][0]
    if avd is None:
        serial = connected_phone()
        if not serial:
            sys.exit("No phone is connected over Wi-Fi or USB (adb devices lists none).")
        return serial, False
    serial = emulators().get(avd)
    if serial:
        return serial, False
    call("emulator", "start", *([] if window else ["--headless"]), avd)
    serial = emulators().get(avd)
    if not serial:
        sys.exit(f"{avd} started, but `android emulator list --long` shows no serial for it.")
    return serial, True


def stop(avds):
    """Stop these emulators (AVD ids), each even if another won't stop; return the ones found.

    One still booting, after Ctrl+C, isn't running yet for `android emulator stop`. But adb
    lists it as soon as its console is open, and through `adb emu` the console answers
    `avd name` and `kill` (the emulator console docs)."""
    adb = tool("platform-tools", "adb")
    found = set()
    for serial, state in adb_devices():
        if not serial.startswith("emulator-"):
            continue
        name = subprocess.run([adb, "-s", serial, "emu", "avd", "name"], capture_output=True, encoding="utf-8").stdout.split()
        if name and name[0] in avds:
            found.add(name[0])
            if state == "device":
                android("emulator", "stop", serial)
            else:
                subprocess.run([adb, "-s", serial, "emu", "kill"], capture_output=True)
    return found


def build(args):
    variant = pick(args, "variant", VARIANTS)
    call("build", f":app@{variant}")
    print(ANDROID / APK.format(variant))


def run(args):
    name = pick(args, "device", device_options())
    variant = pick(args, "variant", VARIANTS)
    serial, _ = start(name, window=True)
    call("run", f"--device={serial}", f":app@{variant}")


def screenshots(args):
    name = pick(args, "device", device_options())
    if gradle(":app:assembleDebug", ":app:assembleDebugAndroidTest"):
        sys.exit("The app didn't build: see the Gradle output above.")
    serial, started = start(name, window=False)
    adb = [tool("platform-tools", "adb"), "-s", serial]
    out = ANDROID / "build" / "screenshots" / name
    shutil.rmtree(out, ignore_errors=True)
    out.parent.mkdir(parents=True, exist_ok=True)
    try:
        for apk in (APK.format("debug"), TEST_APK):
            subprocess.run([*adb, "install", "-r", str(ANDROID / apk)], check=True)
        for key in ("KEYCODE_WAKEUP", "KEYCODE_MENU"):   # screen on and unlocked, or the app can't open
            subprocess.run([*adb, "shell", "input", "keyevent", key])
        subprocess.run([*adb, "shell", f"rm -rf {ON_DEVICE} && mkdir {ON_DEVICE}"], check=True)
        result = subprocess.run([*adb, "shell", "am", "instrument", "-w", "-e", "class", f"{PACKAGE}.ScreenshotsTest",
                                 "-e", "screenshots", ON_DEVICE, RUNNER], capture_output=True, encoding="utf-8").stdout
        subprocess.run([*adb, "pull", ON_DEVICE, str(out)], check=True)
        subprocess.run([*adb, "shell", "rm", "-rf", ON_DEVICE])
    finally:
        if started:
            call("emulator", "stop", serial)
    if not re.search(r"^OK ", result, re.M):
        sys.exit(result)
    print(out)


def gradle(*args, env=None):
    wrapper = ANDROID / ("gradlew.bat" if os.name == "nt" else "gradlew")
    return subprocess.run([str(wrapper), *args], cwd=ANDROID, env=env).returncode


def v1_apks():
    """v1's debug APK and its test APK with V1UseTest, built once from V1_COMMIT and kept in
    android/.cache/ under a name that changes with V1UseTest.kt, so editing it rebuilds them."""
    key = hashlib.sha256(V1_COMMIT.encode() + V1_USE.read_bytes()).hexdigest()[:12]
    cache = ANDROID / ".cache" / f"v1-{key}"
    app, tests = cache / "app.apk", cache / "tests.apk"
    if app.exists() and tests.exists():
        return app, tests
    print(f"Building v1 from {V1_COMMIT[:7]} for the upgrade test (once)...")
    repo = ANDROID.parent
    tmp = Path(tempfile.mkdtemp()) / "v1"
    subprocess.run(["git", "worktree", "add", "--detach", str(tmp), V1_COMMIT], cwd=repo, check=True)
    try:
        v1 = tmp / "android"
        shutil.copy(V1_USE, v1 / "app/src/androidTest/java/com/nad/riyadalsalheen" / V1_USE.name)
        wrapper = v1 / ("gradlew.bat" if os.name == "nt" else "gradlew")
        if subprocess.run([str(wrapper), "assembleDebug", "assembleDebugAndroidTest"], cwd=v1).returncode:
            sys.exit("v1 didn't build for the upgrade test: see the Gradle output above.")
        cache.mkdir(parents=True, exist_ok=True)
        shutil.copy(v1 / APK.format("debug"), app)
        shutil.copy(v1 / TEST_APK, tests)
    finally:
        subprocess.run(["git", "worktree", "remove", "--force", str(tmp)], cwd=repo)
        shutil.rmtree(tmp.parent, ignore_errors=True)
    return app, tests


def upgrade_on(serial, v1_app, v1_tests):
    """The upgrade test on one device: (passed, what each step printed)."""
    adb = [tool("platform-tools", "adb"), "-s", serial]
    log = []

    def step(*args):
        r = subprocess.run([*adb, *args], capture_output=True, encoding="utf-8")
        log.append(f"$ adb {' '.join(args)}\n{r.stdout}{r.stderr}")
        return r.stdout + r.stderr

    def instrument(cls, *extra):
        out = step("shell", "am", "instrument", "-w", "-e", "class", f"{PACKAGE}.{cls}", *extra, RUNNER)
        return re.search(r"^OK \(1 test\)", out, re.M) is not None

    def installed(apk, *flags):
        return "Success" in step("install", *flags, str(apk))

    def version():
        m = re.search(r"versionCode=(\d+)", step("shell", "dumpsys", "package", PACKAGE))
        return int(m.group(1)) if m else None

    for package in (PACKAGE, PACKAGE + ".test"):
        step("uninstall", package)
    for key in ("KEYCODE_WAKEUP", "KEYCODE_MENU"):
        step("shell", "input", "keyevent", key)
    def steps():   # each must pass for the next to run
        yield installed(v1_app) and installed(v1_tests)
        yield instrument("V1UseTest")
        step("uninstall", PACKAGE + ".test")   # v1's tests; the app and its data stay
        yield installed(ANDROID / APK.format("debug"), "-r")   # over v1, as Play updates it
        yield (version() or 0) > 1   # really this build, not v1 left in place
        yield installed(ANDROID / TEST_APK)
        yield instrument("UpgradeFromV1Test", "-e", "upgrade", "after")

    ok = all(steps())
    for package in (PACKAGE, PACKAGE + ".test"):
        step("uninstall", package)
    return ok, "\n".join(log)


def device_names(name):
    """The devices a test command runs on: every emulator for all, else the one named."""
    return [n for n, (avd, _) in DEVICES.items() if avd] if name == "all" else [name]


@contextmanager
def booted(names):
    """{device: serial} for these devices, starting the emulators that are off, at the same time,
    without a window, each woken with the app and its tests uninstalled; on leaving, also after a
    failure or Ctrl+C, it stops the emulators it started."""
    already = {avd for avd, serial in emulators().items() if serial}   # left running at the end
    serials = {}
    try:
        with ThreadPoolExecutor() as pool:
            jobs = {n: pool.submit(start, n, False) for n in names}
        for n, job in jobs.items():
            serials[n] = job.result()[0]   # a device that didn't start stops the script here, with its message
        adb = tool("platform-tools", "adb")
        for serial in serials.values():   # a clean start; Android 7.0 won't install over another copy
            for package in (PACKAGE, PACKAGE + ".test", RELEASE_PACKAGE):
                subprocess.run([adb, "-s", serial, "uninstall", package], capture_output=True)
            for key in ("KEYCODE_WAKEUP", "KEYCODE_MENU"):   # screen on and unlocked, or the app can't open
                subprocess.run([adb, "-s", serial, "shell", "input", "keyevent", key], capture_output=True)
        yield serials
    finally:
        ours = {DEVICES[n][0] for n in names} - {None} - already
        for _ in range(15):   # cut short while booting, an emulator takes a few seconds to show in adb
            ours -= stop(ours)
            if not ours or len(serials) == len(names):
                break
            time.sleep(1)


def test_on(name):
    """Run the instrumented tests on one device, or on all the emulators at once (all), in one
    Gradle call, then the upgrade test on each: ({device: (passed, failed tests, v2 targets not
    met, upgrade passed), or None if they didn't run}, {device: serial})."""
    names = device_names(name)
    upgraded = {}
    v1_app, v1_tests = v1_apks()
    # The upgrade test installs these APKs itself, so build them first; the run below reuses them.
    if gradle(":app:assembleDebug", ":app:assembleDebugAndroidTest"):
        sys.exit("The app didn't build: see the Gradle output above.")
    results = ANDROID / "app/build/outputs/androidTest-results/connected"
    report = ANDROID / "app/build/reports/androidTests/connected"
    for d in (results, report):
        shutil.rmtree(d, ignore_errors=True)
    with booted(names) as serials:
        # ANDROID_SERIAL limits the run to these devices when others are connected too. AGP takes a
        # comma-separated list (AGP 1.5.0 release notes) and tests the devices in parallel.
        # UpgradeFromV1Test needs v1 installed first: it runs below, on its own. ScreenshotsTest checks nothing.
        gradle(":app:connectedDebugAndroidTest",   # the app's tests only, not releasetest's
               f"-Pandroid.testInstrumentationRunnerArguments.notClass={PACKAGE}.UpgradeFromV1Test,{PACKAGE}.ScreenshotsTest",
               env={**os.environ, "ANDROID_SERIAL": ",".join(serials.values())})
        with ThreadPoolExecutor() as pool:
            jobs = {n: pool.submit(upgrade_on, s, v1_app, v1_tests) for n, s in serials.items()}
        upgraded = {n: job.result() for n, job in jobs.items()}
    device = {serial: n for n, serial in serials.items()}
    passed, failed, targets = {n: 0 for n in names}, {n: [] for n in names}, {n: [] for n in names}
    for x in results.rglob("TEST-*.xml"):   # one file per device, whose suites give its serial
        root = ET.parse(x).getroot()
        prop = root.find(".//property[@name='device']")
        n = device.get(prop.get("value")) if prop is not None else None
        if n is None:   # not one of these devices
            continue
        for case in root.iter("testcase"):
            test = f"{case.get('classname').rsplit('.', 1)[-1]}.{case.get('name')}"
            if case.find("failure") is not None or case.find("error") is not None:
                failed[n].append(test)
            elif case.find("skipped") is not None:   # a @V2Target test that v1 doesn't pass yet
                targets[n].append(test)
            else:
                passed[n] += 1
    summary = {}   # None for a device whose tests didn't run
    for n in names:
        ran = passed[n] or failed[n] or targets[n]
        summary[n] = (passed[n], failed[n], targets[n], upgraded.get(n, (False,))[0]) if ran else None
    keep = ANDROID / "build" / "test-reports" / name
    if any(summary.values()):
        shutil.rmtree(keep, ignore_errors=True)
        if report.exists():
            shutil.copytree(report, keep)
    for n, (_, log) in upgraded.items():
        keep.mkdir(parents=True, exist_ok=True)
        (keep / f"upgrade-{n}.txt").write_text(log, encoding="utf-8")
    return summary, serials


def release_on(serial):
    """The release run on one device: ({test: "passed", "failed" or "v2 target"}, what adb printed)."""
    adb = [tool("platform-tools", "adb"), "-s", serial]
    log = []

    def step(*args):
        r = subprocess.run([*adb, *args], capture_output=True, encoding="utf-8")
        log.append(f"$ adb {' '.join(args)}\n{r.stdout}{r.stderr}")
        return r.stdout + r.stderr

    def instrument(*args, limit=600):
        """`am instrument -r`, read as it prints, until its last line, INSTRUMENTATION_CODE. On
        Android 7.0 it prints that line and then never exits (seen on 2026-12-19), so waiting for it
        to exit would hang; the time limit is a backstop for a run that never gets there."""
        p = subprocess.Popen([*adb, "shell", "am", "instrument", *args], stdout=subprocess.PIPE,
                             stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace")
        timer = threading.Timer(limit, p.kill)
        timer.start()
        lines = []
        try:
            for line in p.stdout:
                lines.append(line)
                if line.startswith("INSTRUMENTATION_CODE:"):
                    break
        finally:
            timer.cancel()
            p.kill()
            p.wait()
        out = "".join(lines)
        if not any(line.startswith("INSTRUMENTATION_CODE:") for line in lines):
            out += f"\n(no INSTRUMENTATION_CODE: stopped after at most {limit} s)\n"
        log.append(f"$ adb shell am instrument {' '.join(args)}\n{out}")
        return out

    results = {}
    if "Success" in step("install", str(ANDROID / APK.format("release"))) and \
            "Success" in step("install", str(ANDROID / RELEASE_TESTS)):
        # -r prints each test's start (status 1) and end: 0 passed, -2 failed, -3 ignored, -4
        # skipped (an assumption: a v2 target not met yet); a test cut short counts as failed.
        out = instrument("-w", "-r", f"{RELEASE_PACKAGE}/androidx.test.runner.AndroidJUnitRunner")
        test = None
        for line in out.splitlines():
            if line.startswith("INSTRUMENTATION_STATUS: test="):
                test = line.split("=", 1)[1].strip()
            elif line.startswith("INSTRUMENTATION_STATUS_CODE:") and test:
                code = int(line.split(":", 1)[1])
                results[test] = {1: "failed", 0: "passed", -4: "v2 target"}.get(code, "failed")
    for package in (PACKAGE, RELEASE_PACKAGE):
        step("uninstall", package)
    return results, "\n".join(log)


def test_release(name):
    """The release run: the release APK and its UI Automator tests on each device at once."""
    if gradle(":app:assembleRelease", ":releasetest:assembleDebug"):
        sys.exit("The release build or its tests didn't build: see the Gradle output above.")
    names = device_names(name)
    with booted(names) as serials:
        with ThreadPoolExecutor() as pool:
            jobs = {n: pool.submit(release_on, s) for n, s in serials.items()}
        done = {n: job.result() for n, job in jobs.items()}
    keep = ANDROID / "build" / "test-reports" / name / "release"
    shutil.rmtree(keep, ignore_errors=True)
    keep.mkdir(parents=True)
    print()
    bad = False
    for n, (results, log) in done.items():
        (keep / f"{n}.txt").write_text(log, encoding="utf-8")
        failed = [t for t, r in results.items() if r == "failed"]
        targets = [t for t, r in results.items() if r == "v2 target"]
        passed = len(results) - len(failed) - len(targets)
        bad = bad or not results or failed
        print(f"{n:9} release: {passed} passed, {len(failed)} failed, {len(targets)} v2 targets not met yet   "
              f"log: build/test-reports/{name}/release/{n}.txt" + ("" if results else "   NO TESTS RAN"))
        for t in failed:
            print(f"         FAILED {t}")
        for t in targets:
            print(f"         v2 target {t}")
    if bad:
        sys.exit(1)


def test(args):
    name = pick(args, "device", [("all", "every emulator, at the same time")] + device_options())
    variant = pick(args, "variant", VARIANTS) if args else "debug"
    if variant == "release":
        return test_release(name)
    summary, serials = test_on(name)
    print()
    for n, result in summary.items():
        if result is None:
            print(f"{n:9} no tests ran: see the Gradle output above")
            continue
        passed, failed, targets, upgraded = result
        seen_as = f" (as {serials[n]})" if name == "all" else ""   # the shared report gives serials
        print(f"{n:9} {passed} passed, {len(failed)} failed, {len(targets)} v2 targets not met yet   "
              f"report: build/test-reports/{name}/debug/index.html{seen_as}")
        for f in failed:
            print(f"         FAILED {f}")
        for t in targets:
            print(f"         v2 target {t}")
        print(f"         upgrade from v1: " + ("passed" if upgraded else
              f"FAILED, see build/test-reports/{name}/upgrade-{n}.txt"))
    if any(r is None or r[1] or not r[3] for r in summary.values()):
        sys.exit(1)


COMMANDS = {"build": (build, "build the app"),
            "run": (run, "build, install and open the app on a device"),
            "screenshots": (screenshots, "the 7 main screens, light and dark, on a device"),
            "test": (test, "the instrumented tests, on one device or every emulator (release: the release APK's main journeys)")}

if __name__ == "__main__":
    argv = sys.argv[1:]
    command = pick(argv, "command", [(c, d) for c, (_, d) in COMMANDS.items()])
    COMMANDS[command][0](argv)
