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

t0 = time.time(); r = subprocess.run("./gradlew connectedDebugAndroidTest --console=plain 2>&1 | tail -40", shell=True, capture_output=True, text=True); say("ON ANDROID:", round(time.time() - t0), "s", r.stdout[-700:]); sh("true"); subprocess.run("cat app/build/outputs/androidTest-results/connected/debug/*.xml app/build/outputs/androidTest-results/connected/*.xml > $OUT/device_tests.txt 2>/dev/null", shell=True)
sh("settings put global window_animation_scale 0"); sh("settings put global hide_error_dialogs 1"); sh("settings put system time_12_24 12"); sh("cmd locale set-app-locales com.tracker.app --locales en-US")
def old():
    r = adb("install", "-r", "-g", os.environ["OLD"]); say(r.stdout.decode()[-200:]); launch(); wait("Quick Summary", s=40)
    tap("Rentees"); tap("Add rentee"); field(0); typ("Ahmed"); field(1); typ("20000"); hide(); tap("Save"); wait("Ahmed")
    tap("Milk"); tap("Price:", exact=False); replace_text("200"); hide(); tap("Save"); wait("Price:", exact=False); shot("old_milk"); say([n[0] for n in nodes() if n[0]][:14])
step("old version 1.1 runs and gets data", old)
def up():
    r = adb("install", "-r", "-g", os.environ["NEW"]); say(r.stdout.decode()[-200:], r.stderr.decode()[-300:]); launch(); wait("Today", s=40); shot("first_start")
    tap("More"); wait("20,000", exact=False); wait("400", exact=False); shot("more_after_upgrade")
step("upgrade to 2.0 keeps rentee and milk bill", up)
def currency(): tap("Settings"); [sh("input swipe 500 1700 500 500 300") for _ in range(3)]; time.sleep(1); tap("Currency symbol"); tap("Rs"); tap("Save"); shot("settings"); sh("input keyevent 4"); wait("Rs 20,000", exact=False)
step("currency", currency)
def seed():
    tap("Assistant"); shot("assistant_start")
    for t in ["petrol 1200", "spent 450 on lunch yesterday", "bijli ka bill 4200 diya", "grocery 3200", "mobile recharge 500", "uber 380",
              "quiz on monday at 11am", "gym every day at 7pm", "pay fees on 22 december", "project meeting tomorrow from 3 to 4pm"]: ask(t, save=True)
step("ten sentences are understood and saved", seed)
def urdu(): ask("kal shaam 5 baje dawai yaad dilana", save=True, name="urdu"); wait("Dawai")
step("Roman Urdu reminder", urdu)
step("expense with screenshots", lambda: ask("kal 1500 ka petrol dalwaya", save=True, name="expense"))
step("clash", lambda: (ask("call Ali tomorrow at 3:30pm", name="clash"), wait("Careful", exact=False), tap("Cancel", last=True)))
step("week", lambda: (ask("What's on this week?", name="week"), wait("Project meeting", exact=False)))
step("spending", lambda: (ask("How much did I spend this month?", name="spending"), wait("Rs 11,430", exact=False)))
step("free", lambda: (ask("Am I free tomorrow?", name="free"), wait("5:00 PM Dawai", exact=False)))
def money(): tap("Money", last=True); wait("Transport"); shot("money"); tap("Set a monthly budget"); replace_text("30000"); hide(); tap("Save"); wait("Monthly budget: Rs 30,000"); shot("money_budget"); sh("input swipe 500 1700 500 600 300"); time.sleep(1); shot("money_list")
step("money", money)
step("today", lambda: (tap("Today"), wait("Plan"), shot("today"), sh("input swipe 500 1700 500 600 300"), time.sleep(1), shot("today_more")))
step("calendar", lambda: (tap("Calendar"), time.sleep(1), shot("calendar"), tap("Add reminder"), wait("New reminder"), shot("dialog"), tap("Cancel")))
def ring():
    tap("Assistant"); ask("remind me in 2 minutes to drink water", save=True); sh("input keyevent 3"); t = time.time(); seen = False
    while time.time() - t < 200 and not seen: time.sleep(3); seen = "Drink water" in sh("dumpsys notification --noredact")
    say("rang after", round(time.time() - t), "s"); assert seen, "no notification"
    sh("cmd statusbar expand-notifications"); time.sleep(2); shot("notification"); 
    if not find("Done") and not find("DONE"): n = find("Drink water", exact=False); sh(f"input swipe 500 {n[3][1]} 500 {n[3][1]+500} 400"); time.sleep(1); shot("notification_open")
    (tap("Done") if find("Done") else tap("DONE")); time.sleep(2); assert "Drink water" not in sh("dumpsys notification --noredact | grep -A3 NotificationRecord"), "still shown"
    sh("cmd statusbar collapse"); launch(); tap("Today"); shot("today_done")
step("reminder rings, and Done works", ring)
def restart(): sh("am force-stop com.tracker.app"); launch(); wait("Plan"); tap("More"); wait("Rs 20,000", exact=False)
step("data is there after a restart", restart)
def dark(): sh("cmd uimode night yes"); time.sleep(3); launch(); tap("Today"); shot("dark_today"); tap("Money", last=True); shot("dark_money"); tap("Assistant"); time.sleep(1); shot("dark_assistant"); sh("cmd uimode night no"); time.sleep(2)
step("dark mode", dark)
def rotate(): launch(); tap("Calendar"); sh("settings put system accelerometer_rotation 0"); sh("settings put system user_rotation 1"); time.sleep(3); shot("landscape"); sh("settings put system user_rotation 0"); time.sleep(2); wait("Add reminder")
step("landscape", rotate)
def ai(): tap("More"); tap("Settings"); sh("input swipe 500 1700 500 700 300"); time.sleep(1); tap("Online AI"); wait("API key"); shot("ai"); tap("Cancel")
step("AI dialog", ai)
c = crash(); say("crashes:", c[-3000:] if "com.tracker.app" in c else "none"); say(f"RESULT {ok} passed, {bad} failed")
