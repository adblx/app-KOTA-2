package id.kotakita.app2

import android.os.Bundle
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BG = Color(0xFF090D18)
private val CARD = Color(0xFF151F32)
private val CARD2 = Color(0xFF202D45)
private val CYAN = Color(0xFF42DDF4)
private val PURPLE = Color(0xFF8C78FF)
private val MUTED = Color(0xFF94A2BA)
private val GREEN = Color(0xFF45D9A0)
private val bots = listOf("Pak Camat", "Pak Polisi", "AI Manager", "AI Marketing", "Kota FM")

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  setContent { App() }
 }
}

@Composable
fun App() {
 var page by remember { mutableStateOf("Login") }
 var user by remember { mutableStateOf("admin") }
 var pass by remember { mutableStateOf("") }
 var bot by remember { mutableStateOf(bots[0]) }
 var category by remember { mutableStateOf("Pesan Bot") }
 var picker by remember { mutableStateOf("") }
 MaterialTheme(colorScheme = darkColorScheme(primary = CYAN, background = BG, surface = CARD)) {
  Surface(modifier = Modifier.fillMaxSize(), color = BG, contentColor = Color.White) {
  Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF15213A), BG, Color(0xFF080B12))))) {
   if (page == "Login") Login(user, { user = it }, pass, { pass = it }) { page = "Home" }
   else Column(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f).fillMaxWidth()) {
     when (page) {
      "Home" -> Home(bot) { page = it }
      "Pengaturan" -> Settings(bot, { picker = "bot" }, category, { picker = "category" })
      "Log" -> Logs()
      "Radio" -> RadioPage()
      else -> Profile(user) { page = "Login" }
     }
    }
    Nav(page) { page = it }
   }
   if (picker.isNotEmpty()) {
    val choices = if (picker == "bot") bots else when (bot) {
     "Pak Camat" -> listOf("Pesan Bot", "Temp Voice", "Channel", "Fitur", "Tampilan")
     "Pak Polisi" -> listOf("Pesan Bot", "Moderasi", "Channel", "Fitur", "Tampilan")
     "Kota FM" -> listOf("Kontrol Radio", "Channel", "Tampilan")
     else -> listOf("Pesan Bot", "Channel", "Fitur", "Tampilan", "Perilaku Bot")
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
fun Login(user: String, setUser: (String) -> Unit, pass: String, setPass: (String) -> Unit, enter: () -> Unit) {
 Column(Modifier.fillMaxSize().padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
  BrandLogo(Modifier.size(190.dp))
  Spacer(Modifier.height(20.dp))
  Text("KOTA KITA", fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
  Text("CONTROL CENTER", color = CYAN, fontSize = 11.sp, letterSpacing = 4.sp)
  Spacer(Modifier.height(38.dp))
  Card(colors = CardDefaults.cardColors(containerColor = CARD), shape = RoundedCornerShape(25.dp)) {
   Column(Modifier.padding(21.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Text("Selamat Datang", fontSize = 23.sp, fontWeight = FontWeight.Bold)
    Text("Masuk untuk mengelola ekosistem bot KOTA KITA.", color = MUTED, fontSize = 12.sp)
    OutlinedTextField(user, setUser, label = { Text("Username") }, leadingIcon = { Icon(Icons.Default.Person, null) }, singleLine = true)
    OutlinedTextField(pass, setPass, label = { Text("Password") }, leadingIcon = { Icon(Icons.Default.Lock, null) }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
    Button(onClick = enter, modifier = Modifier.fillMaxWidth().height(51.dp), shape = RoundedCornerShape(14.dp)) { Text("MASUK", fontWeight = FontWeight.Bold); Spacer(Modifier.width(8.dp)); Icon(Icons.Default.ArrowForward, null) }
    Text("Secure access • KOTA KITA ecosystem", color = MUTED, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
   }
  }
 }
}

@Composable fun Header(title: String, sub: String) {
 Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 17.dp)) {
  Text("KOTA KITA  /  CONTROL CENTER", color = CYAN, fontSize = 10.sp, letterSpacing = 1.3.sp)
  Spacer(Modifier.height(7.dp)); Text(title, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
  Text(sub, color = MUTED, fontSize = 12.sp)
 }
}
@Composable fun Section(title: String, sub: String) {
 Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 21.dp, bottom = 10.dp)) {
  Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold); Text(sub, color = MUTED, fontSize = 11.sp)
 }
}
@Composable fun RowScope.Metric(value: String, label: String, icon: ImageVector, tint: Color = CYAN) {
 Column(Modifier.weight(1f).background(BG.copy(alpha = .55f), RoundedCornerShape(14.dp)).padding(10.dp)) {
  Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp)); Spacer(Modifier.height(7.dp))
  Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold); Text(label, color = MUTED, fontSize = 9.sp)
 }
}
@Composable fun Pill(label: String, good: Boolean) {
 val tint = if (good) GREEN else Color(0xFFFFB45C)
 Text(label, color = tint, fontSize = 9.sp, fontWeight = FontWeight.Bold,
  modifier = Modifier.background(tint.copy(alpha = .13f), CircleShape).padding(horizontal = 9.dp, vertical = 6.dp))
}
@Composable fun BotRow(name: String, online: Boolean, selected: Boolean = false) {
 Row(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(14.dp)).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
  Box(Modifier.size(38.dp).background(CARD2, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.SmartToy, null, tint = if (online) CYAN else MUTED) }
  Spacer(Modifier.width(11.dp))
  Column(Modifier.weight(1f)) { Text(name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp); Text(if (selected) "Bot dipilih" else "Discord service", color = MUTED, fontSize = 10.sp) }
  Pill(if (online) "ONLINE" else "OFFLINE", online)
 }
}
@Composable fun Home(selected: String, navigate: (String) -> Unit) {
 LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
  item { Header("Dashboard", "Pusat kendali seluruh bot KOTA KITA") }
  item {
   Card(Modifier.padding(horizontal = 17.dp).fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = CARD2), shape = RoundedCornerShape(22.dp)) {
    Column(Modifier.padding(16.dp)) {
     Row(verticalAlignment = Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) { Text("SYSTEM OVERVIEW", color = MUTED, fontSize = 10.sp, letterSpacing = 1.2.sp); Text("Semua sistem terpantau", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
      Icon(Icons.Default.Hub, null, tint = CYAN, modifier = Modifier.size(27.dp))
     }
     Spacer(Modifier.height(15.dp))
     Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Metric("5", "Total Bot", Icons.Default.SmartToy); Metric("4", "Online", Icons.Default.Wifi, GREEN); Metric("1", "Offline", Icons.Default.WifiOff, Color(0xFFFFB45C))
     }
    }
   }
  }
  item { Section("Bot Monitor", "Pantau kondisi seluruh bot") }
  item { Column(Modifier.padding(horizontal = 17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
   BotRow("Pak Camat", true, selected == "Pak Camat"); BotRow("Pak Polisi", true, selected == "Pak Polisi")
   BotRow("AI Manager", false, selected == "AI Manager"); BotRow("AI Marketing", true, selected == "AI Marketing"); BotRow("Kota FM", true, selected == "Kota FM")
  } }
  item { Section("Akses Cepat", "Jalan pintas fitur utama") }
  item { Column(Modifier.padding(horizontal = 17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
   Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Quick("Pengaturan Bot", Icons.Default.Tune, Modifier.weight(1f)) { navigate("Pengaturan") }; Quick("Log Aktivitas", Icons.Default.ReceiptLong, Modifier.weight(1f)) { navigate("Log") } }
   Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Quick("Kontrol Radio", Icons.Default.Radio, Modifier.weight(1f)) { navigate("Radio") }; Quick("Monitoring", Icons.Default.MonitorHeart, Modifier.weight(1f)) { navigate("Log") } }
  } }
  item { Section("Aktivitas Terbaru", "Contoh riwayat sistem") }
  item { Column(Modifier.padding(horizontal = 17.dp).background(CARD, RoundedCornerShape(15.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
   Activity("Bot berhasil terhubung", "Pak Camat • Baru saja", Icons.Default.CheckCircle, GREEN)
   Activity("Konfigurasi pesan diperbarui", "AI Marketing • 12 menit lalu", Icons.Default.Edit, CYAN)
   Activity("Radio siap diputar", "Kota FM • 25 menit lalu", Icons.Default.Radio, PURPLE)
  } }
  item { Section("System Health", "Kondisi layanan pendukung") }
  item { Row(Modifier.padding(horizontal = 17.dp).fillMaxWidth().background(CARD, RoundedCornerShape(15.dp)).padding(15.dp), horizontalArrangement = Arrangement.SpaceBetween) {
   Health("API"); Health("Backend"); Health("Database")
  } }
  item { Text("Data di layar ini masih ilustrasi / demo.", color = MUTED, fontSize = 10.sp, modifier = Modifier.padding(20.dp)) }
 }
}
@Composable fun Quick(title: String, icon: ImageVector, modifier: Modifier, click: () -> Unit) {
 Row(modifier.background(CARD, RoundedCornerShape(14.dp)).clickable(onClick = click).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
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
  Row(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(14.dp)).clickable(onClick = click).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
   Icon(icon, null, tint = CYAN); Spacer(Modifier.width(11.dp)); Text(value, Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Icon(Icons.Default.ExpandMore, null, tint = MUTED)
  }
 }
}
@Composable fun ToggleSetting(title: String, desc: String, initial: Boolean) {
 var checked by remember(title) { mutableStateOf(initial) }
 Row(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(14.dp)).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
  Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp); Text(desc, color = MUTED, fontSize = 10.sp) }
  Switch(checked, { checked = it })
 }
}
@Composable fun EditSetting(title: String, initial: String) {
 var value by remember(title) { mutableStateOf(initial) }
 Column(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(14.dp)).padding(13.dp)) {
  Text(title, fontWeight = FontWeight.SemiBold, fontSize = 12.sp); Spacer(Modifier.height(7.dp))
  OutlinedTextField(value, { value = it }, modifier = Modifier.fillMaxWidth())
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
   Button(onClick = {}, modifier = Modifier.fillMaxWidth().height(49.dp), shape = RoundedCornerShape(13.dp)) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("Simpan Perubahan") }
   Text("Prototype UI: perubahan belum dikirim ke server.", color = MUTED, fontSize = 10.sp)
  } }
 }
}
@Composable fun Logs() {
 LazyColumn { item { Header("Log Aktivitas", "Riwayat aktivitas seluruh bot") }; item {
  Column(Modifier.padding(horizontal = 17.dp).fillMaxWidth().background(CARD, RoundedCornerShape(16.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
   Activity("Pak Camat berhasil online", "Hari ini • 09:42", Icons.Default.CheckCircle, GREEN)
   Activity("Pesan welcome diperbarui", "Hari ini • 09:20", Icons.Default.Edit, CYAN)
   Activity("Kota FM mulai streaming", "Hari ini • 08:55", Icons.Default.Radio, PURPLE)
   Activity("AI Manager kehilangan koneksi", "Hari ini • 08:31", Icons.Default.Warning, Color(0xFFFFB45C))
   Activity("Pak Polisi berhasil online", "Hari ini • 08:10", Icons.Default.CheckCircle, GREEN)
  }
 } }
}
@Composable fun RadioPage() {
 Column(Modifier.fillMaxSize()) {
  Header("Kontrol Radio", "Kelola layanan streaming Kota FM")
  Card(Modifier.padding(horizontal = 17.dp).fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = CARD), shape = RoundedCornerShape(22.dp)) {
   Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Box(Modifier.size(86.dp).background(Brush.linearGradient(listOf(CYAN, PURPLE)), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.Radio, null, tint = Color.White, modifier = Modifier.size(45.dp)) }
    Spacer(Modifier.height(14.dp)); Text("KOTA FM", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
    Text("Now Playing • Demo Stream", color = MUTED, fontSize = 11.sp)
    var volume by remember { mutableFloatStateOf(.5f) }
    Spacer(Modifier.height(20.dp)); Text("Volume " + (volume * 100).toInt() + "%", color = CYAN)
    Slider(volume, { volume = it })
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
     FilledTonalIconButton(onClick = {}) { Icon(Icons.Default.Stop, null) }
     FilledIconButton(onClick = {}, modifier = Modifier.size(60.dp)) { Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(32.dp)) }
     FilledTonalIconButton(onClick = {}) { Icon(Icons.Default.Refresh, null) }
    }
    Spacer(Modifier.height(10.dp)); Pill("DEMO MODE", true)
   }
  }
  Text("Kontrol radio masih simulasi UI, belum mengendalikan proses radio asli.", color = MUTED, fontSize = 11.sp, modifier = Modifier.padding(22.dp))
 }
}
@Composable fun Profile(user: String, logout: () -> Unit) {
 Column(Modifier.fillMaxSize()) {
  Header("Profil", "Akun dan preferensi Control Center")
  Column(Modifier.padding(horizontal = 17.dp).fillMaxWidth().background(CARD, RoundedCornerShape(19.dp)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
   Box(Modifier.size(74.dp).background(Brush.linearGradient(listOf(PURPLE, CYAN)), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.Person, null, tint = Color.White, modifier = Modifier.size(40.dp)) }
   Spacer(Modifier.height(12.dp)); Text(user, fontSize = 20.sp, fontWeight = FontWeight.Bold); Text("Administrator • KOTA KITA", color = MUTED, fontSize = 11.sp)
  }
  listOf("Informasi Akun", "Keamanan", "Preferensi Tampilan", "Tentang Aplikasi").forEach {
   Row(Modifier.padding(horizontal = 17.dp, vertical = 5.dp).fillMaxWidth().background(CARD, RoundedCornerShape(13.dp)).padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Text(it, Modifier.weight(1f)); Icon(Icons.Default.ChevronRight, null, tint = MUTED) }
  }
  OutlinedButton(onClick = logout, modifier = Modifier.padding(17.dp).fillMaxWidth()) { Icon(Icons.Default.Logout, null); Spacer(Modifier.width(8.dp)); Text("Keluar") }
 }
}
@Composable fun Nav(current: String, choose: (String) -> Unit) {
 val items = listOf("Home" to Icons.Default.Home, "Log" to Icons.Default.ReceiptLong, "Radio" to Icons.Default.Radio, "Pengaturan" to Icons.Default.Tune, "Profil" to Icons.Default.Person)
 Row(Modifier.fillMaxWidth().background(Color(0xFF111A2B)).navigationBarsPadding().padding(top = 9.dp, bottom = 7.dp), horizontalArrangement = Arrangement.SpaceAround) {
  items.forEach { (name, icon) ->
   val active = current == name
   Column(Modifier.weight(1f).clickable { choose(name) }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Icon(icon, null, tint = if (active) CYAN else MUTED, modifier = Modifier.size(21.dp))
    Spacer(Modifier.height(3.dp)); Text(name, color = if (active) CYAN else MUTED, fontSize = 9.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
   }
  }
 }
}
