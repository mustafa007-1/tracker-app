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

