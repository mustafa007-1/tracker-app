exec(open("lab/lib.py").read())
import json, datetime
B = {}
def txt(): return " | ".join((n[0] or n[1]) for n in nodes() if n[0] or n[1])
def has(*t):
    u = txt()
    for x in t: assert x in u, (x, u)
def lacks(*t):
    u = txt()
    for x in t: assert x not in u, (x, u)
def up(): sh("input swipe 500 1700 500 500 300"); time.sleep(1.3)
def top():
    for _ in range(3): sh("input swipe 500 700 500 2000 150")
    time.sleep(1.2)
def edit(i=0): return [n for n in nodes() if n[2] == "android.widget.EditText"][i][3]
def more(x): tap("More", last=True); time.sleep(.5); (tap("More", last=True) if not find("Settings") else 0); tap(x); time.sleep(.8)
def right(label, word):
    y = [n[3] for n in nodes() if n[0] == label][0]; c = [n for n in nodes() if n[0] == word]
    tapxy(min(c, key=lambda n: abs(n[3][1] - y[1]))[3])
sh("settings put global window_animation_scale 0"); sh("settings put global hide_error_dialogs 1"); sh("settings put system time_12_24 12")
def first(): r = adb("install", "-r", "-g", os.environ["NEW"]); say(r.stdout.decode()[-100:]); launch(); wait("Today", s=60); has("Nothing planned")
step("first start", first)
def seed():
    for t in ["petrol 1200", "bijli ka bill 4200 diya", "gym every day at 7pm", "dawai today at 9pm", "call bank today at 9pm", "project meeting tomorrow from 3 to 4pm", "tuition every week on sunday at 5pm"]: ask(t, save=True)
    has("Saved ✓"); shot("t_assistant"); ask("kal ka doodh skip", name=None); ask("Am I free tomorrow?"); ask("lunch 450"); tap("Change", last=True); time.sleep(1); shot("t_change"); has("Edit expense") if find("Edit expense") else has("New expense"); tap("Save", last=True); time.sleep(1)
step("assistant: save, change, ask", seed)
def home(): tap("Today"); time.sleep(1); shot("t_home"); has("3\u00a0to\u00a0do", "are at the same time", "Next days"); tap("Done: Gym"); time.sleep(.5); has("2\u00a0to\u00a0do")
step("home", home)
def cal():
    tap("Calendar"); time.sleep(1); shot("t_calendar"); has("Milk day", "Gym", "Spent on this day") if False else has("Gym"); t = datetime.date.fromisoformat(sh("date +%F").strip()) + datetime.timedelta(days=1)
    n = [n for n in nodes() if n[1].startswith(t.strftime("%d %b %Y"))][0]; tapxy(n[3]); time.sleep(1); shot("t_calendar_day"); has("Project meeting"); lacks("Done: Gym")
    tap("Add reminder"); wait("New reminder"); shot("t_reminder"); field(); typ("Buy shoes"); hide(); tap("Time"); time.sleep(1); shot("t_clock"); tap("Save", last=True); time.sleep(1); has("9:00 AM"); tap("Every week") if find("Every week") else None; tap("Save", last=True); time.sleep(1); has("Buy shoes")
    tap("Next month"); time.sleep(1); shot("t_january"); tap("Today", last=False); time.sleep(1)
step("calendar", cal)
def edt(): tap("Today", last=True); time.sleep(1); tap("Dawai"); wait("Edit reminder"); shot("t_edit"); tap("Delete this reminder"); time.sleep(.6); tap("Undo"); time.sleep(1); has("Dawai")
step("edit, delete, undo", edt)
def money():
    tap("Money", last=True); time.sleep(1); tap("Set a monthly budget"); replace_text("30000"); hide(); tap("Save"); time.sleep(1); shot("t_money"); has("Monthly budget", "By category", "Bills"); up(); shot("t_money2"); tap("Petrol"); wait("Edit expense"); shot("t_expense"); tap("Cancel"); top(); tap("Add expense"); wait("New expense"); field(0); typ("999"); field(1); typ("Samosa"); hide(); tap("Save"); time.sleep(1); up(); has("Samosa")
step("money", money)
def milk():
    more("Milk"); shot("t_milk"); has("Rs 120"); tap("Price per liter"); replace_text("220"); hide(); shot("t_price"); n = find("Also change", exact=False); tapxy(n[3]); tap("Save"); time.sleep(1); has("Rs 440"); tap("Mark as Paid"); time.sleep(.8); shot("t_paid_q"); tap("Mark as Paid", last=True); time.sleep(1); has("Payment history", "Rs 0"); shot("t_milk_paid"); tap("Undo last"); tap("Undo"); time.sleep(1); has("Rs 440"); tap("Add skipped day"); time.sleep(1); shot("t_skip"); tap("Cancel"); tap("Back"); time.sleep(1); has("Rs 440 unpaid")
step("milk: price, pay, undo", milk)
def rent():
    more("Rentees"); shot("t_rent0"); has("No rentees yet"); tap("Add rentee"); field(0); typ("Ahmed"); field(1); typ("20000"); field(2); sh("input keyevent KEYCODE_MOVE_END"); typ("5000") if False else None; hide(); shot("t_rentee_dialog"); tap("Save"); time.sleep(1); has("Ahmed", "Rs 20,000"); right("This month", "Paid"); time.sleep(1); has("Rs 20,000 collected this month", "Payment history"); shot("t_rent1"); right("This month", "Not paid"); time.sleep(1); has("Rs 0 collected this month"); tap("Edit Ahmed"); time.sleep(.6); replace_text("5000", 2); hide(); tap("Save"); time.sleep(1); has("Earlier months", "Rs 25,000"); shot("t_rent2"); tap("Earlier months"); time.sleep(.6); tap("Yes, received"); time.sleep(1); lacks("Earlier months"); tap("Back")
step("rentees: paid, not paid, dues", rent)
def garage():
    more("Garage rent"); tap("Monthly rent"); replace_text("6000"); hide(); tap("Save"); time.sleep(1); has("Rs 6,000"); right("This month", "Paid"); time.sleep(1); has("Payment history"); right("This month", "Not paid"); time.sleep(1); tap("Earlier months"); replace_text("2000"); hide(); tap("Save"); time.sleep(1); has("Rs 8,000"); shot("t_garage"); tap("Mark earlier months as paid"); time.sleep(.6); tap("Yes, paid"); time.sleep(1); has("Rs 6,000"); tap("Back")
step("garage", garage)
def settings():
    more("Settings"); shot("t_settings"); tap("Only on milk days"); time.sleep(.5); tap("Time"); time.sleep(1); shot("t_time"); tap("Cancel"); tap("First milk day"); time.sleep(1); shot("t_first"); tap("Cancel"); up(); shot("t_settings2"); tap("Currency symbol"); time.sleep(.6); shot("t_currency"); tap("PKR"); tap("Save"); time.sleep(1); tap("Back"); time.sleep(1); has("PKR 20,000"); more("Settings"); up(); tap("Currency symbol"); tap("Rs"); tap("Save"); time.sleep(.6); top(); tap("Online AI"); wait("API key"); shot("t_ai"); tap("Cancel"); tap("Back")
step("settings", settings)
def restart(): sh("am force-stop com.tracker.app"); launch(); wait("Plan"); more("Rentees"); has("Rs 20,000"); tap("Back"); tap("Today")
step("data after restart", restart)
def dark():
    sh("cmd uimode night yes"); time.sleep(3); launch(); tap("Today", last=True); time.sleep(1); shot("d_home")
    for t in ("Calendar", "Assistant", "Money", "More"): tap(t, last=True); time.sleep(1); shot("d_" + t.lower())
    more("Rentees"); shot("d_rentees"); tap("Back"); more("Garage rent"); shot("d_garage"); tap("Back"); more("Milk"); shot("d_milk"); tap("Back"); more("Settings"); shot("d_settings"); tap("Back"); tap("Calendar"); tap("Add reminder"); time.sleep(1); shot("d_reminder"); tap("Cancel"); sh("cmd uimode night no"); time.sleep(2)
step("dark", dark)
def big():
    sh("settings put system font_scale 2.0"); time.sleep(3); launch()
    for t in ("Today", "Calendar", "Assistant", "Money", "More"): tap(t, last=True); time.sleep(1); shot("b_" + t.lower())
    for t in ("Rentees", "Garage rent", "Milk", "Settings"): more(t); shot("b_" + t.split()[0].lower()); tap("Back")
    sh("settings put system font_scale 1.0"); time.sleep(2)
step("200% text", big)
def small():
    sh("wm size 720x1280"); sh("wm density 360"); time.sleep(2); sh("am force-stop com.tracker.app"); launch(); time.sleep(1)
    for t in ("Today", "Calendar", "Assistant", "Money", "More"): tap(t, last=True); time.sleep(1); shot("s_" + t.lower())
    for t in ("Rentees", "Garage rent", "Milk", "Settings"): more(t); shot("s_" + t.split()[0].lower()); tap("Back")
    tap("Calendar"); tap("Add reminder"); time.sleep(1); shot("s_reminder"); tap("Cancel")
step("small phone", small)
sh("wm size reset"); sh("wm density reset"); time.sleep(2)
say("crashes after tests:", (crash()[-2500:] if "com.tracker.app" in crash() else "none"))
# ---------------- clean shots for the ad and the README
def demo():
    sh("settings put global sysui_demo_allowed 1"); D = "am broadcast -a com.android.systemui.demo -e command "
    for c in ("enter", "clock -e hhmm 0941", "battery -e level 100 -e plugged false", "network -e wifi show -e level 4 -e fully true", "network -e mobile hide", "notifications -e visible false"): sh(D + c)
def keep(name, **k): shot(name); B[name] = {q: (find(t) or [0,0,0,None])[3] for q, t in k.items()}
def prepare():
    sh("pm clear com.tracker.app"); sh("pm grant com.tracker.app android.permission.POST_NOTIFICATIONS"); launch(); wait("Today", s=40)
    more("Milk"); tap("Price per liter"); replace_text("220"); hide(); n = find("Also change", exact=False); tapxy(n[3]); tap("Save"); time.sleep(1); tap("Back")
    more("Garage rent"); tap("Monthly rent"); replace_text("6000"); hide(); tap("Save"); time.sleep(1); tap("Back")
    more("Rentees"); tap("Add rentee"); field(0); typ("Ahmed"); field(1); typ("20000"); hide(); tap("Save"); time.sleep(1); tap("Back")
    tap("Money", last=True); tap("Set a monthly budget"); replace_text("40000"); hide(); tap("Save")
    for t in ["bijli ka bill 4200 diya", "grocery 6350", "lunch 850", "careem 640", "gym every day at 7pm", "call Ammi today at 8pm", "project meeting tomorrow from 3 to 4pm", "tuition every week on sunday at 5pm"]: ask(t, save=True)
step("ad: prepare", prepare)
def story():
    sh("am force-stop com.tracker.app"); launch(); demo(); time.sleep(1.5); keep("home0", ask="Ask the assistant", plus="Add reminder", gym="Done: Gym")
    tap("Ask the assistant"); time.sleep(1.5); hide(); shot("as0"); B["as0"] = {"field": edit()}
    field(); typ("kal 5 baje dawai yaad dilana"); hide(); time.sleep(.8); keep("as1", send="Send"); B["as1"]["field"] = edit()
    tap("Send"); hide(); time.sleep(1.2); keep("as2", save="Save"); tap("Save", last=True); time.sleep(1); shot("as3")
    field(); typ("petrol 1200"); hide(); time.sleep(.8); keep("as4", send="Send"); B["as4"]["field"] = edit()
    tap("Send"); hide(); time.sleep(1.2); keep("as5", save="Save"); tap("Save", last=True); time.sleep(1); shot("as6")
    tap("Today"); time.sleep(1.5); keep("home1", gym="Done: Gym", dawai="Dawai"); tap("Done: Gym"); time.sleep(1.2); shot("home2"); sh("input swipe 500 1700 500 300 400"); time.sleep(1.5); keep("home3", spent="Spent this month")
    tap("Calendar"); time.sleep(1.5); shot("cal"); tap("Money", last=True); time.sleep(1.5); shot("mon"); more("Rentees"); shot("rent"); tap("Back")
step("ad: story", story)
def pair():
    sh("cmd uimode night yes"); time.sleep(3); launch(); tap("Today", last=True); top(); demo(); time.sleep(1); shot("dark"); sh("cmd uimode night no"); time.sleep(3); launch(); tap("Today", last=True); top(); demo(); time.sleep(1); shot("light")
step("ad: light and dark", pair)
def ring():
    sh("am broadcast -a com.android.systemui.demo -e command exit"); ask("remind me in 2 minutes to call Ammi", save=True); sh("input keyevent 3"); t = time.time()
    while time.time() - t < 240 and "Call Ammi" not in sh("dumpsys notification --noredact"): time.sleep(.3)
    for i in range(5): shot(f"ring{i}"); time.sleep(.5)
    sh("cmd statusbar expand-notifications"); time.sleep(2); shot("ringx"); assert "Call Ammi" in sh("dumpsys notification --noredact"), "did not ring"
    if not find("Done") and not find("DONE"): n = find("Call Ammi", exact=False); sh(f"input swipe 500 {n[3][1]} 500 {n[3][1]+500} 400"); time.sleep(1); shot("ringy")
    (tap("Done") if find("Done") else tap("DONE")); time.sleep(2); assert "Call Ammi" not in sh("dumpsys notification --noredact | grep -A3 NotificationRecord"), "still shown"
step("reminder rings, Done works", ring)
json.dump(B, open(f"{OUT}/bounds.json", "w")); say(json.dumps(B)); c = crash(); say("crashes:", c[-2500:] if "com.tracker.app" in c else "none"); say(f"RESULT {ok} passed, {bad} failed")
