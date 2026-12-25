exec(open("lab/lib.py").read())
import json
B = {}
def keep(name, **k):
    shot(name); B[name] = {q: (find(t[0], t[1]) or [0,0,0,None])[3] for q, t in k.items()}
def demo():
    sh("settings put global sysui_demo_allowed 1"); D = "am broadcast -a com.android.systemui.demo -e command "
    for c in ("enter", "clock -e hhmm 0941", "battery -e level 100 -e plugged false", "network -e wifi show -e level 4 -e fully true", "network -e mobile hide", "notifications -e visible false"): sh(D + c)
def top(): sh("input swipe 500 700 500 2000 150"); time.sleep(1.2)
def edit(): return [n for n in nodes() if n[2] == "android.widget.EditText"][0][3]
sh("settings put global window_animation_scale 0"); sh("settings put global hide_error_dialogs 1"); sh("settings put system time_12_24 12"); sh("settings put secure show_ime_with_hard_keyboard 0")
def first():
    adb("install", "-r", "-g", os.environ["NEW"]); launch(); wait("Today", s=60)
    tap("More"); tap("Milk"); tap("Price:", exact=False); replace_text("220"); hide(); shot("dbg_price"); [tapxy(n[3]) for n in nodes() if "npaid" in n[0] and n[0].startswith("Also")][:1]; tap("Save"); time.sleep(1); shot("dbg_milk"); sh("input keyevent 4"); time.sleep(1)
    tap("Garage rent"); tap("Edit Monthly Rent"); replace_text("6000"); hide(); tap("Save"); sh("input keyevent 4"); time.sleep(1)
    tap("Rentees"); tap("Add rentee"); field(0); typ("Ahmed"); field(1); typ("20000"); hide(); tap("Save"); time.sleep(1); sh("input keyevent 4"); time.sleep(1)
    tap("Money", last=True); tap("Set a monthly budget"); replace_text("40000"); hide(); tap("Save")
step("prepare", first)
def seed():
    for t in ["bijli ka bill 4200 diya", "grocery 6350", "lunch 850", "careem 640", "gym every day at 7pm", "call Ammi today at 8pm", "project meeting tomorrow from 3 to 4pm", "tuition every week on sunday at 5pm"]: ask(t, save=True)
step("seed", seed)
def story():
    sh("am force-stop com.tracker.app"); launch(); demo(); time.sleep(1.5); keep("home0", ask=("Ask the assistant", True), plus=("Add reminder", True), gym=("Done: Gym", True), nahi=("Nahi", True))
    tap("Ask the assistant"); time.sleep(1.5); hide(); shot("as0"); B["as0"] = {"field": edit()}
    typ("kal 5 baje dawai yaad dilana"); 
    hide(); time.sleep(.8); keep("as1", send=("Send", True)); B["as1"]["field"] = edit()
    tap("Send"); hide(); time.sleep(1.2); keep("as2", save=("Save", True))
    tap("Save", last=True); time.sleep(1); shot("as3")
    field(); typ("petrol 1200"); hide(); time.sleep(.8); keep("as4", send=("Send", True)); B["as4"]["field"] = edit()
    tap("Send"); hide(); time.sleep(1.2); keep("as5", save=("Save", True)); tap("Save", last=True); time.sleep(1); shot("as6")
    tap("Today"); time.sleep(1.5); keep("home1", gym=("Done: Gym", True), dawai=("Dawai", True), nahi=("Nahi", True))
    tap("Done: Gym"); time.sleep(1.2); shot("home2")
    sh("input swipe 500 1700 500 300 400"); time.sleep(1.5); keep("home3", spent=("Spent this month", True))
    tap("Calendar"); time.sleep(1.5); shot("cal"); tap("Money", last=True); time.sleep(1.5); shot("mon")
step("story", story)
def dark(): sh("cmd uimode night yes"); time.sleep(3); demo(); launch(); tap("Today"); top(); demo(); time.sleep(1); shot("dark"); sh("cmd uimode night no"); time.sleep(3); launch(); tap("Today"); top(); demo(); time.sleep(1); shot("light")
step("dark", dark)
def ring():
    sh("am broadcast -a com.android.systemui.demo -e command exit"); ask("remind me in 2 minutes to call Ammi", save=True); sh("input keyevent 3"); t = time.time()
    while time.time() - t < 240: 
        if "Call Ammi" in sh("dumpsys notification --noredact"): break
        time.sleep(.3)
    for i in range(6): shot(f"ring{i}"); time.sleep(.5)
    sh("cmd statusbar expand-notifications"); time.sleep(2); shot("ringx"); n = find("Call Ammi", exact=False)
    if n: sh(f"input swipe 500 {n[3][1]} 500 {n[3][1]+500} 400"); time.sleep(1); shot("ringy")
step("ring", ring)
json.dump(B, open(f"{OUT}/bounds.json", "w")); say(json.dumps(B)); c = crash(); say("crashes:", c[-1500:] if "com.tracker.app" in c else "none"); say(f"RESULT {ok} passed, {bad} failed")
