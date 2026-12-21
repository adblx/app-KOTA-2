#!/usr/bin/env python3
from pathlib import Path
import re

path = Path("app/src/main/assets/dashboard/app.js")
source = path.read_text(encoding="utf-8")
tick = chr(96)

# Remove original hamburger and divider, then align the original brand header left.
pattern = r"\+I\('menu',36,81,56,'#fff',act\('menu'\),2\.400\)\+" + tick + r"<div class=.*?</div>"
source, count = re.subn(pattern, "", source, count=1, flags=re.S)
if count != 1:
    raise SystemExit("Could not uniquely remove APK 2 hamburger and divider")
source = source.replace("T(165,66,'KOTA KITA'", "T(36,66,'KOTA KITA'")
source = source.replace("T(165,100,'Control Center'", "T(36,100,'Control Center'")
source = source.replace("$" + "{at(165,138,90,4)}", "$" + "{at(36,138,90,4)}")

# Remove only Akses Cepat from the original Home dashboard.
pattern = r"\nh\+=T\(37,1329,'Akses Cepat'[\s\S]*?\nreturn h\}\},"
source, count = re.subn(pattern, "\nreturn h}},", source, count=1)
if count != 1:
    raise SystemExit("Could not uniquely remove APK 2 Akses Cepat section")

# Connect the original bottom navigation and bot cards to APK 1 native pages.
old_listener = "if(g)show(g.dataset.go);else if(a){const[n,v]=a.dataset.act.split(':');A[n](v)}"
new_listener = "if(g){if(cur==='home'&&['log','set','profile'].includes(g.dataset.go)&&window.KotaNative){window.KotaNative.navigate(g.dataset.go);return}show(g.dataset.go)}else if(a){const[n,v]=a.dataset.act.split(':');A[n](v)}"
if source.count(old_listener) != 1:
    raise SystemExit("Could not uniquely locate APK 2 navigation listener")
source = source.replace(old_listener, new_listener)

old_bot = "bot(i){if(+i==4)return show('radio');bot=+i;show('set')},"
new_bot = "bot(i){if(window.KotaNative){window.KotaNative.selectBot(+i);return}if(+i==4)return show('radio');bot=+i;show('set')},"
if source.count(old_bot) != 1:
    raise SystemExit("Could not uniquely locate APK 2 bot-card action")
source = source.replace(old_bot, new_bot)

path.write_text(source, encoding="utf-8")
print("Prepared original APK 2 dashboard: hamburger and Akses Cepat removed; native navigation bridged.")
