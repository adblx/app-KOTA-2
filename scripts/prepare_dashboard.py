#!/usr/bin/env python3
from pathlib import Path
import base64
import re
import shutil
import subprocess

source_dir = Path("dashboard_source")
target_dir = Path("app/src/main/assets/dashboard")
target_dir.mkdir(parents=True, exist_ok=True)

for item in source_dir.iterdir():
    if item.is_file():
        shutil.copy2(item, target_dir / item.name)
for encoded in (source_dir / "base64").glob("*.b64"):
    output_name = encoded.name[:-4]
    payload = encoded.read_bytes()
    if payload.startswith(b"\x89PNG\r\n\x1a\n"):
        decoded = payload
    else:
        decoded = base64.b64decode(payload.decode("ascii"))
    (target_dir / output_name).write_bytes(decoded)

js_path = target_dir / "app.js"
source = js_path.read_text(encoding="utf-8")

# Remove the decorative filter icon from the Log page and use Dashboard's compact navbar.
filter_button = "+I('filter',674,76,46,'#b9bcf5',act('filterinfo'))"
if source.count(filter_button) != 1:
    raise SystemExit("Could not uniquely locate Log filter button")
source = source.replace(filter_button, "")
old_nav_class = "new Set()"  # Keep this script patch idempotent.
old_nav = "cur=='home'?'mini':''"
new_nav = "(cur=='home'||cur=='log'||cur=='profile'||cur=='set')?'mini':''"
if source.count(old_nav) == 1:
    source = source.replace(old_nav, new_nav)
elif source.count(new_nav) != 1:
    raise SystemExit("Could not uniquely locate navbar sizing expression")

tick = chr(96)

# Consume the closing template delimiter too; leaving it behind breaks all JS parsing.
pattern = r"\+I\('menu',36,81,56,'#fff',act\('menu'\),2\.400\)\+" + tick + r"<div class=.*?</div>" + tick
source, count = re.subn(pattern, "", source, count=1, flags=re.S)
if count != 1:
    raise SystemExit("Could not uniquely remove APK 2 hamburger and divider")

source = source.replace("T(165,66,'KOTA KITA'", "T(36,66,'KOTA KITA'")
source = source.replace("T(165,100,'Control Center'", "T(36,100,'Control Center'")
source = source.replace("$" + "{at(165,138,90,4)}", "$" + "{at(36,138,90,4)}")

pattern = r"\n(?:const quickY=842\+liveBots\.length\*93\.500\+35;|h\+=T\(37,1329,'Akses Cepat')[\s\S]*?\nreturn h\}\},"
source, count = re.subn(pattern, "\nreturn h}},", source, count=1)
if count != 1:
    raise SystemExit("Could not uniquely remove APK 2 Akses Cepat section")

old_listener = "if(g)show(g.dataset.go);else if(a){const[n,v]=a.dataset.act.split(':');A[n](v)}"
new_listener = "if(g){if(cur==='home'&&['log','set','profile'].includes(g.dataset.go)&&window.KotaNative){window.KotaNative.navigate(g.dataset.go);return}show(g.dataset.go)}else if(a){const[n,v]=a.dataset.act.split(':');A[n](v)}"
bridged_listener = "if(g){if((cur==='home'||cur==='log')&&['log','set','profile','home'].includes(g.dataset.go)&&window.KotaNative){window.KotaNative.navigate(g.dataset.go);return}show(g.dataset.go)}else if(a){const[n,v]=a.dataset.act.split(':');A[n](v)}"
profile_listener = "if(g){if(['home','log','profile','set'].includes(cur)&&['log','set','profile','users','home'].includes(g.dataset.go)&&window.KotaNative){window.KotaNative.navigate(g.dataset.go);return}show(g.dataset.go)}else if(a){const[n,v]=a.dataset.act.split(':');if(cur==='profile'&&n==='logout'&&window.KotaNative){window.KotaNative.logout();return}if(cur==='profile'&&['api','test','create'].includes(n)&&window.KotaNative){window.KotaNative.navigate(n);return}A[n](v)}"
demo_listener = "if(g){if(['home','log','profile','set'].includes(cur)&&['log','set','profile','users','home'].includes(g.dataset.go)&&window.KotaNative){window.KotaNative.navigate(g.dataset.go);return}show(g.dataset.go)}else if(a){const[n,v]=a.dataset.act.split(':');if(cur==='profile'&&n==='logout'&&window.KotaNative){window.KotaNative.logout();return}if(cur==='profile'&&['api','test','create'].includes(n)&&window.KotaNative){window.KotaNative.navigate(n);return}A[n](v)}"
owner_listener = "if(g){if(['home','log','profile'].includes(cur)&&['log','set','profile','users','home'].includes(g.dataset.go)&&window.KotaNative){window.KotaNative.navigate(g.dataset.go);return}show(g.dataset.go)}else if(a){const[n,v]=a.dataset.act.split(':');if(cur==='profile'&&n==='logout'&&window.KotaNative){window.KotaNative.logout();return}A[n](v)}"
if source.count(old_listener) == 1:
    source = source.replace(old_listener, new_listener)
elif source.count(new_listener) != 1 and source.count(bridged_listener) != 1 and source.count(profile_listener) != 1 and source.count(owner_listener) != 1 and source.count(demo_listener) != 1:
    raise SystemExit("APK 2 navigation listener is missing or ambiguous")

old_bot = "bot(i){if(+i==4)return show('radio');bot=+i;show('set')},"
monitor_bot = "bot(i){if(window.KotaNative){window.KotaNative.navigate('monitor');return}bot=+i;show('set')},"
if source.count(old_bot) == 1:
    source = source.replace(old_bot, monitor_bot)
elif source.count(monitor_bot) != 1:
    raise SystemExit("Could not uniquely locate APK 2 bot-card action")

# Bagian Approval di bawah Daftar Bot.
approval_js = """
const ac=window.KotaNative&&window.KotaNative.approvalCount?window.KotaNative.approvalCount():-1;
if(ac>=0){const safe=v=>String(v||'').replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));
const top=842+liveBots.length*93.500+20;const one='width:560px;overflow:hidden;white-space:nowrap;text-overflow:ellipsis';
h+=T(37,top,'Approval',30,{w:500});
if(!ac)h+=C(36,top+52,718,89,'border-radius:28px')+T(70,top+80,'Tidak ada approval',24,{col:'#a4a8da'});
for(let i=0;i<ac;i++){const y=top+52+i*105;h+=C(36,y,718,100,'border-radius:28px',act('approval:'+i))+'<div style="pointer-events:none">'
+T(70,y+18,safe(window.KotaNative.approvalTitle(i)),25,{w:500,s:one})+T(70,y+57,safe(window.KotaNative.approvalInfo(i)),19,{col:'#a4a8da',s:one})
+I('right',708,y+35,31,'#dfe1ff','',2.800)+'</div>'}}
"""
end_of_home = "+'</div>'});\nreturn h}},"
if source.count(end_of_home) != 1:
    raise SystemExit("Could not uniquely locate the end of the dashboard page")
source = source.replace(end_of_home, "+'</div>'});" + approval_js + "return h}},")
height = "842+getDashboardBots().length*93.5+260"
if source.count(height) != 1 or source.count(monitor_bot) != 1:
    raise SystemExit("Could not uniquely locate dashboard height or actions")
source = source.replace(height, height + "+(window.KotaNative&&window.KotaNative.approvalCount?"
                        "(window.KotaNative.approvalCount()<0?0:80+Math.max(1,window.KotaNative.approvalCount())*105):0)")
source = source.replace(monitor_bot, "approval(i){window.KotaNative.navigate('approval:'+window.KotaNative.approvalId(+i))}," + monitor_bot)

js_path.write_text(source, encoding="utf-8")
subprocess.run(["node", "--check", str(js_path)], check=True)
if "I('menu',36,81,56" in source or "Akses Cepat" in source:
    raise SystemExit("Forbidden dashboard elements remain")
print("Prepared original APK 2 dashboard; JavaScript syntax verified; hamburger and Akses Cepat removed.")
