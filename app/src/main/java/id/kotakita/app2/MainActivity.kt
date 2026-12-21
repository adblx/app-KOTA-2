package id.kotakita.app2

import android.os.Bundle
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BG = Color(0xFF080A1D)
private val CARD = Color(0xFF191C3D)
private val CARD2 = Color(0xFF12142E)
private val CYAN = Color(0xFFB9BCF5)
private val PURPLE = Color(0xFF8B3DFF)
private val MUTED = Color(0xFFB4B7E0)
private val GREEN = Color(0xFF14EF7C)
private val bots = listOf("Pak Camat", "Pak Polisi", "AI Manager", "AI Marketing", "Kota FM")
private val LocalReadOnly = compositionLocalOf { false }

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  setContent { App() }
 }
}

@Composable
fun App() {
 var page by remember { mutableStateOf("Login") }
 var user by remember { mutableStateOf("") }
 var pass by remember { mutableStateOf("") }
 var bot by remember { mutableStateOf(bots[0]) }
 var category by remember { mutableStateOf("Pesan Bot") }
 var picker by remember { mutableStateOf("") }
 var role by remember { mutableStateOf("") }
 var setupPin by remember { mutableStateOf("") }
 var connectionUrl by remember { mutableStateOf("") }
 val context = LocalContext.current
 val prefs = remember { context.getSharedPreferences("kota_kita_app", android.content.Context.MODE_PRIVATE) }
 LaunchedEffect(Unit) {
  setupPin = prefs.getString("setup_pin", "") ?: ""
  connectionUrl = prefs.getString("connection_url", "") ?: ""
 }
 MaterialTheme(colorScheme = darkColorScheme(primary = CYAN, background = BG, surface = CARD)) {
  Surface(modifier = Modifier.fillMaxSize(), color = BG, contentColor = Color.White) {
  Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF15213A), BG, Color(0xFF080B12))))) {
   if (page == "Login") Login(user, { user = it }, pass, { pass = it }, setupPin.isNotBlank(),
    onLogin = { enteredUser, enteredPass ->
     if (enteredUser == "demo" && enteredPass == "kota123") { role = "Owner"; user = "demo"; pass = ""; page = "Home"; true }
     else if (enteredUser == "setup" && setupPin.isNotBlank() && enteredPass == setupPin) { role = "Setup"; user = "setup"; pass = ""; page = "Home"; true }
     else false
    },
    onCreateSetup = { pin ->
     setupPin = pin
     prefs.edit().putString("setup_pin", pin).apply()
     role = "Setup"; user = "setup"; pass = ""; page = "Home"
    })
   else Column(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f).fillMaxWidth()) {
     CompositionLocalProvider(LocalReadOnly provides (role == "Setup" && page !in listOf("Profil", "Koneksi"))) {
      when (page) {
       "Home" -> Home(bot) { page = it }
       "Pengaturan" -> Settings(bot, { picker = "bot" }, category, { picker = "category" })
       "Log" -> Logs()
       "Notifikasi" -> Notifications()
       "Radio" -> RadioPage()
       "Koneksi" -> ConnectionSettings(connectionUrl, { connectionUrl = it; prefs.edit().putString("connection_url", it).apply() }, { page = "Profil" })
       else -> Profile(user, role, { page = "Koneksi" }) { page = "Login"; role = ""; user = ""; pass = "" }
      }
     }
     if (role == "Setup" && page !in listOf("Profil", "Koneksi")) {
      Text("MODE SETUP • LIHAT SAJA", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
       modifier = Modifier.align(Alignment.TopCenter).padding(top = 7.dp).background(Color(0xCC8C78FF), RoundedCornerShape(20.dp)).padding(horizontal = 13.dp, vertical = 7.dp))
     }
    }
    Nav(page) { page = it }
   }
   if (picker.isNotEmpty()) {
    val choices = if (picker == "bot") bots else when (bot) {
     "Pak Camat" -> listOf("Welcome & DM", "Pengumuman", "Pertanyaan Streamer", "Temp Voice", "Rank & EXP", "KTP Warga", "Role Creation", "Embed Manager", "Channel", "Tampilan")
     "Pak Polisi" -> listOf("Moderasi", "Poin Pelanggaran", "Hukuman", "Penjara", "Laporan", "Channel", "Tampilan")
     "AI Manager" -> listOf("Analisis", "Proposal AI", "Publikasi", "Laporan Marketing", "Draft", "Channel", "Tampilan")
     "AI Marketing" -> listOf("Audit Komunitas", "Profil Komunitas", "Tujuan Publikasi", "Analisis", "Laporan", "Polling", "Tugas Marketing", "Channel", "Tampilan")
     "Kota FM" -> listOf("Kontrol Radio", "Stasiun", "Volume & Audio", "Voice Channel", "Monitoring", "Tampilan")
     else -> listOf("Pesan Bot", "Channel", "Fitur", "Tampilan")
    }
    AlertDialog(onDismissRequest = { picker = "" }, containerColor = CARD2,
     title = { Text(if (picker == "bot") "Pilih Bot" else "Kategori Pengaturan") },
     text = { Column { choices.forEach { choice ->
      Text(choice, Modifier.fillMaxWidth().clickable {
       if (picker == "bot") { bot = choice; category = if (choice == "Kota FM") "Kontrol Radio" else "Pesan Bot" }
       else category = choice
       picker = ""
      }.padding(13.dp))
     } } },
     confirmButton = { TextButton2("Tutup") { picker = "" } })
   }
  }
  }
 }
}


@Composable
fun BrandLogo(modifier: Modifier = Modifier) {
 val context = LocalContext.current
 val bitmap = remember {
  runCatching {
   val encoded = context.assets.open("logo_utama.b64").bufferedReader().use { it.readText() }
   val bytes = Base64.decode(encoded, Base64.DEFAULT)
   BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
  }.getOrNull()
 }
 if (bitmap != null) {
  Image(bitmap = bitmap, contentDescription = "Logo KOTA KITA", modifier = modifier, contentScale = ContentScale.Fit)
 } else {
  Box(modifier.background(Brush.linearGradient(listOf(CYAN, PURPLE)), CircleShape), contentAlignment = Alignment.Center) {
   Icon(Icons.Default.LocationCity, null, tint = Color.White, modifier = Modifier.size(48.dp))
  }
 }
}

@Composable fun TextButton2(label: String, click: () -> Unit) { TextButton(onClick = click) { Text(label) } }

@Composable
fun Login(user: String, setUser: (String) -> Unit, pass: String, setPass: (String) -> Unit, setupExists: Boolean, onLogin: (String, String) -> Boolean, onCreateSetup: (String) -> Unit) {
 val context = LocalContext.current
 var isLoading by remember { mutableStateOf(false) }
 var message by remember { mutableStateOf("") }
 var createSetup by remember { mutableStateOf(false) }
 var setupPin by remember { mutableStateOf("") }
 var confirmPin by remember { mutableStateOf("") }
 val formOffset = remember { Animatable(72f) }
 LaunchedEffect(Unit) { formOffset.animateTo(0f, tween(850)) }
 val cityBackground = remember {
  runCatching {
   BitmapFactory.decodeStream(context.assets.open("login_city_bg.png"))?.asImageBitmap()
  }.getOrNull()
 }

 Box(Modifier.fillMaxSize()) {
  if (cityBackground != null) {
   Image(
    bitmap = cityBackground,
    contentDescription = "Jakarta night city background",
    modifier = Modifier.fillMaxSize(),
    contentScale = ContentScale.Crop
   )
  } else {
   Box(Modifier.fillMaxSize().background(BG))
  }
  Box(
   Modifier.fillMaxSize().background(
    Brush.verticalGradient(
     listOf(Color(0x33050A24), Color(0x55070B27), Color(0x99070B20))
    )
   )
  )
  Column(
   Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 22.dp),
   horizontalAlignment = Alignment.CenterHorizontally,
   verticalArrangement = Arrangement.Center
  ) {
   BrandLogo(Modifier.size(120.dp))
   Spacer(Modifier.height(8.dp))
   Text("KOTA KITA", fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
   Text("CONTROL CENTER", color = CYAN, fontSize = 13.sp, letterSpacing = 4.sp)
   Spacer(Modifier.height(24.dp))
   Column(Modifier.fillMaxWidth().offset(y = formOffset.value.dp)) {
   Column(
    Modifier
     .fillMaxWidth()
     .clip(RoundedCornerShape(25.dp))
     .background(
      Brush.linearGradient(
       listOf(Color(0xE61B2945), Color(0xD9101830), Color(0xE60B1225))
      )
     )
     .border(
      1.dp,
      Brush.linearGradient(listOf(Color(0x887E8CFF), Color(0x5542DDF4), Color(0x667C4DFF))),
      RoundedCornerShape(25.dp)
     )
     .padding(21.dp),
    verticalArrangement = Arrangement.spacedBy(13.dp)
   ) {
    Text("Selamat Datang", fontSize = 23.sp, fontWeight = FontWeight.Bold)
    Text("Masuk untuk mengelola ekosistem bot KOTA KITA.", color = MUTED, fontSize = 12.sp)
    OutlinedTextField(
     value = user, onValueChange = { setUser(it); message = "" },
     modifier = Modifier.fillMaxWidth(),
     label = { Text("Username") },
     leadingIcon = { Icon(Icons.Default.Person, null) },
     singleLine = true, enabled = !isLoading
    )
    OutlinedTextField(
     value = pass, onValueChange = { setPass(it); message = "" },
     modifier = Modifier.fillMaxWidth(),
     label = { Text("Password") },
     leadingIcon = { Icon(Icons.Default.Lock, null) },
     visualTransformation = PasswordVisualTransformation(),
     singleLine = true, enabled = !isLoading
    )
    Box(
     Modifier
      .fillMaxWidth()
      .height(51.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(
       Brush.horizontalGradient(
        listOf(Color(0xFF5145E5), Color(0xFF762FEA), Color(0xFF9B35D8))
       )
      )
      .clickable(enabled = !isLoading) {
       if (user.isBlank() || pass.isBlank()) message = "Username dan password wajib diisi."
       else {
        isLoading = true
        message = if (onLogin(user.trim(), pass)) "" else "Username atau password salah."
        isLoading = false
       }
      },
     contentAlignment = Alignment.Center
    ) {
     if (isLoading) {
      CircularProgressIndicator(
       modifier = Modifier.size(23.dp),
       color = Color.White,
       strokeWidth = 2.5.dp
      )
     } else {
      Row(verticalAlignment = Alignment.CenterVertically) {
       Text("MASUK", fontWeight = FontWeight.Bold, color = Color.White)
       Spacer(Modifier.width(8.dp))
       Icon(Icons.Default.ArrowForward, null, tint = Color.White)
      }
     }
    }
    if (message.isNotBlank()) {
     Text(
      message,
      color = Color(0xFFFFB4AB),
      fontSize = 11.sp,
      modifier = Modifier.fillMaxWidth()
     )
    }
   }
   Spacer(Modifier.height(13.dp))
   }
   TextButton2(if (createSetup) "Kembali ke Login" else if (setupExists) "Akun Setup sudah dibuat" else "Buat Akun Setup") {
    createSetup = !createSetup; setupPin = ""; confirmPin = ""; message = ""
   }
   if (createSetup && !setupExists) {
    OutlinedTextField(setupPin, { setupPin = it }, label = { Text("Buat PIN Setup") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
    OutlinedTextField(confirmPin, { confirmPin = it }, label = { Text("Ulangi PIN") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
    Button(onClick = {
     if (setupPin.length < 4) message = "PIN minimal 4 karakter."
     else if (setupPin != confirmPin) message = "PIN tidak sama."
     else onCreateSetup(setupPin)
    }) { Text("Simpan & Masuk Setup") }
   }
  }
  Text(
   "KOTA KITA CONTROL CENTER • v1.0.0",
   color = Color(0xFF7183A8),
   fontSize = 9.sp,
   letterSpacing = 1.sp,
   modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
  )
 }
}

@Composable fun Header(title: String, sub: String, onNotifications: (() -> Unit)? = null) {
 Column(
  Modifier.fillMaxWidth()
   .background(Brush.horizontalGradient(listOf(Color(0xFF141735), Color(0xFF11132C), Color(0xFF0D0F26))))
   .padding(start = 20.dp, end = 20.dp, top = 19.dp, bottom = 17.dp)
 ) {
  Row(verticalAlignment = Alignment.CenterVertically) {
   BrandLogo(Modifier.size(38.dp))
   Spacer(Modifier.width(10.dp))
   Column(Modifier.weight(1f)) {
    Text("KOTA KITA", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
    Text("Control Center", color = Color(0xFFB4B7E0), fontSize = 10.sp, fontWeight = FontWeight.Medium)
   }
   if (onNotifications != null) {
    IconButton(onClick = onNotifications) {
     Icon(Icons.Default.NotificationsNone, contentDescription = "Notifikasi", tint = Color(0xFFD8D9FA), modifier = Modifier.size(24.dp))
    }
   }
  }
  Spacer(Modifier.height(17.dp))
  Text(title, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .2.sp)
  Text(sub, color = MUTED, fontSize = 12.sp)
}

@Composable fun Section(title: String, sub: String) {
 Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 11.dp)) {
  Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
  Text(sub, color = MUTED, fontSize = 11.sp)
 }
}

@Composable fun RowScope.Metric(value: String, label: String, icon: ImageVector, tint: Color = CYAN) {
 Column(
  Modifier.weight(1f).clip(RoundedCornerShape(19.dp))
   .background(Brush.linearGradient(listOf(Color(0xFF1B2150), Color(0xFF14162F))))
   .border(1.dp, Color(0xFF292D60), RoundedCornerShape(19.dp)).padding(12.dp)
 ) {
  Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
  Spacer(Modifier.height(8.dp))
  Text(value, fontSize = 23.sp, fontWeight = FontWeight.Bold)
  Text(label, color = tint, fontSize = 10.sp)
 }
}

@Composable fun Pill(label: String, good: Boolean) {
 val tint = if (good) GREEN else Color(0xFFFFB45C)
 Text(label, color = tint, fontSize = 9.sp, fontWeight = FontWeight.Bold,
  modifier = Modifier.background(tint.copy(alpha = .13f), CircleShape).padding(horizontal = 9.dp, vertical = 6.dp))
}
@Composable fun BotRow(name: String, online: Boolean, selected: Boolean = false, click: () -> Unit = {}) {
 Row(
  Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
   .background(Brush.linearGradient(listOf(Color(0xFF191C3D), Color(0xFF12142E))))
   .border(1.dp, Color(0xFF262A55), RoundedCornerShape(19.dp))
   .clickable(onClick = click).padding(horizontal = 13.dp, vertical = 11.dp),
  verticalAlignment = Alignment.CenterVertically
 ) {
  Box(Modifier.size(49.dp).clip(CircleShape).background(Color(0xFF24285C)), contentAlignment = Alignment.Center) {
   Text(name.take(1), color = Color(0xFFD6D8FF), fontSize = 21.sp, fontWeight = FontWeight.Bold)
  }
  Spacer(Modifier.width(12.dp))
  Column(Modifier.weight(1f)) {
   Text(name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
   Text(if (selected) "Bot dipilih" else "Layanan Discord", color = MUTED, fontSize = 10.sp)
  }
  Text(if (online) "Online" else "Offline", color = if (online) GREEN else Color(0xFFFF5A6E),
   fontSize = 10.sp, fontWeight = FontWeight.Bold,
   modifier = Modifier.background((if (online) GREEN else Color(0xFFFF5A6E)).copy(alpha = .12f), CircleShape).padding(horizontal = 11.dp, vertical = 7.dp))
  Spacer(Modifier.width(5.dp))
  Icon(Icons.Default.ChevronRight, null, tint = Color(0xFFBFC3FF))
 }
}

@Composable fun Home(selected: String, navigate: (String) -> Unit) {
 LazyColumn(contentPadding = PaddingValues(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
  item { Header("Dashboard", "Pantau dan kelola semua bot KOTA KITA secara real-time.") { navigate("Notifikasi") } }
  item {
   Column(Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp))
    .background(Brush.linearGradient(listOf(Color(0xFF25245F), Color(0xFF17183F), Color(0xFF11132E))))
    .border(1.dp, Color(0xFF343878), RoundedCornerShape(24.dp)).padding(16.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
     Column(Modifier.weight(1f)) {
      Text("OVERVIEW SISTEM", color = Color(0xFFB4B7E0), fontSize = 10.sp, letterSpacing = 1.3.sp)
      Spacer(Modifier.height(4.dp))
      Text("Semua sistem terpantau", fontSize = 16.sp, fontWeight = FontWeight.Bold)
     }
     Icon(Icons.Default.Hub, null, tint = Color(0xFFA98BFF), modifier = Modifier.size(31.dp))
    }
    Spacer(Modifier.height(15.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
     Metric("5", "Bot Terdaftar", Icons.Default.SmartToy)
     Metric("4", "Bot Online", Icons.Default.Wifi, GREEN)
    }
    Spacer(Modifier.height(9.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
     Metric("1", "Bot Offline", Icons.Default.WifiOff, Color(0xFFFF9DAF))
     Metric("99.8%", "Uptime", Icons.Default.QueryStats, Color(0xFFD6D8FF))
    }
   }
  }
  item { Section("Daftar Bot", "Status layanan KOTA KITA") }
  item {
   Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
    BotRow("Pak Camat", true, selected == "Pak Camat") { navigate("Pengaturan") }
    BotRow("Pak Polisi", true, selected == "Pak Polisi") { navigate("Pengaturan") }
    BotRow("AI Manager", false, selected == "AI Manager") { navigate("Pengaturan") }
    BotRow("AI Marketing", true, selected == "AI Marketing") { navigate("Pengaturan") }
    BotRow("Kota FM", true, selected == "Kota FM") { navigate("Radio") }
   }
  }
  item { Section("Akses Cepat", "Jalan pintas fitur utama") }
  item {
   Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
    Quick("Pengaturan Bot", Icons.Default.Tune, Modifier.weight(1f)) { navigate("Pengaturan") }
    Quick("Log Aktivitas", Icons.Default.ReceiptLong, Modifier.weight(1f)) { navigate("Log") }
   }
  }
  item {
   Row(Modifier.padding(horizontal = 18.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
    Quick("Kontrol Radio", Icons.Default.Radio, Modifier.weight(1f)) { navigate("Radio") }
    Quick("Monitoring", Icons.Default.MonitorHeart, Modifier.weight(1f)) { navigate("Log") }
   }
  }
  item { Text("Data di layar ini masih ilustrasi / demo.", color = MUTED, fontSize = 10.sp, modifier = Modifier.padding(20.dp)) }
 }
}

@Composable fun Quick(title: String, icon: ImageVector, modifier: Modifier, click: () -> Unit) {
 Row(modifier.background(CARD, RoundedCornerShape(14.dp)).clickable(enabled = !LocalReadOnly.current, onClick = click).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
  Icon(icon, null, tint = CYAN); Spacer(Modifier.width(8.dp)); Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
 }
}
@Composable fun Activity(title: String, detail: String, icon: ImageVector, tint: Color) {
 Row(verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(10.dp)); Column { Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium); Text(detail, color = MUTED, fontSize = 10.sp) } }
}
@Composable fun Health(name: String) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(name, color = MUTED, fontSize = 10.sp); Text("Healthy", color = GREEN, fontWeight = FontWeight.Bold, fontSize = 11.sp) } }

@Composable fun Selector(label: String, value: String, icon: ImageVector, click: () -> Unit) {
 Column {
  Text(label, color = MUTED, fontSize = 10.sp, letterSpacing = 1.sp)
  Row(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(14.dp)).clickable(enabled = !LocalReadOnly.current, onClick = click).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
   Icon(icon, null, tint = CYAN); Spacer(Modifier.width(11.dp)); Text(value, Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Icon(Icons.Default.ExpandMore, null, tint = MUTED)
  }
 }
}
@Composable fun ToggleSetting(title: String, desc: String, initial: Boolean) {
 var checked by remember(title) { mutableStateOf(initial) }
 Row(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(14.dp)).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
  Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp); Text(desc, color = MUTED, fontSize = 10.sp) }
  Switch(checked, { checked = it }, enabled = !LocalReadOnly.current)
 }
}
@Composable fun EditSetting(title: String, initial: String) {
 var value by remember(title) { mutableStateOf(initial) }
 Column(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(14.dp)).padding(13.dp)) {
  Text(title, fontWeight = FontWeight.SemiBold, fontSize = 12.sp); Spacer(Modifier.height(7.dp))
  OutlinedTextField(value, { value = it }, modifier = Modifier.fillMaxWidth(), readOnly = LocalReadOnly.current)
 }
}
@Composable fun Settings(bot: String, chooseBot: () -> Unit, category: String, chooseCategory: () -> Unit) {
 LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
  item { Header("Pengaturan Bot", "Konfigurasi sesuai bot yang dipilih") }
  item { Column(Modifier.padding(horizontal = 17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
   Selector("PILIH BOT", bot, Icons.Default.SmartToy, chooseBot)
   Selector("KATEGORI PENGATURAN", category, Icons.Default.Tune, chooseCategory)
   Text(category, fontSize = 20.sp, fontWeight = FontWeight.Bold)
   when (category) {
    "Welcome & DM" -> {
     ToggleSetting("Welcome Message", "Kirim sambutan saat member bergabung", true)
     EditSetting("Konten Welcome", "Selamat datang di KOTA KITA, {user}!")
     ToggleSetting("Welcome DM", "Kirim pesan sambutan melalui DM", true)
     EditSetting("Konten DM", "Halo {user}, selamat datang di KOTA KITA.")
     ToggleSetting("Farewell Message", "Kirim pesan saat member keluar", false)
    }
    "Pengumuman" -> {
     EditSetting("Channel Pengumuman", "Pilih channel Discord")
     EditSetting("Konten Pengumuman", "Tulis pengumuman untuk warga...")
     Quick("Kirim Ulang Pengumuman", Icons.Default.Send, Modifier.fillMaxWidth()) {}
    }
    "Pertanyaan Streamer" -> {
     ToggleSetting("Sistem Pertanyaan", "Aktifkan pertanyaan untuk calon streamer", true)
     EditSetting("Channel Pertanyaan", "Pilih channel Discord")
     EditSetting("Role Kreator", "Pilih role Discord")
    }
    "Rank & EXP" -> {
     ToggleSetting("Rank Warga", "Aktifkan sistem rank", true)
     EditSetting("EXP Chat", "Konfigurasi EXP chat")
     EditSetting("EXP Voice", "Konfigurasi EXP voice")
     ToggleSetting("Leaderboard", "Tampilkan peringkat warga", true)
    }
    "KTP Warga" -> {
     ToggleSetting("KTP Warga", "Aktifkan profil identitas warga", true)
     EditSetting("Format Nomor KTP", "Atur format identitas")
    }
    "Role Creation" -> {
     ToggleSetting("Permintaan Role", "Izinkan warga mengajukan role", true)
     EditSetting("Role Approval", "Pilih role pemberi persetujuan")
    }
    "Embed Manager" -> {
     EditSetting("Channel Tujuan", "Pilih channel Discord")
     EditSetting("Judul Embed", "Judul pesan")
     EditSetting("Isi Embed", "Tulis isi pesan...")
     EditSetting("Footer Embed", "KOTA KITA • Satu Kota, Banyak Cerita")
    }
    "Moderasi" -> {
     ToggleSetting("Anti Spam", "Deteksi spam pesan", true)
     ToggleSetting("Filter Kata", "Deteksi kata terlarang", true)
     EditSetting("Channel Log Moderasi", "Pilih channel Discord")
    }
    "Poin Pelanggaran" -> {
     EditSetting("Poin Warning", "Atur bobot pelanggaran")
     EditSetting("Ambang Hukuman", "Atur batas poin")
    }
    "Hukuman" -> {
     ToggleSetting("Warning", "Aktifkan peringatan", true)
     ToggleSetting("Timeout", "Aktifkan timeout", true)
     ToggleSetting("Kick / Ban", "Aktifkan tindakan moderasi", true)
    }
    "Penjara" -> {
     ToggleSetting("Sistem Penjara", "Aktifkan hukuman penjara", true)
     EditSetting("Role Penjara", "Pilih role Discord")
     EditSetting("Channel Penjara", "Pilih channel Discord")
    }
    "Laporan" -> {
     EditSetting("Channel Laporan", "Pilih channel Discord")
     ToggleSetting("Notifikasi Laporan", "Kirim notifikasi laporan", true)
    }
    "Analisis" -> {
     ToggleSetting("Analisis Komunitas", "Aktifkan analisis aktivitas komunitas", true)
     Quick("Jalankan Analisis", Icons.Default.Analytics, Modifier.fillMaxWidth()) {}
    }
    "Proposal AI" -> {
     ToggleSetting("Review Proposal", "Aktifkan pemeriksaan proposal", true)
     Quick("Uji Proposal", Icons.Default.Science, Modifier.fillMaxWidth()) {}
    }
    "Publikasi" -> {
     EditSetting("Channel Publikasi", "Pilih channel Discord")
     EditSetting("Instruksi Publikasi", "Tulis instruksi...")
     Quick("Publikasikan Draft", Icons.Default.Send, Modifier.fillMaxWidth()) {}
    }
    "Laporan Marketing" -> {
     Quick("Lihat Laporan Marketing", Icons.Default.Assessment, Modifier.fillMaxWidth()) {}
     Quick("Analisis Marketing", Icons.Default.QueryStats, Modifier.fillMaxWidth()) {}
    }
    "Draft" -> {
     EditSetting("Konten Draft", "Tulis draft publikasi...")
     Quick("Kirim Draft ke Manager", Icons.Default.Send, Modifier.fillMaxWidth()) {}
    }
    "Audit Komunitas" -> {
     Quick("Jalankan Audit", Icons.Default.Search, Modifier.fillMaxWidth()) {}
     ToggleSetting("Audit Terjadwal", "Jalankan audit otomatis berkala", true)
    }
    "Profil Komunitas" -> {
     EditSetting("Profil Komunitas", "Deskripsikan komunitas KOTA KITA")
     Quick("Simpan Profil", Icons.Default.Save, Modifier.fillMaxWidth()) {}
    }
    "Tujuan Publikasi" -> {
     EditSetting("Channel Target", "Pilih channel publikasi")
     Quick("Periksa Tujuan & Izin", Icons.Default.Security, Modifier.fillMaxWidth()) {}
    }
    "Polling" -> {
     EditSetting("Pertanyaan Polling", "Tulis pertanyaan...")
     EditSetting("Pilihan Polling", "Pisahkan pilihan dengan koma")
    }
    "Tugas Marketing" -> {
     Quick("Lihat Status Tugas", Icons.Default.TaskAlt, Modifier.fillMaxWidth()) {}
     Quick("Retry Tugas Gagal", Icons.Default.Refresh, Modifier.fillMaxWidth()) {}
    }
    "Stasiun" -> {
     Selector("STASIUN RADIO", "Pilih stasiun", Icons.Default.Radio) {}
    }
    "Volume & Audio" -> {
     EditSetting("Volume Default", "50%")
     EditSetting("Sumber Audio", "URL stream")
    }
    "Voice Channel" -> {
     EditSetting("Voice Channel Kota FM", "Pilih channel Discord")
    }
    "Monitoring" -> {
     Quick("Periksa Status Streaming", Icons.Default.MonitorHeart, Modifier.fillMaxWidth()) {}
     Quick("Reconnect Radio", Icons.Default.Refresh, Modifier.fillMaxWidth()) {}
    }
    "Pesan Bot" -> {
     ToggleSetting("Pesan Selamat Datang", "Kirim pesan saat anggota bergabung", true)
     ToggleSetting("Pesan Perpisahan", "Kirim pesan saat anggota keluar", false)
     EditSetting("Konten Pesan", "Selamat datang di KOTA KITA, {user}!")
     EditSetting("Footer Embed", "KOTA KITA • Satu Kota, Banyak Cerita")
     Quick("Pilih Gambar / GIF", Icons.Default.Image, Modifier.fillMaxWidth()) {}
    }
    "Temp Voice" -> {
     ToggleSetting("Temp Voice", "Izinkan anggota membuat ruang suara", true)
     EditSetting("Nama Room Default", "Room {user}")
     EditSetting("Batas Anggota", "0 = tanpa batas")
    }
    "Kontrol Radio" -> {
     ToggleSetting("Radio Aktif", "Aktifkan layanan Kota FM", true)
     EditSetting("Voice Channel", "Pilih channel Discord")
     EditSetting("Sumber Audio", "URL stream")
    }
    else -> {
     ToggleSetting("Aktifkan Fitur", "Nyalakan atau matikan fitur ini", true)
     EditSetting("Channel Tujuan", "Pilih channel Discord")
     ToggleSetting("Notifikasi", "Kirim notifikasi aktivitas", true)
    }
   }
   Button(onClick = {}, enabled = !LocalReadOnly.current, modifier = Modifier.fillMaxWidth().height(49.dp), shape = RoundedCornerShape(13.dp)) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("Simpan Perubahan") }
   Text("Prototype UI: perubahan belum dikirim ke server.", color = MUTED, fontSize = 10.sp)
  } }
 }
}
@Composable fun Logs() {
 var filter by remember { mutableStateOf("Semua") }
 val logs = listOf(
  Triple("Pak Camat", "Berhasil membalas pesan", "09:40") to GREEN,
  Triple("Kota FM", "Memulai stream: Top 40", "09:38") to Color(0xFF399BFF),
  Triple("AI Marketing", "Update konfigurasi berhasil", "09:35") to Color(0xFFFFB45C),
  Triple("Pak Polisi", "Terjadi error: API timeout", "09:32") to Color(0xFFFF5A6E),
  Triple("AI Manager", "Bot kembali online", "09:28") to GREEN
 )
 LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
  item { Header("Log Aktivitas", "Riwayat aktivitas seluruh bot") }
  item {
   Row(Modifier.padding(horizontal = 17.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
    listOf("Semua", "Bot", "Sistem", "Error").forEach { f ->
     FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f, fontSize = 11.sp) },
      colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF4A35F0), selectedLabelColor = Color.White))
    }
   }
  }
  item {
   Column(Modifier.padding(horizontal = 17.dp).fillMaxWidth().clip(RoundedCornerShape(23.dp))
    .background(Color(0xFF12142F)).border(1.dp, Color(0xFF262A55), RoundedCornerShape(23.dp)).padding(15.dp),
    verticalArrangement = Arrangement.spacedBy(0.dp)) {
    logs.filter { filter == "Semua" || (filter == "Error" && it.first.first == "Pak Polisi") || (filter == "Bot" && it.first.first != "AI Marketing") || (filter == "Sistem" && it.first.first == "AI Marketing") }
     .forEachIndexed { index, item ->
      Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
       Box(Modifier.size(42.dp).clip(CircleShape).background(item.second.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
        Icon(if (item.second == GREEN) Icons.Default.Check else if (item.second == Color(0xFFFF5A6E)) Icons.Default.Close else Icons.Default.Info, null, tint = item.second)
       }
       Spacer(Modifier.width(11.dp))
       Column(Modifier.weight(1f)) {
        Text(item.first.first, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(item.first.second, fontSize = 10.sp, color = MUTED)
       }
       Text(item.first.third, fontSize = 10.sp, color = Color(0xFFC3C6EE))
      }
      if (index < logs.size - 1) HorizontalDivider(color = Color(0xFF262A55))
     }
   }
  }
 }
}

@Composable fun Notifications() {
 LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
  item { Header("Notifikasi", "Pemberitahuan dan aktivitas seluruh bot") }
  item {
   Column(Modifier.padding(horizontal = 17.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp))
    .background(Color(0xFF12142F)).border(1.dp, Color(0xFF262A55), RoundedCornerShape(22.dp)).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(19.dp)) {
    Activity("Pak Polisi — Perlu perhatian", "Terjadi error: API timeout • 09:32", Icons.Default.ErrorOutline, Color(0xFFFF5A6E))
    Activity("AI Manager kembali online", "Koneksi bot pulih • 09:28", Icons.Default.CheckCircle, GREEN)
    Activity("Kota FM mulai streaming", "Prambors - Top 40 • 09:38", Icons.Default.Radio, PURPLE)
    Activity("Konfigurasi AI Marketing diperbarui", "Update sistem berhasil • 09:35", Icons.Default.Info, CYAN)
    Activity("Pak Camat aktif", "Berhasil membalas pesan • 09:40", Icons.Default.CheckCircle, GREEN)
   }
  }
 }
}

@Composable fun RadioPage() {
 Column(Modifier.fillMaxSize()) {
  Header("Kontrol Radio", "Kelola layanan streaming Kota FM")
  Column(Modifier.padding(horizontal = 17.dp).fillMaxWidth().clip(RoundedCornerShape(27.dp))
   .background(Brush.linearGradient(listOf(Color(0xFF1B1D50), Color(0xFF10122F))))
   .border(1.dp, Color(0xFF2E326A), RoundedCornerShape(27.dp)).padding(20.dp),
   horizontalAlignment = Alignment.CenterHorizontally) {
   Box(Modifier.size(96.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF4B35F0), Color(0xFF8B3DFF)))), contentAlignment = Alignment.Center) {
    Icon(Icons.Default.Radio, null, tint = Color.White, modifier = Modifier.size(49.dp))
   }
   Spacer(Modifier.height(14.dp))
   Text("Kota FM #4754", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
   Text("Radio Komunitas KOTA KITA", color = MUTED, fontSize = 11.sp)
   Spacer(Modifier.height(12.dp))
   Pill("ONLINE", true)
   Spacer(Modifier.height(22.dp))
   var playing by remember { mutableStateOf(true) }
   var volume by remember { mutableFloatStateOf(.5f) }
   Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
    repeat(23) { i ->
     Box(Modifier.width(6.dp).height((18 + ((i * 17) % 52)).dp).clip(RoundedCornerShape(5.dp))
      .background(Brush.verticalGradient(listOf(Color(0xFFA748FF), Color(0xFF4B3DFF)))))
    }
   }
   Spacer(Modifier.height(22.dp))
   Text("Prambors - Top 40", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
   Text("Musik Terbaik, Untuk Kita", color = MUTED, fontSize = 11.sp)
   Spacer(Modifier.height(18.dp))
   FilledIconButton(onClick = { playing = !playing }, enabled = !LocalReadOnly.current,
    modifier = Modifier.size(68.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFF4A35F0))) {
    Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(34.dp))
   }
   Spacer(Modifier.height(16.dp))
   Text("Volume " + (volume * 100).toInt() + "%", color = Color(0xFFD8D9FA), fontSize = 12.sp)
   Slider(volume, { volume = it }, enabled = !LocalReadOnly.current, colors = SliderDefaults.colors(thumbColor = Color(0xFFA98BFF), activeTrackColor = Color(0xFF6D42FF)))
  }
  Row(Modifier.padding(17.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
   Health("Status"); Health("Channel"); Health("Audio")
  }
  Text("Kontrol radio masih simulasi UI, belum mengendalikan proses radio asli.", color = MUTED, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 20.dp))
 }
}

@Composable fun Profile(user: String, role: String, openConnection: () -> Unit, logout: () -> Unit) {
 LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
  item { Header("Profil", "Akun dan preferensi Control Center") }
  item {
   Column(Modifier.padding(horizontal = 17.dp).fillMaxWidth().clip(RoundedCornerShape(25.dp))
    .background(Brush.linearGradient(listOf(Color(0xFF22245A), Color(0xFF12142F))))
    .border(1.dp, Color(0xFF30346B), RoundedCornerShape(25.dp)).padding(21.dp),
    horizontalAlignment = Alignment.CenterHorizontally) {
    Box(Modifier.size(90.dp).clip(CircleShape).background(Color(0xFF25285E)), contentAlignment = Alignment.Center) {
     Icon(Icons.Default.Person, null, tint = Color(0xFFD6D8FF), modifier = Modifier.size(51.dp))
    }
    Spacer(Modifier.height(12.dp))
    Text(if (user == "demo") "Owner KOTA KITA" else user, fontSize = 21.sp, fontWeight = FontWeight.Bold)
    Text("@" + user + "  •  " + role, color = MUTED, fontSize = 11.sp)
    Spacer(Modifier.height(15.dp))
    Pill(if (role == "Setup") "SETUP ACCESS" else "OWNER", true)
   }
  }
  item { Section("Akun", "Informasi dan pengaturan aplikasi") }
  item {
   Column(Modifier.padding(horizontal = 17.dp).clip(RoundedCornerShape(21.dp)).background(CARD).padding(horizontal = 15.dp)) {
    ProfileRow(Icons.Default.Badge, "Informasi Akun", "Identitas pengguna")
    HorizontalDivider(color = Color(0xFF292D60))
    ProfileRow(Icons.Default.Security, "Keamanan", "Pengaturan keamanan akun")
    HorizontalDivider(color = Color(0xFF292D60))
    ProfileRow(Icons.Default.Palette, "Preferensi Tampilan", "Tema aplikasi")
    HorizontalDivider(color = Color(0xFF292D60))
    ProfileRow(Icons.Default.Info, "Tentang Aplikasi", "KOTA KITA Control Center")
    if (role == "Setup") {
     HorizontalDivider(color = Color(0xFF292D60))
     Row(Modifier.fillMaxWidth().clickable(onClick = openConnection).padding(vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Default.Settings, null, tint = CYAN); Spacer(Modifier.width(12.dp)); Text("Pengaturan Koneksi", Modifier.weight(1f)); Icon(Icons.Default.ChevronRight, null, tint = MUTED)
     }
    }
   }
  }
  item {
   OutlinedButton(onClick = logout, modifier = Modifier.padding(17.dp).fillMaxWidth().height(50.dp),
    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF8EA3))) {
    Icon(Icons.Default.Logout, null); Spacer(Modifier.width(8.dp)); Text("Keluar")
   }
  }
 }
}
@Composable private fun ProfileRow(icon: ImageVector, title: String, subtitle: String) {
 Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
  Icon(icon, null, tint = Color(0xFFA9ADEA), modifier = Modifier.size(23.dp))
  Spacer(Modifier.width(12.dp))
  Column(Modifier.weight(1f)) { Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold); Text(subtitle, color = MUTED, fontSize = 10.sp) }
  Icon(Icons.Default.ChevronRight, null, tint = MUTED)
 }
}

@Composable fun ConnectionSettings(url: String, onUrlChange: (String) -> Unit, back: () -> Unit) {
 var draft by remember(url) { mutableStateOf(url) }
 Column(Modifier.fillMaxSize()) {
  Header("Pengaturan", "Koneksi aplikasi")
  Column(Modifier.padding(17.dp).fillMaxWidth().background(CARD, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
   Text("Alamat Backend / API", fontWeight = FontWeight.SemiBold)
   OutlinedTextField(draft, { draft = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("https://api.domain.com") })
   Text("Pengaturan ini disimpan di perangkat. Koneksi belum aktif sampai backend tersedia.", color = MUTED, fontSize = 11.sp)
   Button(onClick = { onUrlChange(draft.trim()); back() }, modifier = Modifier.fillMaxWidth()) { Text("Simpan Koneksi") }
   TextButton2("Kembali") { back() }
  }
 }
}

@Composable fun Nav(current: String, choose: (String) -> Unit) {
 val items = listOf("Home" to Icons.Default.Home, "Log" to Icons.Default.ReceiptLong, "Pengaturan" to Icons.Default.Tune, "Profil" to Icons.Default.Person)
 Row(
  Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp)
   .clip(RoundedCornerShape(30.dp))
   .background(Brush.verticalGradient(listOf(Color(0xFF171A3A), Color(0xFF0D0F26))))
   .border(1.dp, Color(0xFF2B2E5C), RoundedCornerShape(30.dp))
   .navigationBarsPadding().padding(horizontal = 5.dp, vertical = 7.dp),
  verticalAlignment = Alignment.CenterVertically
 ) {
  items.take(2).forEach { (name, icon) -> NavItem(name, icon, current == name) { choose(name) } }
  Box(Modifier.weight(1f).height(58.dp).clickable { choose("Home") }, contentAlignment = Alignment.Center) {
   Box(Modifier.size(58.dp).clip(CircleShape).background(Color(0xFF181A44)).border(2.dp, Color(0xFF8B3DFF), CircleShape), contentAlignment = Alignment.Center) {
    BrandLogo(Modifier.size(48.dp))
   }
  }
  items.drop(2).forEach { (name, icon) -> NavItem(name, icon, current == name) { choose(name) } }
 }

@Composable private fun RowScope.NavItem(name: String, icon: ImageVector, active: Boolean, click: () -> Unit) {
 Column(Modifier.weight(1f).clickable(onClick = click).padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
  Icon(icon, null, tint = if (active) Color(0xFFD46CFF) else Color(0xFF8F95D2), modifier = Modifier.size(23.dp))
  Spacer(Modifier.height(4.dp))
  Text(name, color = if (active) Color(0xFFD46CFF) else Color(0xFFA4A8DA), fontSize = 9.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
  if (active) Spacer(Modifier.height(2.dp))
 } 
}

name: String, icon: ImageVector, active: Boolean, click: () -> Unit) {
 Column(Modifier.weight(1f).clickable(onClick = click).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
  Icon(icon, null, tint = if (active) CYAN else MUTED, modifier = Modifier.size(21.dp))
  Spacer(Modifier.height(3.dp))
  Text(name, color = if (active) CYAN else MUTED, fontSize = 9.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
 }
}
