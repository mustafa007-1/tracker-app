"""Robot test on an emulator: upgrade from 1.1, then use version 2.0 like a person."""
import re, subprocess, sys, time, os, traceback
import xml.etree.ElementTree as ET
OUT = os.environ["OUT"]; os.makedirs(OUT, exist_ok=True)
log = open(f"{OUT}/e2e.txt", "w")
def say(*a): print(*a, flush=True); print(*a, file=log, flush=True)
def adb(*a, **k): return subprocess.run(["adb", *a], capture_output=True, timeout=120, **k)
def sh(c): return adb("shell", c).stdout.decode(errors="replace")
def nodes():
    for _ in range(8):
        sh("uiautomator dump /sdcard/u.xml"); x = adb("exec-out", "cat", "/sdcard/u.xml").stdout
        try: root = ET.fromstring(x)
        except ET.ParseError: time.sleep(1); continue
        r = []
        for n in root.iter("node"):
            b = list(map(int, re.findall(r"-?\d+", n.get("bounds")))); r.append((n.get("text") or "", n.get("content-desc") or "", n.get("class"), b))
        hang = next((b for t, _, _, b in r if t == 'Wait'), None)
        if hang and any("responding" in n[0] for n in r): print('hang dialog closed'); sh(f"input tap {(hang[0]+hang[2])//2} {(hang[1]+hang[3])//2}"); time.sleep(3); continue
        if r: return r
    return []
def find(t, exact=True, last=False):
    m = [n for n in nodes() if (t in (n[0], n[1]) if exact else t in n[0] or t in n[1])]
    return (m[-1] if last else m[0]) if m else None
def wait(t, exact=True, s=15, last=False):
    e = time.time() + s
    while time.time() < e:
        n = find(t, exact, last)
        if n: return n
        time.sleep(.5)
    shot("missing"); raise AssertionError(f"not on screen: {t!r}. Seen: {[n[0] or n[1] for n in nodes() if n[0] or n[1]]}")
taps = {}
def tapxy(b): sh(f"input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}"); time.sleep(.9)
def tap(t, exact=True, last=False): n = wait(t, exact, last=last); tapxy(n[3]); return n
def shot(name): open(f"{OUT}/{name}.png", "wb").write(adb("exec-out", "screencap", "-p").stdout)
def typ(t): sh("input text " + "'" + t.replace("'", "'\\''").replace(" ", "%s") + "'"); time.sleep(.6)
def hide(): 
    if "mInputShown=true" in sh("dumpsys input_method"): sh("input keyevent 4"); time.sleep(.7)
def field(i=0):
    f = [n for n in nodes() if n[2] == "android.widget.EditText"]; tapxy(f[i][3])
def replace_text(t, i=0): field(i); sh("input keyevent KEYCODE_MOVE_END"); sh("input keyevent " + " ".join(["67"] * 20)); typ(t)
def launch(): sh("am start -W -n com.tracker.app/.MainActivity"); time.sleep(2.5)
def crash(): return sh("logcat -d -b crash")
ok = bad = 0
def step(name, f):
    global ok, bad
    try: f(); ok += 1; say("PASS", name)
    except Exception as e:
        bad += 1; say("FAIL", name, "-", e); say(traceback.format_exc(limit=3)); shot("fail_" + re.sub(r"\W+", "_", name)); say("crash log:", crash()[:1500]); sh("logcat -b crash -c")
        launch()
def ask(t, save=False, name=None):
    if not find("Type here") and not any(n[2] == "android.widget.EditText" for n in nodes()): tap("Assistant")
    field(); typ(t)
    if name: shot(name + "_typed")
    tap("Send"); hide(); time.sleep(.8)
    if name: shot(name + "_answer")
    if save:
        tap("Save", last=True)
        if name: shot(name + "_saved")


t0 = time.time(); r = subprocess.run("./gradlew connectedDebugAndroidTest --console=plain 2>&1 | tail -12", shell=True, capture_output=True, text=True); say("ON ANDROID 8:", round(time.time() - t0), "s", r.stdout[-700:])
say("sdk", sh("getprop ro.build.version.sdk"))
def start(): r = adb("install", "-r", "-g", "app/build/outputs/apk/debug/app-debug.apk"); say(r.stdout.decode()[-200:], r.stderr.decode()[-300:]); launch(); wait("Plan", s=60); shot("a8_today")
step("start", start)
step("expense", lambda: ask("petrol 1200", save=True, name="a8_expense"))
step("reminder", lambda: ask("kal shaam 5 baje dawai yaad dilana", save=True, name="a8_urdu") or wait("Dawai"))
step("money", lambda: (tap("Money", last=True), wait("Transport"), shot("a8_money")))
step("calendar", lambda: (tap("Calendar"), wait("Add reminder"), shot("a8_calendar")))
def ring():
    ask("remind me in 2 minutes to drink water", save=True); sh("input keyevent 3"); t = time.time(); seen = False
    while time.time() - t < 200 and not seen: time.sleep(3); seen = "Drink water" in sh("dumpsys notification --noredact")
    say("rang after", round(time.time() - t), "s"); assert seen, "no notification"
step("reminder rings", ring)
def restart(): sh("am force-stop com.tracker.app"); launch(); tap("Money", last=True); wait("Transport")
step("data after restart", restart)
step("settings", lambda: (tap("More"), tap("Settings"), time.sleep(1), shot("a8_settings")))
c = crash(); say("crashes:", c[-2500:] if "com.tracker.app" in c else "none"); say(f"RESULT {ok} passed, {bad} failed")
