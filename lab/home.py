exec(open("lab/lib.py").read())
sh("settings put global window_animation_scale 1"); sh("settings put global hide_error_dialogs 1"); sh("settings put system time_12_24 12")
def ui(): return " | ".join((n[0] or n[1]) for n in nodes() if n[0] or n[1])
def first():
    r = adb("install", "-r", "-g", os.environ["NEW"]); say(r.stdout.decode()[-200:], r.stderr.decode()[-300:]); launch(); wait("Today", s=60); shot("01_first"); say(ui())
step("first start", first)
def seed():
    tap("Ask the assistant"); time.sleep(1)
    for t in ["petrol 1200", "bijli ka bill 4200 diya", "grocery 3200", "gym every day at 7pm", "dawai today at 9pm", "pay fees in 3 days at 10am", "project meeting tomorrow from 3 to 4pm", "tuition every week on sunday at 5pm", "call bank today at 9pm"]: ask(t, save=True)
    tap("More"); tap("Rentees"); time.sleep(1); tap("Add rentee"); field(0); typ("Ahmed"); field(1); typ("20000"); hide(); tap("Save"); shot("rentees")
    tap("Today"); time.sleep(1); shot("02_busy"); say(ui()); sh("input swipe 500 1500 500 500 400"); time.sleep(1.5); shot("03_scrolled"); sh("input swipe 500 700 500 1700 200"); time.sleep(1)
step("seed", seed)
def yesterday():
    tap("Add reminder"); wait("New reminder"); shot("04_dialog"); field(); typ("Call Ali"); hide(); tap("Save"); time.sleep(1); wait("Call Ali"); shot("05_added")
step("add with plus", yesterday)
def done(): tap("Done: Gym"); time.sleep(.6); shot("06_done"); assert "to\u00a0do" in ui(), ui()
step("done", done)
def menu():
    b = wait("Call Ali")[3]; x, y = (b[0]+b[2])//2, (b[1]+b[3])//2; sh(f"input swipe {x} {y} {x} {y} 900"); time.sleep(.8); shot("07_menu"); tap("Delete"); time.sleep(.5); shot("08_undo"); tap("Undo"); time.sleep(1); wait("Call Ali")
step("long press, delete, undo", menu)
def milk(): tap("Nahi"); time.sleep(.6); shot("09_nahi"); tap("Haan")
step("milk", milk)
def money(): tap("Money", last=True); time.sleep(1); shot("money"); tap("Set a monthly budget"); replace_text("30000"); hide(); tap("Save"); tap("Today"); time.sleep(1); sh("input swipe 500 1700 500 300 300"); time.sleep(1.5); shot("10_budget"); say(ui())
step("budget", money)
def others():
    for t in ("Calendar", "Assistant", "More"): tap(t); time.sleep(1); shot("tab_" + t.lower())
    tap("More"); time.sleep(1); shot("tab_more")
    tap("Milk"); time.sleep(1); shot("milk"); sh("input keyevent 4"); tap("Garage rent"); time.sleep(1); shot("garage"); sh("input keyevent 4"); tap("Settings"); time.sleep(1); shot("settings"); sh("input keyevent 4"); time.sleep(1); tap("Calendar"); tap("Add reminder"); time.sleep(1); tap("All day"); time.sleep(1); shot("clock"); 
step("other screens", others)
def dark():
    sh("am force-stop com.tracker.app"); sh("cmd uimode night yes"); time.sleep(2); launch(); time.sleep(1); shot("11_dark"); sh("input swipe 500 1700 500 300 300"); time.sleep(1.5); shot("12_dark_scrolled"); tap("Add reminder"); time.sleep(1); shot("13_dark_dialog"); tap("Cancel")
    for t in ("Calendar", "Assistant", "Money", "More"): tap(t, last=True); time.sleep(1); shot("dark_" + t.lower())
    sh("cmd uimode night no"); time.sleep(2)
step("dark", dark)
def overdue():
    sh("settings put global auto_time 0"); adb("root"); time.sleep(3)
    import datetime; d = datetime.datetime.now() + datetime.timedelta(days=3); sh("date " + d.strftime("%m%d1000%Y.00")); time.sleep(1); say(sh("date")); sh("am force-stop com.tracker.app"); launch(); time.sleep(2); shot("14_overdue"); say(ui())
    n = find("Done: ", exact=False); tapxy(n[3]); time.sleep(.8); shot("15_overdue_done"); tap("Undo"); time.sleep(1); assert find(n[1]), "not back"
step("overdue and undo", overdue)
def big():
    sh("settings put system font_scale 2.0"); time.sleep(3); launch(); tap("Today"); time.sleep(1); shot("16_font2"); sh("input swipe 500 1700 500 500 300"); time.sleep(1.5); shot("17_font2_more"); sh("settings put system font_scale 1.0")
step("font 200%", big)
def small():
    sh("wm size 720x1280"); sh("wm density 360"); time.sleep(2); sh("am force-stop com.tracker.app"); time.sleep(3); launch(); time.sleep(2); shot("18_small"); sh("wm size reset"); sh("wm density reset"); time.sleep(2)
step("small phone 320dp", small)
def land(): launch(); sh("settings put system accelerometer_rotation 0"); sh("settings put system user_rotation 1"); time.sleep(3); shot("19_landscape"); sh("settings put system user_rotation 0"); time.sleep(2)
step("landscape", land)
def rtl(): sh("settings put global debug.force_rtl 1"); sh("setprop debug.force_rtl 1"); sh("am force-stop com.tracker.app"); launch(); time.sleep(1); shot("20_rtl")
step("rtl", rtl)
c = crash(); say("crashes:", c[-3000:] if "com.tracker.app" in c else "none"); say(f"RESULT {ok} passed, {bad} failed")
