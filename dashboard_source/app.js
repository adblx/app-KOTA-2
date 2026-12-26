const Q=new URLSearchParams(location.search),PREVIEW=Q.has('preview'),INSET=+Q.get('inset')||0;
const $=id=>document.getElementById(id);
const store={get(k,d){try{const v=localStorage.getItem(k);return v===null?d:JSON.parse(v)}catch(e){return d}},set(k,v){try{localStorage.setItem(k,JSON.stringify(v))}catch(e){}}};
const P={
home:'<path d="M12 3 2.5 11H5v9.500h5.200V15h3.600v5.500H19V11h2.500z" fill="currentColor"/>',
log:'<path d="M5 2h10l5 5v15H5zM8 9v2h8V9zm0 4v2h9v-2zm0 4v2h6v-2z" fill="currentColor" fill-rule="evenodd"/>',
gear:'<path fill="currentColor" fill-rule="evenodd" d="M10 2h4l.5 2.700 1.800.8 2.300-1.600 2.800 2.800-1.600 2.300.8 1.800L23 11.300v3.200l-2.400.5-.8 1.800 1.600 2.300-2.800 2.800-2.300-1.600-1.800.8-.5 2.400h-4l-.5-2.400-1.800-.8-2.300 1.600-2.800-2.800L5 16.800 4.200 15 1.500 14.500v-4l2.700-.5.8-1.800-1.600-2.300 2.800-2.8 2.300 1.600 1.800-.8zM12 8.500a3.800 3.800 0 1 0 0 7.600 3.800 3.800 0 0 0 0-7.600z"/>',
user:'<g fill="currentColor"><circle cx="12" cy="7" r="4.800"/><path d="M3 21c0-5 4-7.500 9-7.500s9 2.500 9 7.500z"/></g>',
menu:'<path d="M3 6h18M3 12h18M3 18h18"/>',bell:'<path d="M6 17V10a6 6 0 0 1 12 0v7l2 1H4zM10 21h4"/>',
back:'<path d="M15 4 7 12l8 8"/>',right:'<path d="m9 5 7 7-7 7"/>',down:'<path d="m5 9 7 7 7-7"/>',
house:'<path d="m3 11 9-8 9 8M5 10v10h5v-6h4v6h5V10"/>',
person:'<circle cx="12" cy="8" r="4"/><path d="M4 21v-2c0-3 4-5 8-5s8 2 8 5v2z"/>',
lock:'<rect x="4.500" y="10" width="15" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3M12 14v3"/>',
eyeoff:'<path d="M2 12s4-6 10-6 10 6 10 6-4 6-10 6S2 12 2 12zM4 3l16 18"/><circle cx="12" cy="12" r="3"/>',
eye:'<path d="M2 12s4-6 10-6 10 6 10 6-4 6-10 6S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
arrow:'<path d="M3 12h17M13 5l7 7-7 7"/>',crown:'<path d="M3 19h18l1-12-5.500 4L12 4l-4.500 7L2 7z" fill="currentColor" stroke="none"/>',
save:'<path d="M3 3h14l4 4v14H3z" fill="currentColor"/><path d="M7 3h9v6H7zM7 14h10v7H7z" fill="#4636d8" stroke="none"/>',
filter:'<path d="M3 4h18l-7 8v8l-4-2v-6zM6 8h12"/>',
check:'<path d="m5 13 4 4 10-11"/>',
doc:'<rect x="4" y="3" width="16" height="18" rx="3" fill="currentColor"/><path d="M8 8h8M8 12h8M8 16h5" stroke="#20255a"/>',
radiobox:'<rect x="3" y="8" width="18" height="13" rx="2"/><path d="m6 8 11-5"/><circle cx="9" cy="14.500" r="3"/><path d="M15 12h3M15 16h3"/>',
chart:'<path d="M4 21v-6h4v6zM10 21v-9h4v9zM16 21v-7h4v7z" fill="currentColor"/><path d="m3 11 6-6 4 3 7-6M15 2h5v5"/>',
idc:'<rect x="4" y="4" width="16" height="17" rx="3"/><path d="M9 3h6v3H9z"/><circle cx="12" cy="13" r="2.500"/>',
role:'<path d="M12 3 20 8v9l-3 4H7l-3-4V8z"/><path d="M8 11h8v5H8z"/>',
date:'<rect x="4" y="5" width="16" height="16" rx="3"/><path d="M9 3h6v4H9zM12 10v6m-2.500-2.500L12 16l2.500-2.500"/>',
info:'<rect x="3" y="3" width="18" height="18" rx="6"/><path d="M12 8v.1M12 12v5"/>',
logout:'<path d="M10 4H4v16h6M9 12h12m-5-5 5 5-5 5"/>',
users:'<circle cx="10" cy="8" r="4"/><path d="M3 20c0-4 3-6 7-6s7 2 7 6zM17 9a3 3 0 0 1 0 6"/>',
vol:'<path d="M3 9h4l5-5v16l-5-5H3z" fill="currentColor"/><path d="M15 9a4 4 0 0 1 0 6M18 6a8 8 0 0 1 0 12"/>',
eq:'<path d="M5 20v-8M12 20V5M19 20V9" stroke-width="4"/>'};
const svg=(n,sw=2)=>`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw}" stroke-linecap="round" stroke-linejoin="round">${n in P?(['home','log','gear','user'].includes(n)?`<g stroke="none">${P[n]}</g>`:P[n]):''}</svg>`;
const at=(x,y,w,h,extra='')=>`left:${x}px;top:${y}px;${w!=null?`width:${w}px;`:''}${h!=null?`height:${h}px;`:''}${extra}`;
const T=(x,y,s,size,o={})=>`<div class="a ${o.c||''}" style="${at(x,y)}font-size:${size}px;line-height:${size*1.25}px;font-weight:${o.w||400};color:${o.col||'#fff'};${o.s||''}" ${o.d||''}>${s}</div>`;
const Tc=(cx,y,s,size,o={})=>T(cx-300,y,s,size,{...o,s:'width:600px;text-align:center;pointer-events:none;'+(o.s||'')});
const I=(n,x,y,sz,col='#fff',d='',sw=2)=>`<div class="a ${d?'tap':''}" style="${at(x,y,sz,sz)}color:${col}" ${d}>${svg(n,sw)}</div>`;
const IMG=(n,x,y,w,h,st='',d='')=>`<img class="a ${d?'tap':''}" src="${n}" style="${at(x,y,w,h)}${st}" ${d}>`;
const C=(x,y,w,h,st='',d='',inner='')=>`<div class="card ${d?'tap':''}" style="${at(x,y,w,h)}${st}" ${d}>${inner}</div>`;
const go=s=>`data-go="${s}"`,act=a=>`data-act="${a}"`;

const BOTS=[['Pak Camat','Admin &amp; Pelayanan Warga'],['Pak Polisi','Keamanan &amp; Layanan Darurat'],['AI Manager','Manajemen &amp; Analitik'],['AI Marketing','Promosi &amp; Informasi']];
const DEMO_MODE=!!(window.KotaNative&&window.KotaNative.profileRole()==='Demo');
const statusTone=value=>{const s=String(value||'').toLowerCase();if(s.includes('sudah diperiksa')||s==='online')return ['#123c2b','#55f0a0'];if(s.includes('sebagian')||s.includes('reconnecting')||s.includes('starting')||s.includes('connecting'))return ['#3a2d18','#ffc66d'];if(s==='offline'||s.includes('gagal'))return ['#3a1d2a','#ff91a8'];return ['#252746','#b4b7e0']};
const botStatusLabel=value=>({online:'Online',offline:'Offline',reconnecting:'Menyambung ulang',starting:'Memulai',connecting:'Menghubungkan',unknown:'Belum diketahui'}[String(value||'').toLowerCase()]||value||'Belum dicek');
const getDashboardBots=()=>{
 if(!window.KotaNative)return BOTS.map((b,i)=>({id:String(i),name:b[0],icon:'',status:'unknown'}));
 const count=window.KotaNative.botCount();
 return Array.from({length:count},(_,i)=>({id:window.KotaNative.botId(i),name:window.KotaNative.botName(i),icon:window.KotaNative.botIcon(i),status:window.KotaNative.botStatus(i)}));
};
const safeImage=value=>/^(https:\/\/|data:image\/(png|jpeg|webp);base64,)/i.test(String(value||''))?String(value):'';

const getDashboardLogs=()=>window.KotaNative?Array.from({length:window.KotaNative.notificationCount()},(_,i)=>{const level=String(window.KotaNative.notificationLevel(i)||'info').toLowerCase();const source=String(window.KotaNative.notificationSource(i)||'server');return [level==='error'||level==='critical'||level==='fatal'?'err':level==='warning'||level==='warn'?'warn':'info',window.KotaNative.notificationTitle(i),window.KotaNative.notificationDetail(i),source,window.KotaNative.notificationCategory(i)||'sistem'] }):[];
const CATS=['Pesan Bot','Moderasi','Notifikasi'];
const WELCOME='Selamat datang di KOTA KITA,\n{user}!\n\nJangan lupa untuk membaca\nperaturan server yaa 😄';
let cur='login',hist=[],bot=0,cat=0,filter='semua',playing=true,vol=store.get('vol',50);
const key=()=>`msg_${bot}_${cat}`;
const msg=()=>store.get(key(),{on:true,text:bot==0&&cat==0?WELCOME:'',img:'welcome.png'});

const nav=sel=>{const it=(x,i,l,s)=>`<div class="ni tap ${sel==s?'sel':''}" style="left:${x}px" ${go(s)}>${svg(i)}${l}</div>`;
return `<div class="nav ${cur=='home'?'mini':''}">${it(72,'home','Home','home')}${it(212,'log','Log','log')}${it(538,'gear','Pengaturan','set')}${it(678,'user','Profil','profile')}<img class="center tap" src="logo_navbar.png" ${go('home')} style="object-fit:contain"></div>`};

const S={
login:{w:772,h:1610,html(){return IMG('login.jpg',0,0,772,1610)
+Tc(386,603,'"Satu Kota, Banyak Cerita"',31,{col:'#eef0ff'})
+C(46,694,680,611,'background:linear-gradient(160deg,#1b194a,#121238 45%,#0f102f);border-color:#34347a;border-radius:44px')
+Tc(386,744,'Masuk ke Control Center',32,{w:700})
+Tc(386,794,'Kelola seluruh bot KOTA KITA dalam',25.500,{col:'#bfc2ee'})+Tc(386,830,'satu aplikasi.',25.500,{col:'#bfc2ee'})
+C(92,906,589,99,'border-radius:22px;background:#12123255;border-color:#383b72')+I('person',118,931,48,'#b4b6e6')
+`<input class="f a" id="uid" inputmode="numeric" placeholder="ID Discord" style="${at(188,931,460,50)}font-size:26px">`
+C(92,1030,589,99,'border-radius:22px;background:#12123255;border-color:#383b72')+I('lock',118,1056,48,'#b4b6e6')
+`<input class="f a" id="pw" type="password" placeholder="Password" style="${at(188,1055,400,50)}font-size:26px">`
+I('eyeoff',611,1060,42,'#b4b6e6',act('eye'))
+`<div class="a grad tap" style="${at(92,1166,589,98)}border-radius:24px" ${act('login')}></div>`
+`<div class="a" style="${at(312,1191,48,48)}pointer-events:none">${svg('arrow',2.600)}</div>`
+T(383,1199,'Login',31,{w:700,s:'pointer-events:none'})
+I('crown',208,1356,40,'#ffb82e')+T(262,1361,'KOTA KITA Control Center v1.0.0',22,{col:'#c3c5ea'})}},

home:{w:784,h:1610,nav:'home',html(){
const liveBots=getDashboardBots();
let h=`<div class="a" style="${at(0,0,784,460)}background:radial-gradient(ellipse at 60% 30%,#1b1b4a88,transparent 70%)"></div>`
+I('menu',36,81,56,'#fff',act('menu'),2.400)+`<div class="a" style="${at(130,88,2,48)}background:#2a2d55"></div>`
+T(165,66,'KOTA KITA',31,{w:700})+T(165,100,'Control Center',28,{w:700})+`<div class="a" style="${at(165,138,90,4)}background:#6b4cff"></div>`
+I('bell',694,83,54,'#fff',act('notif'))
+(()=>{const label=DEMO_MODE?'Offline • Demo':(window.KotaNative?window.KotaNative.systemStatus():'Belum diperiksa');const tone=statusTone(label);return `<div class="pill" style="${at(36,174,227,52)}background:${tone[0]};color:${tone[1]}"><i></i>${label}</div>`})()
+T(335,166,'Terakhir update:',23,{col:'#d5d7f5',s:'width:400px;text-align:right'})+T(335,198,window.KotaNative?window.KotaNative.systemUpdatedAt():'Belum ada hasil tes',23,{col:'#d5d7f5',s:'width:400px;text-align:right'})
+IMG('banner.jpg',30,250,727,214,'border-radius:28px;border:1.5px solid #5b50e0;box-shadow:0 0 24px #3b30d077')
+T(71,283,'Dashboard',50,{w:700})+T(72,354,'Pantau &amp; kelola semua bot KOTA KITA',24.500,{col:'#d8d9fa'})+T(72,389,'secara real-time.',24.500,{col:'#d8d9fa'})
+T(36,503,'Overview Sistem',30,{w:500})+T(617,508,'Lihat Detail',22,{col:'#8d7bff',c:'tap',d:act('detail')})+I('right',728,509,27,'#8d7bff','',2.600);
const count=(key)=>window.KotaNative?window.KotaNative.botStatusCount(key):0;
const cards=[String(count('all')||'—'),String(count('online')||'0'),String(count('offline')||'0'),window.KotaNative?window.KotaNative.dashboardUptime():'—'];
[[36,170,cards[0],'Bot Utama','#d6d8ff','#1b2150'],[230,159,cards[1],'Bot Online','#2ff0c0','#12302f'],[412,160,cards[2],'Bot Offline','#ffb3c6','#2b1a35'],[596,158,cards[3],'Uptime API','#d6d8ff','#1d1c46']].forEach((c,i)=>{const m=c[0]+c[1]/2;
h+=C(c[0],554,c[1],197,`background:linear-gradient(160deg,${c[5]},#14162f);border-radius:24px`)+IMG(`stat${i}.png`,m-44,566,88,88,'-webkit-mask-image:radial-gradient(closest-side,#000 70%,transparent 100%)')
+Tc(m,655,c[2],i==3?30:39,{w:700})+Tc(m,705,c[3],21.500,{col:c[4],w:i==1?500:400})});
if(window.KotaNative&&window.KotaNative.dashboardError())h+=T(37,758,'Data overview: '+window.KotaNative.dashboardError(),17,{col:'#ff9bad',s:'white-space:normal;width:700px'});
h+=T(37,792,'Daftar Bot',30,{w:500})+T(609,797,'Lihat Semua',22,{col:'#8d7bff',c:'tap',d:act('all')})+I('right',728,797,27,'#8d7bff','',2.600);
liveBots.forEach((b,i)=>{const y=842+i*93.500;const icon=safeImage(b.icon);const raw=b.status||'offline';const label=botStatusLabel(raw);const tone=statusTone(raw);
h+=C(36,y,718,89,'border-radius:28px',act('bot:'+i))+'<div style="pointer-events:none">'+(icon?IMG(icon,55,y+4,78,78,'object-fit:cover;border-radius:18px'):'')+T(165,y+25,b.name,25.500,{w:500})
+`<div class="pill" style="${at(550,y+17,145,53)}background:${tone[0]};color:${tone[1]}"><i></i>${label}</div>`+I('right',708,y+29,31,'#dfe1ff','',2.800)+'</div>'});
const quickY=842+liveBots.length*93.500+35;
h+=T(37,quickY,'Akses Cepat',30,{w:500})+T(609,quickY+6,'Lihat Semua',22,{col:'#8d7bff',c:'tap',d:act('all')})+I('right',728,quickY+6,27,'#8d7bff','',2.600);
[[37,170,'gear','Pengaturan|Bot','set','#232a6e','#aab8ff'],[228,166,'doc','Log Aktivitas','log','#1a1f4c','#aab8ff'],[413,168,'radiobox','Kontrol Radio','radio','#2a1b55','#d9a0ff'],[601,151,'chart','Monitoring|Sistem','mon','#122e38','#2fe59a']].forEach(q=>{const m=q[0]+q[1]/2,l=q[3].split('|');
h+=C(q[0],quickY+49,q[1],120,`background:linear-gradient(160deg,${q[5]},#15173a);border-radius:22px`,q[4]=='mon'?act('detail'):go(q[4]))+`<div style="pointer-events:none">`+I(q[2],m-24,quickY+62,48,q[6])+Tc(m,l[1]?quickY+115:quickY+124,l[0],20,{w:500})+(l[1]?Tc(m,quickY+138,l[1],20,{w:500}):'')+`</div>`});
return h}},

set:{w:776,h:1570,nav:'set',html(){return IMG('tim-developer.png',0,0,776,1570,'object-fit:contain')}},

log:{w:764,h:916,nav:'log',html(){let h=I('back',39,74,46,'#cfd1ff',act('back'),2.800)+T(148,68,'Log Aktivitas',33,{w:700})+I('filter',674,76,46,'#b9bcf5',act('filterinfo'));
[[40,150,'Semua','semua'],[198,120,'Bot','bot'],[326,150,'Sistem','sistem'],[484,110,'API','api'],[602,122,'Fatal','fatal']].forEach(t=>{const s=filter==t[3];h+=`<div class="a tap ${s?'grad':''}" ${act('f:'+t[3])} style="${at(t[0],147,t[1],64)}border-radius:20px;${s?'':'background:#181b3a'};display:flex;align-items:center;justify-content:center;font-size:23px;font-weight:500;color:${s?'#fff':'#cdd0f5'}">${t[2]}</div>`});
const LOGS=getDashboardLogs(),L=LOGS.filter(l=>filter=='semua'||l[4]==filter),H=93.200;
h+=C(29,237,709,Math.max(L.length*H,90),'border-radius:26px;background:#12142f;border-color:#1c1f42');
if(!L.length)h+=Tc(383,290,'Belum ada aktivitas dari backend.',22,{col:'#b4b7e0'});
L.forEach((l,i)=>{const y=237+i*H,c={ok:'#09df6c',info:'#1180ff',warn:'#ff9d2e',err:'#ff4966'}[l[0]];
h+=`<div class="a" style="${at(49,y+22,55,55)}border-radius:50%;background:${c};box-shadow:0 0 18px ${c}77;display:flex;align-items:center;justify-content:center;font-weight:700;font-size:34px">${l[0]=='ok'?'<svg width="36" height="36" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="3.500" stroke-linecap="round" stroke-linejoin="round">'+P.check+'</svg>':l[0]=='info'?'i':l[0]=='warn'?'<svg width="36" height="36" viewBox="0 0 24 24"><path d="M12 2 23 21H1z" fill="#fff"/><path d="M12 9v5m0 3v.1" stroke="'+c+'" stroke-width="2.600" stroke-linecap="round"/></svg>':'<svg width="30" height="30" viewBox="0 0 24 24"><rect x="1" y="1" width="22" height="22" rx="7" fill="#fff"/><path d="m7 7 10 10M17 7 7 17" stroke="'+c+'" stroke-width="3" stroke-linecap="round"/></svg>'}</div>`
+T(162,y+19,l[1],25.500,{w:500})+T(162,y+54,l[2],23,{col:'#b4b7e0'})+T(560,y+31,l[3],21,{col:'#c3c6ee',s:'width:154px;text-align:right'})+(i?`<div class="a" style="${at(45,y,678,1.500)}background:#262a52"></div>`:'')});
return h}},

profile:{w:766,h:1050,nav:'profile',html(){let h=I('back',33,76,46,'#cfd1ff',act('back'),2.800)+T(137,79,'Profil',31,{w:700})
+Tc(383,164,window.KotaNative?window.KotaNative.profileUser():'Pengguna',36,{w:700})+Tc(383,211,'@'+(window.KotaNative?window.KotaNative.profileUsername():'pengguna'),24,{col:'#b4b7e0'})
+C(27,270,711,235,'border-radius:30px;background:linear-gradient(145deg,#191c3d,#11142e);border-color:#34386c')
+C(53,331,122,122,'border-radius:50%;background:linear-gradient(145deg,#8c78ff,#42ddf4);border:3px solid #c5c4ff88')
+C(61,339,106,106,'border-radius:50%;background:#20254a;border:2px solid #d8d9ff55')
+(window.KotaNative&&window.KotaNative.profilePhoto()?`<img class="a" src="data:image/jpeg;base64,${window.KotaNative.profilePhoto()}" style="${at(61,339,106,106)}border-radius:50%;object-fit:cover;border:2px solid #d8d9ff55">`:I('person',87,365,54,'#f5f4ff'))
;[['idc','ID Pengguna',window.KotaNative&&window.KotaNative.profileId()?window.KotaNative.profileId():'Belum tersedia',315],['role','Role',window.KotaNative?window.KotaNative.profileRole():'Pengguna',385],['date','Bergabung Sejak',window.KotaNative&&window.KotaNative.profileCreatedAt()?window.KotaNative.profileCreatedAt().substring(0,10).split('-').reverse().join('-'):'Belum tersedia',455]].forEach((r,i)=>{h+=T(205,r[3],r[1],28,{col:'#b4b7e0',w:500})+T(390,r[3],r[2],28,{s:'width:335px;text-align:right',w:500});if(i<2)h+=`<div class="a" style="${at(205,r[3]+39,495,1)}background:#2b3058"></div>`});
h+=T(37,535,'Menu Akun',25,{w:700});
(()=>{const isOwner=window.KotaNative&&window.KotaNative.profileRole()==='Owner';const isDemo=window.KotaNative&&window.KotaNative.profileRole()==='Demo';
const rows=isDemo?[['chart','Tes Sistem','test'],['gear','Pengaturan API','api'],['user','Buat Akun','create'],['doc','Pengaturan Akun','acc'],['bell','Notifikasi','notif']]:isOwner?[['chart','Tes Sistem','test'],['users','Manajemen Pengguna','manageusers'],['doc','Pengaturan Akun','acc'],['bell','Notifikasi','notif'],['info','Tentang Aplikasi','about']]:[['doc','Pengaturan Akun','acc'],['bell','Notifikasi','notif'],['info','Tentang Aplikasi','about']];
const y0=575,cardH=rows.length*68+8;h+=C(27,570,711,cardH,'border-radius:28px;background:linear-gradient(145deg,#191c3d,#11142e);border-color:#2b3058');
rows.forEach((r,i)=>{const y=y0+i*68;h+=`<div class="a tap" ${act(r[2])} style="${at(35,y,695,65)}${i?'border-top:1px solid #2b3058':''}"></div><div style="pointer-events:none">`+I(r[0],57,y+15,34,'#dfe1ff')+T(119,y+17,r[1],29,{w:500})+I('right',680,y+16,30,'#aeb2f0','',2.600)+`</div>`});
const logoutY=570+cardH+17;h+=C(27,logoutY,711,68,'border-radius:22px;background:linear-gradient(100deg,#76263f,#401a32);border-color:#a83c5d',act('logout'))+I('logout',61,logoutY+17,34,'#ff9bad')+T(119,logoutY+17,'Keluar',29,{w:700,col:'#fff'});
})()
return h}},

radio:{w:764,h:916,nav:'profile',html(){let h=I('back',36,75,46,'#cfd1ff',act('back'),2.800)+T(144,68,'Kontrol Radio',33,{w:700})+I('eq',676,77,46,'#8c5cff',act('detail'))
+C(22,129,721,152,'border-radius:30px;border-color:#1c2048')+IMG('radio.png',55,151,114,114)+T(199,168,'Kota FM <span style="font-size:31px;font-weight:500">#4754</span>',37,{w:700})+T(199,224,'Radio Komunitas KOTA KITA',25,{col:'#c9ccf2'})
+`<div class="pill ${DEMO_MODE?'off':'on'}" style="${at(545,162,151,53)}"><i></i>${DEMO_MODE?'Offline • Demo':'Online'}</div>`
+C(40,293,687,268,'border-radius:34px;background:#0f1130;border-color:#31356a');
const hs=[24,34,64,40,66,104,66,30,26,44,22];const hs2=[26,30,64,36,62,96,60,28,24,44,22];
[[80,hs],[480,hs2]].forEach(([x0,a],k)=>a.forEach((v,i)=>{h+=`<div class="a bar" style="${at(x0+i*21.200-4,390-v/2,8.500,v)}border-radius:6px;background:linear-gradient(#a748ff,#4b3dff);box-shadow:0 0 9px #6b3dff99;animation:w ${.6+((i*7+k)%5)/10}s ease-in-out ${-i/7}s infinite alternate"></div>`}));
h+=`<div class="a tap" ${act('play')} id="play" style="${at(320,326,130,130)}border-radius:50%;background:radial-gradient(circle,#4650ff,#2d33e8);border:8px solid #15184a;box-shadow:0 0 0 3px #5a3df0aa,0 0 28px #4a3dff99;display:flex;align-items:center;justify-content:center"></div>`
+Tc(384,480,'Prambors - Top 40',28,{w:500})+Tc(384,519,'Musik Terbaik, Untuk Kita',22,{col:'#aeb2e0'})
+I('vol',56,577,36,'#dfe1ff')+`<input type="range" id="vol" class="a" min="0" max="100" value="${vol}" style="${at(130,577,492,32)}">`+T(610,582,vol+'%',23,{s:'width:100px;text-align:right',d:'id="volt"'})
+C(27,636,353,116,'border-radius:22px')+T(55,656,'Status',25,{col:'#d5d7f5'})+T(55,701,'<span id="st"></span>',23,{w:500})
+C(389,636,353,116,'border-radius:22px')+T(470,656,'Channel',25,{col:'#d5d7f5'})+T(470,701,'Warkop',23,{w:500});
return h},after(){paintPlay();paintVol()}}
};

function paintSw(on){const s=$('sw');s.style.background=on?'linear-gradient(90deg,#3a3cf0,#5c38f5)':'#2d3060';s.firstChild.style.left=on?'45px':'5px'}
function paintPlay(){$('play').innerHTML=playing?'<svg width="44" height="44" viewBox="0 0 24 24"><path d="M6.500 4h3.600v16H6.500zM14 4h3.600v16H14z" fill="#fff"/></svg>':'<svg width="60" height="60" viewBox="0 0 24 24"><path d="M7 4 20 12 7 20z" fill="#fff"/></svg>';
$('st').innerHTML=playing?'<span style="color:#14ef7c"><svg width="22" height="22" viewBox="0 0 24 24" style="vertical-align:-3px"><circle cx="12" cy="12" r="11" fill="#14ef7c"/><path d="m7 12 3.5 3.5L17 9" fill="none" stroke="#0e1530" stroke-width="3"/></svg> Stream Aktif</span>':'<span style="color:#ff9d2e">⏸ Stream Dijeda</span>';
document.querySelectorAll('.bar').forEach(b=>b.style.animationPlayState=playing&&!PREVIEW?'running':'paused')}
function paintVol(){const v=$('vol');v.style.background=`linear-gradient(90deg,#4a35f0 ${vol}%,#232752 ${vol}%) center/100% 12px no-repeat`;$('volt').textContent=vol+'%'}
const css=document.createElement('style');css.textContent='@keyframes w{from{transform:scaleY(.55)}to{transform:scaleY(1.08)}}#vol{-webkit-appearance:none;border-radius:8px;outline:0}#vol::-webkit-slider-thumb{-webkit-appearance:none;width:32px;height:32px;border-radius:50%;background:#7a4cff;border:3px solid #b9a0ff;box-shadow:0 0 12px #7a4cff}';document.head.appendChild(css);

function render(){
const s=S[cur],st=$('stage'),k=innerWidth/s.w,H=innerHeight/k;
const push=Math.max(0,INSET-64*k*.6)/k;
const hasNav=['home','log','profile','radio','set'].includes(cur);
const contentHeight=cur==='home'?Math.max(s.h,842+getDashboardBots().length*93.5+260):s.h;
st.style.cssText=`width:${s.w}px;height:${H}px;transform:scale(${k});background:${cur=='login'?'#090a22':'linear-gradient(#0a0c22,#090b1e)'}`;
const nh=['home','log','profile','set'].includes(cur)?100:132,ph=contentHeight-(hasNav?nh:0)+push;
let pageHtml='';
try {
 pageHtml=s.html();
} catch(err) {
 console.error('KOTA KITA page render failed:',cur,err);
 const detail=String(err&&err.message||err).replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));
 pageHtml=cur==='profile'
  ? '<div style="position:absolute;left:30px;right:30px;top:170px;padding:24px;border:1px solid #a83c5d;border-radius:22px;background:#401a32;color:#fff;font:22px R, sans-serif;white-space:normal"><b>Profil gagal dimuat</b><p style="margin-top:14px;font-size:16px;color:#ffd6df">Kesalahan tampilan: '+detail+'</p><p style="margin-top:12px;font-size:14px;color:#e9b9c5">Kembali ke Dashboard lalu coba buka Profil lagi.</p></div>'
  : '<div style="padding:24px;color:#fff;font:18px R,sans-serif">Halaman gagal dimuat: '+detail+'</div>';
}
st.innerHTML=`<div class="scroll"><div class="page" style="height:${cur=='login'?Math.max(s.h+push,H):ph+(hasNav?nh+2:16)}px"><div style="position:absolute;left:0;right:0;top:${cur=='login'?Math.max(0,(H-s.h)/2):push}px">${pageHtml}</div></div></div>${hasNav?nav(s.nav):''}`;
if(PREVIEW)st.insertAdjacentHTML('beforeend',`<div style="pointer-events:none">${T(cur=='set'?61:cur=='login'?73:54,cur=='login'?35:cur=='set'?25:22,'9:41',27,{w:700})}<svg class="a" style="${at(s.w-192,cur=='login'?37:25,130,28)}" viewBox="0 0 130 28" fill="#fff"><path d="M2 18h5v8H2zm9-5h5v13h-5zm9-5h5v18h-5zm9-5h5v23h-5z"/><path d="M42 10q16-14 32 0l-4 4q-12-10-24 0zm7 7q9-8 18 0l-9 9z"/><rect x="88" y="6" width="34" height="18" rx="4"/><rect x="123" y="11" width="4" height="8"/></svg></div>`);
s.after&&s.after()}
function show(n,back){if(n==cur)return;if(!back&&cur!='login')hist.push(cur);cur=n;render()}
function toast(m){const t=$('toast');t.textContent=m;t.className='show';clearTimeout(t.x);t.x=setTimeout(()=>t.className='',2200)}
function sheet(title,items,cb){const s=$('sheet');s.dataset.kind='';s.innerHTML=`<div><h4>${title}</h4>${items.map((x,i)=>`<p data-i="${i}">${x}</p>`).join('')}</div>`;s.className='show';s.onclick=e=>{const i=e.target.dataset.i;s.className='';if(i!==undefined&&cb)cb(+i)}}
const esc=v=>String(v||'').replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));
function showNotif(){const N=window.KotaNative,items=Array.from({length:N.notificationCount()},(_,i)=>{const d=N.notificationDetail(i);return esc(N.notificationTitle(i))+(d?'<br><small>'+esc(d)+'</small>':'')});
sheet('Pesan',items.length?items:[N.notificationsLoaded()?'Tidak ada pesan':'Memuat pesan…'],()=>{});$('sheet').dataset.kind='notif'}
window.goBack=()=>{if($('sheet').className){$('sheet').className='';return true}if(cur=='login'||(cur=='home'&&!hist.length))return false;cur=hist.pop()||'home';render();return true};
let draft=null;
const A={
login(){const u=$('uid').value.trim(),p=$('pw').value;if(!u||!p)return toast('Isi ID Discord dan Password dulu');$('pw').blur();hist=[];show('home')},
eye(){const p=$('pw'),h=p.type=='password';p.type=h?'text':'password';document.querySelector('[data-act=eye]').innerHTML=svg(h?'eye':'eyeoff')},
back(){if((cur==='log'||cur==='profile')&&window.KotaNative){window.KotaNative.navigate('home');return}goBack()},
menu(){const to=['set','log','radio','profile'];sheet('Menu',['Pengaturan Bot','Log Aktivitas','Kontrol Radio','Profil'],i=>show(to[i]))},
notif(){if(window.KotaNative){if(cur==='profile'){window.KotaNative.navigate('notif');return}showNotif();window.KotaNative.refreshData();return}sheet('Pesan',['Tidak ada pesan'],()=>{})},
detail(){if(window.KotaNative){window.KotaNative.navigate('monitor');return}toast('Monitoring tersedia di aplikasi')},
all(){if(window.KotaNative){window.KotaNative.navigate('monitor');return}toast('Monitoring tersedia di aplikasi')},
bot(i){if(window.KotaNative){window.KotaNative.navigate('monitor');return}bot=+i;show('set')},
pickbot(){sheet('Pilih Bot',BOTS.map(b=>b[0]),i=>{bot=i;render()})},
pickcat(){sheet('Pilih Kategori',CATS,i=>{cat=i;render()})},
toggle(){const m=msg();m.on=!m.on;m.text=$('txt').value;store.set(key(),m);paintSw(m.on)},
pick(){$('file').click()},
save(){const m=msg();m.text=$('txt').value;store.set(key(),m);toast('Tersimpan di HP ini (belum terkirim ke bot)')},
f(v){filter=v;render()},filterinfo(){toast('Pilih filter: Semua, Bot, Sistem, API, atau Fatal')},
play(){playing=!playing;paintPlay()},
manageusers(){if(window.KotaNative){window.KotaNative.navigate('users');return}toast('Manajemen Pengguna')},
acc(){if(window.KotaNative){window.KotaNative.navigate('account');return}sheet('Pengaturan Akun',['Form pengaturan akun'])},
about(){sheet('Tentang Aplikasi',['Versi: 1.0.1','Tanggal update APK: 22 Desember 2026'])},
logout(){hist=[];show('login')}};
document.addEventListener('click',e=>{if(e.target.closest('#sheet'))return;const g=e.target.closest('[data-go]'),a=e.target.closest('[data-act]');if(g){if(['home','log','profile','set'].includes(cur)&&['log','set','profile','users','home'].includes(g.dataset.go)&&window.KotaNative){window.KotaNative.navigate(g.dataset.go);return}show(g.dataset.go)}else if(a){const[n,v]=a.dataset.act.split(':');if(cur==='profile'&&n==='logout'&&window.KotaNative){window.KotaNative.logout();return}if(cur==='profile'&&['api','test','create'].includes(n)&&window.KotaNative){window.KotaNative.navigate(n);return}A[n](v)}});
document.addEventListener('input',e=>{if(e.target.id=='vol'){vol=+e.target.value;store.set('vol',vol);paintVol()}});
$('file').onchange=e=>{const f=e.target.files[0];if(!f)return;const r=new FileReader();r.onload=()=>{const im=new Image();im.onload=()=>{const k=Math.min(1,800/im.width),c=document.createElement('canvas');c.width=im.width*k;c.height=im.height*k;c.getContext('2d').drawImage(im,0,0,c.width,c.height);const m=msg();m.text=$('txt').value;m.img=c.toDataURL('image/jpeg',.85);store.set(key(),m);render()};im.src=r.result};r.readAsDataURL(f);e.target.value=''};
let lw=innerWidth,lh=innerHeight;addEventListener('resize',()=>{if(innerWidth!=lw||Math.abs(innerHeight-lh)>250&&!/INPUT|TEXTAREA/.test(document.activeElement.tagName)){lw=innerWidth;lh=innerHeight;render()}});
window.refreshDashboardData=()=>{if(cur==='home'||cur==='log')render();if($('sheet').className&&$('sheet').dataset.kind==='notif')showNotif()};
if(Q.get('s'))cur=Q.get('s');
document.fonts.load('500 20px R').then(render,render);
