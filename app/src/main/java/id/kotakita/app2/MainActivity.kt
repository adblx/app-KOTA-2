package id.kotakita.app2

import android.os.Bundle
import android.graphics.BitmapFactory
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BG = Color(0xFF080A1D)
private val CARD = Color(0xFF191C3D)
private val CARD2 = Color(0xFF262A55)
private val CYAN = Color(0xFF42DDF4)
private val PURPLE = Color(0xFF8C78FF)
private val MUTED = Color(0xFF94A2BA)
private val GREEN = Color(0xFF45D9A0)
private const val SETUP_PIN = "2709"
private val bots = listOf("Pak Camat", "Pak Polisi", "AI Manager", "AI Marketing", "KOTA FM", "KOTA KITA Monitor")
private val LocalReadOnly = compositionLocalOf { false }

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  setContent { App() }
 }
}

private fun formatDashboardUptime(totalSeconds: Long): String {
 val days = totalSeconds / 86400
 val hours = (totalSeconds % 86400) / 3600
 val minutes = (totalSeconds % 3600) / 60
 return when {
  days > 0 -> days.toString() + " hari " + hours + " jam"
  hours > 0 -> hours.toString() + " jam " + minutes + " menit"
  else -> minutes.toString() + " menit"
 }
}

data class DashboardBot(val id: String, val name: String, val status: String, val icon: String?)
data class DashboardApproval(val id: String, val title: String, val info: String)
data class DashboardMessage(val title: String, val detail: String, val level: String, val source: String, val category: String = "sistem")

class DashboardBridge(private val webView: WebView, private val navigateAction: (String) -> Unit, private val selectBotAction: (Int) -> Unit, private val userName: String, private val profileRole: String, private val profilePhotoBase64: String, private val accountId: String, private val createdAt: String, private val username: String, private val dashboardBotStatuses: () -> List<String>, private val dashboardBotItems: () -> List<DashboardBot>, private val dashboardMessages: () -> List<DashboardMessage>, private val dashboardUptimeValue: () -> String, private val dashboardErrorValue: () -> String, private val logoutAction: () -> Unit, private val messagesLoadedValue: () -> Boolean, private val reloadAction: () -> Unit, private val approvals: () -> List<DashboardApproval>?) {
 @JavascriptInterface fun notificationsLoaded(): Boolean = messagesLoadedValue()
 @JavascriptInterface fun refreshData() { webView.post { reloadAction() } }
 @JavascriptInterface fun navigate(destination: String) { webView.post { navigateAction(destination) } }
 @JavascriptInterface fun selectBot(index: Int) { webView.post { selectBotAction(index) } }
 @JavascriptInterface fun profileUser(): String = userName.ifBlank { "Pengguna" }
 @JavascriptInterface fun profileUsername(): String = username.trim().removePrefix("@").ifBlank { "pengguna" }
 @JavascriptInterface fun systemStatus(): String = webView.context.getSharedPreferences("kota_kita_app", android.content.Context.MODE_PRIVATE).getString("test_status", "Belum diperiksa") ?: "Belum diperiksa"
 @JavascriptInterface fun systemUpdatedAt(): String {
  val value = webView.context.getSharedPreferences("kota_kita_app", android.content.Context.MODE_PRIVATE).getString("test_updated_at", "") ?: ""
  if (value.isBlank()) return "Belum ada hasil tes"
  val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
  if (value.matches(Regex("\\d{2}-\\d{2}"))) return value + "-" + year
  if (value.matches(Regex("\\d{2}-\\d{2} \\d{2}:\\d{2}"))) return value.substring(0, 5) + "-" + year
  return value
 }
 // -1 berarti akun ini tidak melihat approval atau datanya belum ada.
 @JavascriptInterface fun approvalCount(): Int = approvals()?.size ?: -1
 @JavascriptInterface fun approvalId(index: Int): String = approvals()?.getOrNull(index)?.id.orEmpty()
 @JavascriptInterface fun approvalTitle(index: Int): String = approvals()?.getOrNull(index)?.title.orEmpty()
 @JavascriptInterface fun approvalInfo(index: Int): String = approvals()?.getOrNull(index)?.info.orEmpty()
 @JavascriptInterface fun botCount(): Int = dashboardBotItems().size
 @JavascriptInterface fun botName(index: Int): String = dashboardBotItems().getOrNull(index)?.name.orEmpty()
 @JavascriptInterface fun botId(index: Int): String = dashboardBotItems().getOrNull(index)?.id.orEmpty()
 @JavascriptInterface fun botIcon(index: Int): String = dashboardBotItems().getOrNull(index)?.icon.orEmpty()
 @JavascriptInterface fun botStatus(index: Int): String = dashboardBotItems().getOrNull(index)?.status ?: "unknown"
 @JavascriptInterface fun botStatusCount(status: String): Int {
  val values = dashboardBotItems().map { it.status }
  return when (status.lowercase()) {
   "all" -> values.size
   "online" -> values.count { it.equals("online", true) }
   "offline" -> values.count { it.equals("offline", true) }
   else -> 0
  }
 }
 @JavascriptInterface fun notificationCount(): Int = dashboardMessages().size
 @JavascriptInterface fun notificationTitle(index: Int): String = dashboardMessages().getOrNull(index)?.title.orEmpty()
 @JavascriptInterface fun notificationDetail(index: Int): String = dashboardMessages().getOrNull(index)?.detail?.let { formatServerTimestamp(it) }.orEmpty()
 @JavascriptInterface fun notificationLevel(index: Int): String = dashboardMessages().getOrNull(index)?.level.orEmpty()
 @JavascriptInterface fun notificationSource(index: Int): String = dashboardMessages().getOrNull(index)?.source.orEmpty()
 @JavascriptInterface fun notificationCategory(index: Int): String = dashboardMessages().getOrNull(index)?.category.orEmpty()
 @JavascriptInterface fun dashboardError(): String = dashboardErrorValue()
 @JavascriptInterface fun dashboardUptime(): String = dashboardUptimeValue()
 @JavascriptInterface fun profileRole(): String = profileRole.ifBlank { "Pengguna" }
 @JavascriptInterface fun profilePhoto(): String = profilePhotoBase64
 @JavascriptInterface fun profileId(): String = accountId
 @JavascriptInterface fun profileCreatedAt(): String = if (createdAt.isBlank()) "" else formatServerTimestamp(createdAt, "yyyy-MM-dd")
 @JavascriptInterface fun logout() { webView.post { logoutAction() } }
}

@Composable
fun DashboardWebView(startPage: String = "home", userName: String = "", profileRole: String = "", profilePhotoBase64: String = "", accountId: String = "", createdAt: String = "", profileUsername: String = "", dashboardBotStatuses: List<String> = emptyList(), dashboardBots: List<DashboardBot> = emptyList(), dashboardMessages: List<DashboardMessage> = emptyList(), dashboardError: String = "", dashboardUptime: String = "—", navigate: (String) -> Unit, selectBot: (Int) -> Unit, logout: () -> Unit = {}, messagesLoaded: Boolean = false, reload: () -> Unit = {}, approvals: List<DashboardApproval>? = null) {
 // The WebView bridge survives recompositions, so expose the latest values through state providers.
 val latestBotStatuses = androidx.compose.runtime.rememberUpdatedState(dashboardBotStatuses)
 val latestBots = androidx.compose.runtime.rememberUpdatedState(dashboardBots)
 val latestMessages = androidx.compose.runtime.rememberUpdatedState(dashboardMessages)
 val latestDashboardError = androidx.compose.runtime.rememberUpdatedState(dashboardError)
 val latestUptime = androidx.compose.runtime.rememberUpdatedState(dashboardUptime)
 val latestLoaded = androidx.compose.runtime.rememberUpdatedState(messagesLoaded)
 val latestReload = androidx.compose.runtime.rememberUpdatedState(reload)
 val latestApprovals = androidx.compose.runtime.rememberUpdatedState(approvals)
 AndroidView(modifier = Modifier.fillMaxSize(), factory = { context ->
  WebView(context).apply {
   setBackgroundColor(android.graphics.Color.rgb(8, 10, 29))
   settings.javaScriptEnabled = true
   settings.domStorageEnabled = true
   settings.allowFileAccess = true
   settings.allowContentAccess = false
   isVerticalScrollBarEnabled = false
   isHorizontalScrollBarEnabled = false
   webViewClient = object : WebViewClient() {
    override fun onPageFinished(view: WebView, url: String) {
     super.onPageFinished(view, url)
     view.evaluateJavascript("window.refreshDashboardData && window.refreshDashboardData()", null)
    }
   }
   addJavascriptInterface(DashboardBridge(this, navigate, selectBot, userName, profileRole, profilePhotoBase64, accountId, createdAt, profileUsername, { latestBotStatuses.value }, { latestBots.value }, { latestMessages.value }, { latestUptime.value }, { latestDashboardError.value }, logout, { latestLoaded.value }, { latestReload.value() }, { latestApprovals.value }), "KotaNative")
   loadUrl("file:///android_asset/dashboard/index.html?s=$startPage")
  }
 }, update = { webView ->
  // Nilai harus dibaca di sini; tanpa itu Compose tidak menjalankan ulang blok ini saat data masuk.
  val stamp = listOf(dashboardBots, dashboardMessages, dashboardError, dashboardUptime, messagesLoaded, approvals).hashCode()
  if (webView.tag != stamp) {
   webView.tag = stamp
   webView.evaluateJavascript("window.refreshDashboardData && window.refreshDashboardData()", null)
  }
 })
}

@Composable
fun App() {
 var page by remember { mutableStateOf("Login") }
 var user by remember { mutableStateOf("") }
 var pass by remember { mutableStateOf("") }
 var bot by remember { mutableStateOf("") }
  var availableBots by remember { mutableStateOf(emptyList<String>()) }
 var category by remember { mutableStateOf("Pesan Bot") }
 var picker by remember { mutableStateOf("") }
 var role by remember { mutableStateOf("") }
 var connectionUrl by remember { mutableStateOf("") }
 var apiToken by remember { mutableStateOf("") }
 var setupToken by remember { mutableStateOf("") }
 val context = LocalContext.current
 var localDiagnostics by remember { mutableStateOf("") }
 var profilePhotoBase64 by remember { mutableStateOf("") }
 var accountId by remember { mutableStateOf("") }
 var createdAt by remember { mutableStateOf("") }
 var displayName by remember { mutableStateOf("") }
 var dashboardBotStatuses by remember { mutableStateOf(emptyList<String>()) }
 var dashboardBots by remember { mutableStateOf(emptyList<DashboardBot>()) }
 var dashboardMessages by remember { mutableStateOf(emptyList<DashboardMessage>()) }
 var dashboardError by remember { mutableStateOf("") }
 var dashboardUptime by remember { mutableStateOf("—") }
 var messagesLoaded by remember { mutableStateOf(false) }
 var dashboardApprovals by remember { mutableStateOf<List<DashboardApproval>?>(null) }
 var approvalId by remember { mutableStateOf("") }
 var reloadKey by remember { mutableIntStateOf(0) }
 val prefs = remember { context.getSharedPreferences("kota_kita_app", android.content.Context.MODE_PRIVATE) }
 LaunchedEffect(Unit) {
  connectionUrl = prefs.getString("connection_url", "") ?: ""
  localDiagnostics = prefs.getString("diagnostic_logs", "") ?: ""
 }
 LaunchedEffect(page, connectionUrl, apiToken, role, reloadKey) {
  if (role == "Demo" || connectionUrl.isBlank() || apiToken.isBlank()) {
   messagesLoaded = false
   dashboardBotStatuses = emptyList()
   dashboardBots = emptyList()
   dashboardMessages = emptyList()
   dashboardApprovals = null
   dashboardError = if (role == "Demo") "Mode Demo tidak mengambil data server." else ""
   dashboardUptime = "—"
   return@LaunchedEffect
  }
  if (page !in listOf("Home", "Log", "Profil")) return@LaunchedEffect
  while (true) {
   try {
    val response = ControlCenterApi.botStatus(connectionUrl, apiToken)
    val array = response.optJSONArray("bots") ?: org.json.JSONArray()
    dashboardBots = (0 until array.length()).mapNotNull { index ->
     val item = array.optJSONObject(index) ?: return@mapNotNull null
     DashboardBot(item.optString("id"), item.optString("name"), item.optString("status", "offline").lowercase(), item.optString("icon").takeIf { it.isNotBlank() && it != "null" })
    }
    dashboardBotStatuses = dashboardBots.map { it.status }
     availableBots = dashboardBots.map { it.name }.filter { it.isNotBlank() }
     if (availableBots.isNotEmpty() && bot !in availableBots) bot = availableBots.first()
    val seconds = response.optLong("uptime_seconds", -1L)
    dashboardUptime = if (seconds < 0) "—" else formatDashboardUptime(seconds)
    dashboardError = if (dashboardBots.isEmpty()) "Backend belum mengirim metadata bot." else ""
   } catch (e: Exception) {
    dashboardError = e.message ?: "Data overview tidak dapat dimuat."
    dashboardBots = emptyList()
    dashboardBotStatuses = emptyList()
    dashboardUptime = "—"
   }
   if (role == "Owner" || role == "Developer") runCatching {
    val array = ControlCenterApi.request(connectionUrl, "/api/v1/approvals", token = apiToken).getJSONArray("approvals")
    dashboardApprovals = (0 until array.length()).map { index ->
     val item = array.getJSONObject(index)
     DashboardApproval(item.getString("id"), item.optString("title"), item.optString("worker"))
    }
   }.onFailure { dashboardApprovals = null } else dashboardApprovals = null
   runCatching {
    val response = ControlCenterApi.notifications(connectionUrl, apiToken)
    val array = response.optJSONArray("notifications") ?: org.json.JSONArray()
    dashboardMessages = (0 until array.length()).mapNotNull { index ->
     val item = array.optJSONObject(index) ?: return@mapNotNull null
     DashboardMessage(item.optString("message", item.optString("operation", "Aktivitas server")), item.optString("created_at", "Waktu tidak tersedia"), item.optString("level", "info"), item.optString("source", "server"), item.optString("category", "sistem"))
    }
    messagesLoaded = true
   }
   kotlinx.coroutines.delay(15000)
  }
 }
 MaterialTheme(colorScheme = darkColorScheme(primary = CYAN, background = BG, surface = CARD)) {
  Surface(modifier = Modifier.fillMaxSize(), color = BG, contentColor = Color.White) {
  Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF15213A), BG, Color(0xFF080B12))))) {
   if (page == "Login") Login(user, { user = it }, pass, { pass = it },
    onLogin = { enteredUser, enteredPass ->
     when {
      enteredUser == "demo" && enteredPass == "kota123" -> { role = "Demo"; user = "demo"; displayName = "demo"; profilePhotoBase64 = ""; apiToken = ""; availableBots = bots; bot = bots.firstOrNull().orEmpty(); pass = ""; page = "Home"; null }
      enteredUser == "setup" && enteredPass == SETUP_PIN -> {
       val setupAuth = if (connectionUrl.isNotBlank()) runCatching { ControlCenterApi.setupSession(connectionUrl, enteredPass) } else null
       setupToken = setupAuth?.getOrNull()?.optString("token").orEmpty()
       setupAuth?.exceptionOrNull()?.let { error ->
        val entry = "${java.time.LocalDateTime.now()} • ERROR • SETUP_AUTH_FAILED • ${error.message ?: "Verifikasi Setup gagal."}"
        localDiagnostics = (localDiagnostics.lines() + entry).filter { it.isNotBlank() }.takeLast(100).joinToString("\n")
        prefs.edit().putString("diagnostic_logs", localDiagnostics).apply()
       }
       role = "Setup"; user = "setup"; displayName = "setup"; apiToken = ""; pass = ""; page = "Setup"; null
      }
      connectionUrl.isBlank() -> "Backend belum diatur. Masuk ke Setup lalu atur Sambungan Aplikasi."
      else -> try {
       val response = ControlCenterApi.login(connectionUrl, enteredUser, enteredPass)
       val account = response.getJSONObject("account")
       apiToken = response.getString("token")
       role = account.getString("role")
       user = account.getString("username")
       displayName = account.optString("display_name").ifBlank { user }
       profilePhotoBase64 = account.optString("profile_photo")
       accountId = account.optString("user_id")
       createdAt = account.optString("created_at")
       pass = ""
       page = "Home"
       null
      } catch (e: Exception) { e.message ?: "Tidak dapat terhubung ke backend." }
     }
    })
   else Column(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f).fillMaxWidth()) {
     CompositionLocalProvider(LocalReadOnly provides (role == "Setup" && page !in listOf("Setup", "Koneksi", "UserManagement"))) {
      when (page) {
       "Home" -> DashboardWebView(approvals = dashboardApprovals, dashboardBots = dashboardBots, dashboardMessages = dashboardMessages, dashboardError = dashboardError, dashboardUptime = dashboardUptime, messagesLoaded = messagesLoaded, reload = { reloadKey++ }, navigate = { destination -> page = if (destination.startsWith("approval:")) { approvalId = destination.removePrefix("approval:"); "Approval" } else when (destination) { "set" -> "Pengaturan"; "log" -> if (role == "Owner" || role == "Developer") "Diagnostics" else "Log"; "profile" -> "Profil"; "users" -> "UserManagement"; "api" -> "Koneksi"; "monitor" -> "BotMonitor"; "notif" -> "Home"; "test" -> "DemoTest"; "create" -> "DemoCreateAccount"; "home" -> "Home"; else -> page } }, selectBot = { index -> availableBots.getOrNull(index)?.let { bot = it; page = "BotMonitor" } })
       "Approval" -> ApprovalScreen(connectionUrl, apiToken, approvalId) { page = "Home" }
       "Pengaturan" -> BotSettingsPage(connectionUrl, apiToken, role == "Owner" || role == "Developer") { page = "Home" }
        "BotMonitor" -> BotMonitorScreen(connectionUrl, if (role == "Setup") setupToken else apiToken, role == "Demo") { page = if (role == "Setup") "Setup" else "Home" }
       "BotSettings" -> Settings(bot, { picker = "bot" }, category, { picker = "category" })
       "Log" -> if (role == "Owner" || role == "Developer") DiagnosticsScreen(connectionUrl, apiToken, localDiagnostics) { page = "Home" } else DashboardWebView(startPage = "log", dashboardBots = dashboardBots, dashboardMessages = dashboardMessages, dashboardError = dashboardError, dashboardUptime = dashboardUptime, messagesLoaded = messagesLoaded, reload = { reloadKey++ }, navigate = { destination -> page = when (destination) { "set" -> "Pengaturan"; "profile" -> "Profil"; "users" -> "UserManagement"; "home" -> "Home"; else -> page } }, selectBot = { index -> availableBots.getOrNull(index)?.let { bot = it; page = "BotMonitor" } })
       "Diagnostics" -> DiagnosticsScreen(connectionUrl, if (role == "Setup") setupToken else apiToken, localDiagnostics) { page = if (role == "Setup") "Setup" else "Home" }
       "Profil" -> DashboardWebView(startPage = "profile", userName = displayName.ifBlank { user }, profileRole = role, profilePhotoBase64 = profilePhotoBase64, accountId = accountId, createdAt = createdAt, profileUsername = user, dashboardBots = dashboardBots, dashboardMessages = dashboardMessages, dashboardError = dashboardError, dashboardUptime = dashboardUptime, messagesLoaded = messagesLoaded, reload = { reloadKey++ }, navigate = { destination -> page = when (destination) { "set" -> "Pengaturan"; "log" -> if (role == "Owner" || role == "Developer") "Diagnostics" else "Log"; "home" -> "Home"; "profile" -> "Profil"; "notif" -> "Notifikasi"; "users" -> if (role == "Owner") "UserManagement" else "Profil"; "api" -> if (role == "Demo") "Koneksi" else "Profil"; "test" -> if (role == "Demo" || role == "Owner") "DemoTest" else "Profil"; "create" -> if (role == "Demo") "DemoCreateAccount" else "Profil"; "account" -> "AccountSettings"; else -> page } }, selectBot = { index -> availableBots.getOrNull(index)?.let { bot = it; page = "BotMonitor" } }, logout = { page = "Login"; role = ""; user = ""; pass = ""; apiToken = ""; setupToken = ""; profilePhotoBase64 = ""; accountId = ""; createdAt = "" })
       "Notifikasi" -> Notifications(connectionUrl, apiToken, role == "Demo", onCleared = { dashboardMessages = emptyList() }) { page = "Profil" }
       "Radio" -> RadioPage()
       "Setup" -> SetupHome(openConnection = { page = "Koneksi" }, openAccounts = { page = "UserManagement" }, openDiagnostics = { page = "Diagnostics" }, openMonitor = { page = "BotMonitor" }, logout = { page = "Login"; role = ""; user = ""; pass = ""; setupToken = "" })
       "UserManagement" -> if (role == "Demo") DemoCreateAccountScreen { page = "Profil" } else UserManagementScreen(connectionUrl, apiToken, role == "Setup", SETUP_PIN) { page = if (role == "Setup") "Setup" else "Profil" }
       "DemoTest" -> SystemTestScreen(connectionUrl, apiToken, role == "Demo", bots) { page = "Profil" }
       "DemoCreateAccount" -> DemoCreateAccountScreen { page = "Profil" }
       "AccountSettings" -> AccountSettingsScreen(
        baseUrl = connectionUrl, token = apiToken, username = user,
        displayName = displayName.ifBlank { user }, currentPhotoBase64 = profilePhotoBase64,
        demoMode = role == "Demo",
        onSaved = { updatedDisplayName, updatedPhoto -> displayName = updatedDisplayName; profilePhotoBase64 = updatedPhoto },
        onBack = { page = "Profil" }
       )
       "Koneksi" -> ConnectionSettings(connectionUrl, { connectionUrl = it; prefs.edit().putString("connection_url", it).apply() }, { page = if (role == "Setup") "Setup" else "Profil" }, setupPin = if (role == "Setup") SETUP_PIN else "", onSetupToken = { setupToken = it }, demoMode = role == "Demo") { code, message ->
        val entry = "${java.time.LocalDateTime.now()} • ERROR • $code • $message"
        localDiagnostics = (localDiagnostics.lines() + entry).filter { it.isNotBlank() }.takeLast(100).joinToString("\n")
        prefs.edit().putString("diagnostic_logs", localDiagnostics).apply()
        val authToken = if (role == "Setup") setupToken else apiToken
        if (authToken.isNotBlank()) kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
         runCatching { ControlCenterApi.reportDiagnostic(connectionUrl, authToken, "connection_test", code, message, "/api/v1/health") }
        }
       }
       else -> Profile(user, role, { page = "Koneksi" }) { page = "Login"; role = ""; user = ""; pass = "" }
      }
     }
     if (role == "Setup" && page !in listOf("Setup", "Koneksi", "UserManagement")) {
      Text("MODE SETUP • LIHAT SAJA", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
       modifier = Modifier.align(Alignment.TopCenter).padding(top = 7.dp).background(Color(0xCC8C78FF), RoundedCornerShape(20.dp)).padding(horizontal = 13.dp, vertical = 7.dp))
     }
    }
    if (role != "Setup" && page !in listOf("Home", "Log", "Profil")) Nav(when (page) { "Diagnostics" -> "Log"; "DemoTest", "Notifikasi", "Koneksi", "DemoCreateAccount", "AccountSettings", "UserManagement" -> "Profil"; "BotSettings", "BotMonitor", "Radio" -> "Pengaturan"; else -> page }) { page = when (it) { "Home" -> "Home"; "Log" -> if (role == "Owner" || role == "Developer") "Diagnostics" else "Log"; "Pengaturan" -> "Pengaturan"; else -> "Profil" } }
   }
   if (picker.isNotEmpty()) {
    val choices = if (picker == "bot") availableBots else when (bot) {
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
fun Login(user: String, setUser: (String) -> Unit, pass: String, setPass: (String) -> Unit, onLogin: suspend (String, String) -> String?) {
 val context = LocalContext.current
 var isLoading by remember { mutableStateOf(false) }
 var message by remember { mutableStateOf("") }
 var setupMode by remember { mutableStateOf(false) }
 val scope = rememberCoroutineScope()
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
   Modifier
    .fillMaxSize()
    .imePadding()
    .verticalScroll(rememberScrollState())
    .padding(horizontal = 26.dp, vertical = 22.dp),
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
    Text(if (setupMode) "Akses Setup" else "Selamat Datang", fontSize = 23.sp, fontWeight = FontWeight.Bold)
    Text(if (setupMode) "Masukkan PIN akses untuk membuka mode setup." else "Masuk untuk mengelola ekosistem bot KOTA KITA.", color = MUTED, fontSize = 12.sp)
    if (setupMode) {
     OutlinedTextField(value = pass, onValueChange = { setPass(it.filter { ch -> ch.isDigit() }); message = "" }, modifier = Modifier.fillMaxWidth(), label = { Text("PIN Akses") }, leadingIcon = { Icon(Icons.Default.Lock, null) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, enabled = !isLoading)
    } else {
     OutlinedTextField(value = user, onValueChange = { setUser(it); message = "" }, modifier = Modifier.fillMaxWidth(), label = { Text("Username") }, placeholder = { Text("Masukkan username") }, leadingIcon = { Icon(Icons.Default.Person, null) }, singleLine = true, enabled = !isLoading)
     OutlinedTextField(value = pass, onValueChange = { setPass(it); message = "" }, modifier = Modifier.fillMaxWidth(), label = { Text("Password") }, leadingIcon = { Icon(Icons.Default.Lock, null) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, enabled = !isLoading)
    }
    Box(Modifier.fillMaxWidth().height(51.dp).clip(RoundedCornerShape(14.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF5145E5), Color(0xFF762FEA), Color(0xFF9B35D8)))).clickable(enabled = !isLoading) {
     val enteredUser = if (setupMode) "setup" else user.trim()
     if ((!setupMode && (user.isBlank() || pass.isBlank())) || (setupMode && pass.isBlank())) { message = if (setupMode) "PIN wajib diisi." else "Username dan password wajib diisi." }
     else { scope.launch { isLoading = true; message = ""; delay(550); val failure = onLogin(enteredUser, pass); if (failure != null) message = failure; isLoading = false } }
    }, contentAlignment = Alignment.Center) {
     if (isLoading) CircularProgressIndicator(Modifier.size(23.dp), color = Color.White, strokeWidth = 2.5.dp)
     else Row(verticalAlignment = Alignment.CenterVertically) { Text(if (setupMode) "BUKA SETUP" else "MASUK", fontWeight = FontWeight.Bold, color = Color.White); Spacer(Modifier.width(8.dp)); Icon(Icons.Default.ArrowForward, null, tint = Color.White) }
    }
    if (message.isNotBlank()) Text(message, color = Color(0xFFFFB4AB), fontSize = 11.sp, modifier = Modifier.fillMaxWidth())
   }
   Spacer(Modifier.height(13.dp))
   }
   TextButton2(if (setupMode) "Kembali ke Login" else "Masuk dengan PIN Setup") {
    setupMode = !setupMode
    setPass("")
    message = ""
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

@Composable fun Header(title: String, sub: String, showBrand: Boolean = true, onBack: (() -> Unit)? = null, onNotifications: (() -> Unit)? = null) {
 Column(
  Modifier.fillMaxWidth()
   .background(Brush.horizontalGradient(listOf(Color(0xFF111018), Color(0xFF17131F), Color(0xFF101018))))
   .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 17.dp)
 ) {
  if (showBrand || onNotifications != null) Row(verticalAlignment = Alignment.CenterVertically) {
   if (showBrand) Column(Modifier.weight(1f)) {
    Text("KOTA KITA", color = Color.White, fontSize = 15.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
    Text("Control Center", color = Color(0xFFB7AFCB), fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = .5.sp)
    Canvas(Modifier.width(66.dp).height(14.dp).padding(top = 1.dp)) {
     val accent = Path().apply { moveTo(1f, 11f); cubicTo(17f, -3f, 39f, 0f, 64f, 5f) }
     drawPath(accent, Color(0xFF9A65FF).copy(alpha = .72f), style = Stroke(width = 9f, cap = StrokeCap.Round))
     drawPath(accent, Brush.horizontalGradient(listOf(Color(0xFFE0C8FF), Color(0xFFAC75FF), Color(0xFF6540E8))), style = Stroke(width = 3.2f, cap = StrokeCap.Round))
    }
   } else Spacer(Modifier.weight(1f))
   if (onNotifications != null) IconButton(onClick = onNotifications) {
    Icon(Icons.Default.NotificationsNone, contentDescription = "Notifikasi", tint = Color.White, modifier = Modifier.size(23.dp))
   }
  }
  if (onBack != null) {
   Row(verticalAlignment = Alignment.CenterVertically) {
    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Color.White) }
    Column(Modifier.weight(1f)) {
     if (title.isNotBlank()) Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
     if (sub.isNotBlank()) Text(sub, color = MUTED, fontSize = 12.sp)
    }
   }
  } else if (title.isNotBlank() || sub.isNotBlank()) {
   Spacer(Modifier.height(6.dp))
   if (title.isNotBlank()) Text(title, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
   if (sub.isNotBlank()) Text(sub, color = MUTED, fontSize = 12.sp)
  }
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
@Composable fun DashboardBanner() {
 val context = LocalContext.current
 val banner = remember {
  runCatching {
   BitmapFactory.decodeStream(context.assets.open("login_city_bg.png"))?.asImageBitmap()
  }.getOrNull()
 }
 Box(
  Modifier.fillMaxWidth().padding(horizontal = 17.dp).height(158.dp).clip(RoundedCornerShape(22.dp))
   .background(Brush.linearGradient(listOf(Color(0xFF34245E), Color(0xFF172A48))))
 ) {
  if (banner != null) Image(banner, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
  Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xE6080A1D), Color(0x990B1028), Color(0x440B1028)))))
  Column(Modifier.align(Alignment.CenterStart).padding(start = 24.dp, end = 18.dp)) {
   Text("Dashboard", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
   Spacer(Modifier.height(5.dp))
   Text("Pantau & kelola semua bot KOTA KITA secara real-time.", fontSize = 11.sp, color = Color(0xFFD8D9FA), lineHeight = 16.sp)
  }
 }
}

@Composable fun Home(selected: String, navigate: (String) -> Unit) {
 LazyColumn(contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
  item { Header("", "") { navigate("Notifikasi") } }
  item {
   Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
    Row(Modifier.background(GREEN.copy(alpha = .13f), CircleShape).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
     Canvas(Modifier.size(9.dp)) {
      drawCircle(color = GREEN.copy(alpha = .22f), radius = 4.5.dp.toPx())
      drawCircle(color = GREEN.copy(alpha = .48f), radius = 3.2.dp.toPx())
      drawCircle(color = GREEN, radius = 2.1.dp.toPx())
     }
     Spacer(Modifier.width(7.dp))
     Text("SYSTEM ACTIVE", color = GREEN, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .4.sp)
    }
    Spacer(Modifier.weight(1f))
    Text("Status demo", color = MUTED, fontSize = 10.sp)
   }
  }
  item { DashboardBanner() }
  item { Section("Overview System", "Ringkasan status seluruh bot") }
  item {
   Row(Modifier.fillMaxWidth().padding(horizontal = 17.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
    Metric("5", "Bot Terdaftar", Icons.Default.SmartToy)
    Metric("4", "Bot Online", Icons.Default.Wifi, GREEN)
    Metric("1", "Bot Offline", Icons.Default.WifiOff, Color(0xFFFFB45C))
    Metric("99.8%", "Uptime", Icons.Default.Speed, PURPLE)
   }
  }
  item { Section("Daftar Bot", "Pantau kondisi seluruh bot KOTA KITA") }
  item { Column(Modifier.padding(horizontal = 17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
   BotRow("Pak Camat", true, selected == "Pak Camat")
   BotRow("Pak Polisi", true, selected == "Pak Polisi")
   BotRow("AI Manager", false, selected == "AI Manager")
   BotRow("AI Marketing", true, selected == "AI Marketing")
   BotRow("Kota FM", true, selected == "Kota FM")
  } }
  item { Text("Status bot dan statistik pada tampilan ini masih ilustrasi / demo.", color = MUTED, fontSize = 10.sp, modifier = Modifier.padding(20.dp)) }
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

@Composable fun Notifications(baseUrl: String, token: String, demoMode: Boolean, onCleared: () -> Unit, back: () -> Unit) {
 var clearing by remember { mutableStateOf(false) }
 var confirmClear by remember { mutableStateOf(false) }
 var logs by remember { mutableStateOf(emptyList<org.json.JSONObject>()) }
 var loading by remember { mutableStateOf(true) }
 var error by remember { mutableStateOf("") }
 val scope = rememberCoroutineScope()
 val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
 val context = LocalContext.current
 suspend fun refresh() {
  if (demoMode) { loading = false; return }
  loading = true; error = ""
  try {
   require(baseUrl.isNotBlank() && token.isNotBlank()) { "Sesi backend tidak tersedia. Silakan login ulang." }
   val response = ControlCenterApi.notifications(baseUrl, token)
   val array = response.optJSONArray("notifications") ?: org.json.JSONArray()
   logs = (0 until array.length()).mapNotNull { array.optJSONObject(it) }
  } catch (e: Exception) { error = e.message ?: "Notifikasi server tidak dapat dimuat." }
  finally { loading = false }
 }
 LaunchedEffect(baseUrl, token) {
  while (true) {
   refresh()
   kotlinx.coroutines.delay(15000)
  }
 }
 LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
  item { Header("Notifikasi", "Kejadian 7 hari terakhir, ketuk untuk menyalin", showBrand = false, onBack = back) }
  item { OutlinedButton(onClick = { confirmClear = true }, enabled = !demoMode && !clearing && logs.isNotEmpty(), modifier = Modifier.fillMaxWidth().padding(horizontal = 17.dp)) { Icon(Icons.Default.Delete, null); Spacer(Modifier.width(8.dp)); Text(if (clearing) "Menghapus..." else "Hapus Semua") } }
  item { Row(Modifier.fillMaxWidth().padding(horizontal = 17.dp), verticalAlignment = Alignment.CenterVertically) { Text(if (loading) "Memuat dari server…" else if (error.isNotBlank()) "Gagal memuat" else "${logs.size} notifikasi", color = MUTED, fontSize = 12.sp, modifier = Modifier.weight(1f)); TextButton(onClick = { scope.launch { refresh() } }, enabled = !loading) { Icon(Icons.Default.Refresh, null); Text("Muat ulang") } } }
  if (error.isNotBlank()) item { Text(error, color = Color(0xFFFFA0A0), modifier = Modifier.padding(17.dp), fontSize = 12.sp) }
  if (!loading && error.isBlank() && logs.isEmpty()) item { Text("Tidak ada notifikasi.", color = MUTED, modifier = Modifier.padding(17.dp)) }
  items(logs.size) { index ->
   val row = logs[index]
   val title = row.optString("message", row.optString("operation", "Aktivitas server"))
   val date = formatServerTimestamp(row.optString("created_at"))
   val level = row.optString("level", "info").lowercase()
   val tint = if (level == "error" || level == "critical") Color(0xFFFF7777) else if (level == "warning" || level == "warn") Color(0xFFFFB45C) else CYAN
   val source = listOf(row.optString("source"), row.optString("operation"), row.optString("code")).filter { it.isNotBlank() }.joinToString(" • ")
   Column(Modifier.padding(horizontal = 17.dp, vertical = 5.dp).fillMaxWidth().background(CARD, RoundedCornerShape(14.dp)).clickable {
    clipboard.setText(androidx.compose.ui.text.AnnotatedString("${level.uppercase()} $date\n$title\n$source"))
    android.widget.Toast.makeText(context, "Notifikasi disalin", android.widget.Toast.LENGTH_SHORT).show()
   }.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
     Icon(if (level == "error" || level == "critical") Icons.Default.Error else Icons.Default.Notifications, null, tint = tint)
     Spacer(Modifier.width(9.dp))
     Text(level.uppercase(), color = tint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
     Spacer(Modifier.weight(1f))
     Text(date, color = MUTED, fontSize = 10.sp)
    }
    Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    Text(source, color = MUTED, fontSize = 10.sp)
   }
  }
 }
 if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("Hapus semua notifikasi?") },
  text = { Text("Notifikasi dihapus dari server untuk semua pengguna. Log diagnostik tetap ada.") },
  dismissButton = { TextButton2("Batal") { confirmClear = false } },
  confirmButton = { TextButton2("Hapus Semua") {
   confirmClear = false
   scope.launch {
    clearing = true
    try { ControlCenterApi.clearNotifications(baseUrl, token); logs = emptyList(); error = ""; onCleared() }
    catch (e: Exception) { error = e.message ?: "Notifikasi gagal dihapus." }
    finally { clearing = false }
   }
  } })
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
    Slider(volume, { volume = it }, enabled = !LocalReadOnly.current)
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
     FilledTonalIconButton(onClick = {}, enabled = !LocalReadOnly.current) { Icon(Icons.Default.Stop, null) }
     FilledIconButton(onClick = {}, enabled = !LocalReadOnly.current, modifier = Modifier.size(60.dp)) { Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(32.dp)) }
     FilledTonalIconButton(onClick = {}, enabled = !LocalReadOnly.current) { Icon(Icons.Default.Refresh, null) }
    }
    Spacer(Modifier.height(10.dp)); Pill("DEMO MODE", true)
   }
  }
  Text("Kontrol radio masih simulasi UI, belum mengendalikan proses radio asli.", color = MUTED, fontSize = 11.sp, modifier = Modifier.padding(22.dp))
 }
}
@Composable fun Profile(user: String, role: String, openConnection: () -> Unit, logout: () -> Unit) {
 Column(Modifier.fillMaxSize()) {
  Header("Profil", "Akun dan preferensi Control Center")
  Column(Modifier.padding(horizontal = 17.dp).fillMaxWidth().background(CARD, RoundedCornerShape(19.dp)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
   Box(Modifier.size(74.dp).background(Brush.linearGradient(listOf(PURPLE, CYAN)), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.Person, null, tint = Color.White, modifier = Modifier.size(40.dp)) }
   Spacer(Modifier.height(12.dp)); Text(user, fontSize = 20.sp, fontWeight = FontWeight.Bold); Text("Administrator • KOTA KITA", color = MUTED, fontSize = 11.sp)
  }
  if (role == "Setup") Row(Modifier.padding(horizontal = 17.dp, vertical = 5.dp).fillMaxWidth().background(CARD, RoundedCornerShape(13.dp)).clickable(onClick = openConnection).padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Text("Pengaturan", Modifier.weight(1f)); Icon(Icons.Default.ChevronRight, null, tint = CYAN) }
  listOf("Informasi Akun", "Keamanan", "Preferensi Tampilan", "Tentang Aplikasi").forEach {
   Row(Modifier.padding(horizontal = 17.dp, vertical = 5.dp).fillMaxWidth().background(CARD, RoundedCornerShape(13.dp)).padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Text(it, Modifier.weight(1f)); Icon(Icons.Default.ChevronRight, null, tint = MUTED) }
  }
  OutlinedButton(onClick = logout, modifier = Modifier.padding(17.dp).fillMaxWidth()) { Icon(Icons.Default.Logout, null); Spacer(Modifier.width(8.dp)); Text("Keluar") }
 }
}

@Composable fun ConnectionSettings(url: String, onUrlChange: (String) -> Unit, back: () -> Unit, setupPin: String = "", onSetupToken: (String) -> Unit = {}, demoMode: Boolean = false, onDiagnostic: (String, String) -> Unit) {
 var draft by remember(url) { mutableStateOf(url) }
 var testing by remember { mutableStateOf(false) }
 var status by remember { mutableStateOf("") }
 var good by remember { mutableStateOf(false) }
 val scope = rememberCoroutineScope()
 Column(Modifier.fillMaxSize()) {
  Header("Pengaturan API", "Atur alamat koneksi aplikasi", showBrand = false)
  Column(Modifier.padding(17.dp).fillMaxWidth().background(CARD, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
   Text("Alamat Backend / API", fontWeight = FontWeight.SemiBold)
   OutlinedTextField(draft, { draft = it; status = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("https://alamat-server-wispbyte") })
   Text("APK hanya menyimpan alamat API. Database, akun, dan token bot tetap berada di server.", color = MUTED, fontSize = 11.sp)
   OutlinedButton(enabled = !testing && draft.isNotBlank(), onClick = {
    scope.launch {
     testing = true; status = ""; good = false
     try {
      if (demoMode) {
       require(draft.trim().startsWith("https://") || draft.trim().startsWith("http://10.") || draft.trim().startsWith("http://192.168.") || draft.trim().startsWith("http://localhost")) { "Alamat API harus menggunakan HTTPS untuk server publik." }
       good = true
       status = "SIMULASI BERHASIL • Format alamat API valid. Backend tidak dihubungi dalam akun Demo."
      } else {
       if (setupPin.isNotBlank()) {
        val session = ControlCenterApi.setupSession(draft, setupPin)
        onSetupToken(session.getString("token"))
       }
       val result = ControlCenterApi.health(draft)
       good = true
       status = "Terhubung • " + result.optString("service") + if (result.optBoolean("setup_required")) " • Menunggu Owner pertama" else " • Backend siap"
      }
     } catch (e: Exception) {
      status = e.message ?: "Koneksi gagal."
      val detail = status
      val code = when {
       e is java.net.UnknownHostException || detail.contains("unable to resolve", true) -> "DNS_ERROR"
       e is javax.net.ssl.SSLException || detail.contains("SSL", true) || detail.contains("certificate", true) -> "SSL_ERROR"
       e is java.net.SocketTimeoutException || detail.contains("timeout", true) -> "TIMEOUT"
       detail.contains("HTTP 401") -> "HTTP_401"
       detail.contains("HTTP 403") -> "HTTP_403"
       detail.contains("HTTP 404") -> "HTTP_404"
       detail.contains("HTTP 5") -> "HTTP_5XX"
       else -> "CONNECTION_ERROR"
      }
      onDiagnostic(code, detail)
     }
     finally { testing = false }
    }
   }, modifier = Modifier.fillMaxWidth()) {
    if (testing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Default.Cloud, null)
    Spacer(Modifier.width(8.dp)); Text("Tes Koneksi")
   }
   if (status.isNotBlank()) Text(status, color = if (good) GREEN else Color(0xFFFF9A9A), fontSize = 11.sp)
   Button(enabled = draft.trim().isNotBlank(), onClick = { onUrlChange(draft.trim().trimEnd('/')); back() }, modifier = Modifier.fillMaxWidth()) { Text("Simpan Koneksi") }
   TextButton2("Kembali") { back() }
  }
 }
}


@Composable fun AccountSettingsScreen(
 baseUrl: String, token: String, username: String, displayName: String,
 currentPhotoBase64: String, demoMode: Boolean,
 onSaved: (String, String) -> Unit, onBack: () -> Unit
) {
 val context = LocalContext.current
 val scope = rememberCoroutineScope()
 var editedName by remember { mutableStateOf(displayName.ifBlank { username }) }
 var currentPassword by remember { mutableStateOf("") }
 var newPassword by remember { mutableStateOf("") }
 var confirmPassword by remember { mutableStateOf("") }
 var selectedPhoto by remember { mutableStateOf<android.net.Uri?>(null) }
 var selectedPhotoBase64 by remember { mutableStateOf<String?>(null) }
 var message by remember { mutableStateOf("") }
 var success by remember { mutableStateOf(false) }
 var saving by remember { mutableStateOf(false) }
 var cropSource by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
 val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
  if (uri != null) { selectedPhoto = uri; message = "" }
 }
 LaunchedEffect(selectedPhoto) {
  val uri = selectedPhoto ?: return@LaunchedEffect
  runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { loadUprightBitmap(context, uri) } }
   .onSuccess { cropSource = it }
   .onFailure { message = it.message ?: "Foto tidak dapat diproses."; success = false; selectedPhoto = null }
 }
 cropSource?.let { source ->
  PhotoCropDialog(source, onCancel = { cropSource = null; selectedPhoto = null }) { encoded ->
   selectedPhotoBase64 = encoded; cropSource = null; selectedPhoto = null
  }
 }
 val photoBitmap = remember(selectedPhoto, selectedPhotoBase64, currentPhotoBase64) {
  selectedPhotoBase64?.takeIf { it.isNotBlank() }?.let { encoded -> runCatching { val bytes = Base64.decode(encoded, Base64.DEFAULT); BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull() }
   ?: currentPhotoBase64.takeIf { it.isNotBlank() }?.let { encoded ->
    runCatching { val bytes = Base64.decode(encoded, Base64.DEFAULT); BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
   }
 }
 Column(Modifier.fillMaxSize().background(BG)) {
  Header("Pengaturan Akun", "Ubah informasi dan keamanan akun", showBrand = false, onBack = onBack)
  Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(17.dp), verticalArrangement = Arrangement.spacedBy(13.dp), horizontalAlignment = Alignment.CenterHorizontally) {
   Box(Modifier.size(104.dp).clip(CircleShape).background(CARD2), contentAlignment = Alignment.Center) {
    if (photoBitmap != null) Image(photoBitmap, contentDescription = "Foto profil", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    else Icon(Icons.Default.Person, null, tint = MUTED, modifier = Modifier.size(54.dp))
   }
   OutlinedButton(onClick = { photoPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.PhotoCamera, null); Spacer(Modifier.width(8.dp)); Text(if (selectedPhotoBase64 == null) "Pilih Foto Profil" else "Ganti Foto Profil") }
   Text("Nama Tampilan", modifier = Modifier.fillMaxWidth(), fontWeight = FontWeight.SemiBold)
   OutlinedTextField(value = editedName, onValueChange = { editedName = it; message = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Masukkan nama tampilan") }, supportingText = { Text("Nama yang terlihat di profil. Username login dengan 4 angka di belakang tidak berubah.") })
   Divider(color = CARD2)
   Text("Ubah Password", modifier = Modifier.fillMaxWidth(), fontWeight = FontWeight.SemiBold)
   OutlinedTextField(value = currentPassword, onValueChange = { currentPassword = it; message = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Password lama") }, visualTransformation = PasswordVisualTransformation())
   OutlinedTextField(value = newPassword, onValueChange = { newPassword = it; message = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Password baru") }, visualTransformation = PasswordVisualTransformation())
   OutlinedTextField(value = confirmPassword, onValueChange = { confirmPassword = it; message = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Konfirmasi password baru") }, visualTransformation = PasswordVisualTransformation())
   Text("Isi ketiga kolom password untuk mengganti password. Password lama wajib diverifikasi.", color = MUTED, fontSize = 11.sp, modifier = Modifier.fillMaxWidth())
   Button(enabled = !saving, onClick = {
    when {
     editedName.isBlank() -> { message = "Nama pengguna tidak boleh kosong."; success = false }
     (currentPassword.isNotBlank() || newPassword.isNotBlank() || confirmPassword.isNotBlank()) &&
       (currentPassword.isBlank() || newPassword.length < 8 || confirmPassword.isBlank()) -> { message = "Isi password lama, password baru minimal 8 karakter, dan konfirmasinya."; success = false }
     newPassword != confirmPassword -> { message = "Konfirmasi password tidak sama."; success = false }
     demoMode -> {
      message = "SIMULASI BERHASIL • Perubahan hanya dicoba. Tidak ada data yang disimpan; akun Demo tetap seperti semula."
      success = true
      editedName = displayName
      selectedPhoto = null
      selectedPhotoBase64 = null
      currentPassword = ""; newPassword = ""; confirmPassword = ""
     }
     token.isBlank() || baseUrl.isBlank() -> { message = "Sesi akun tidak tersedia. Silakan login ulang."; success = false }
     else -> scope.launch {
      saving = true
      message = ""
      try {
       val result = ControlCenterApi.updateProfile(baseUrl, token, editedName.trim(), selectedPhotoBase64, currentPassword, newPassword)
       val account = result.getJSONObject("account")
       onSaved(account.optString("display_name", editedName), account.optString("profile_photo", currentPhotoBase64))
       message = "Perubahan profil berhasil disimpan ke server."
       success = true
       currentPassword = ""; newPassword = ""; confirmPassword = ""
       selectedPhoto = null; selectedPhotoBase64 = null
      } catch (e: Exception) {
       message = e.message ?: "Gagal menyimpan perubahan profil."
       success = false
      } finally { saving = false }
     }
    }
   }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
    if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Default.Save, null)
    Spacer(Modifier.width(8.dp)); Text(if (saving) "Menyimpan..." else "Simpan Perubahan")
   }
   if (message.isNotBlank()) Text(message, color = if (success) GREEN else Color(0xFFFFA0A0), fontSize = 11.sp, modifier = Modifier.fillMaxWidth())
   if (demoMode) Text("Mode Demo: semua perubahan hanya simulasi sementara di layar. Tidak disimpan ke perangkat maupun server.", color = MUTED, fontSize = 11.sp, modifier = Modifier.fillMaxWidth())
  }
 }
}

private data class BotRuntimeItem(val key: String, val name: String, val status: String, val detail: String, val discordUserId: String?)

@Composable fun BotMonitorScreen(baseUrl: String, token: String, demoMode: Boolean, back: () -> Unit) {
 var backendState by remember { mutableStateOf("Belum diuji") }
 var backendDetail by remember { mutableStateOf("Tes koneksi backend untuk memulai.") }
 var botItems by remember { mutableStateOf(emptyList<BotRuntimeItem>()) }
 var botError by remember { mutableStateOf("") }
 var uptime by remember { mutableStateOf("—") }
 var loading by remember { mutableStateOf(false) }
 val scope = rememberCoroutineScope()
 suspend fun refreshStatus() {
  if (demoMode) { backendState = "Mode Demo"; backendDetail = "Tidak ada koneksi ke server atau Discord."; botItems = emptyList(); botError = "Mode Demo tidak mengambil status bot asli."; return }
  loading = true
  try {
   val health = ControlCenterApi.health(baseUrl)
   backendState = "Terhubung"
   backendDetail = health.optString("service", "Control Center API") + " • " + health.optString("status", "online")
  } catch (e: Exception) {
   backendState = "Tidak terhubung"
   backendDetail = e.message ?: "Backend tidak dapat dijangkau."
   botItems = emptyList()
   botError = "Status bot tidak tersedia karena backend gagal dihubungi."
   loading = false
   return
  }
  try {
   if (token.isBlank()) throw IllegalStateException("Sesi login tidak tersedia. Silakan login ulang.")
   val response = ControlCenterApi.botStatus(baseUrl, token)
   uptime = response.optLong("uptime_seconds", -1L).let { if (it < 0) "—" else formatDashboardUptime(it) }
   val array = response.optJSONArray("bots") ?: org.json.JSONArray()
   botItems = (0 until array.length()).mapNotNull { index ->
    val item = array.optJSONObject(index) ?: return@mapNotNull null
    BotRuntimeItem(item.optString("key"), item.optString("name"), item.optString("status", "unknown"), item.optString("detail"), item.optString("discord_user_id").takeIf { it.isNotBlank() })
   }
   botError = if (botItems.isEmpty()) "Backend belum mengirim data status bot." else ""
  } catch (e: Exception) {
   botItems = emptyList()
   uptime = "—"
   botError = e.message ?: "Gagal membaca status bot."
  } finally { loading = false }
 }
 LaunchedEffect(baseUrl, token, demoMode) {
  while (true) { refreshStatus(); kotlinx.coroutines.delay(15000) }
 }
 Column(Modifier.fillMaxSize().background(BG)) {
  Header("Monitoring Sistem", "Status backend dan seluruh bot yang terdaftar", showBrand = false, onBack = back)
  Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 17.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
   Column(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(18.dp)).border(1.dp, CARD2, RoundedCornerShape(18.dp)).padding(16.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Cloud, null, tint = CYAN); Spacer(Modifier.width(10.dp)); Text("Jaringan Backend", fontWeight = FontWeight.Bold, fontSize = 16.sp); Spacer(Modifier.weight(1f)); Text(backendState, color = if (backendState == "Terhubung") GREEN else MUTED, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
    Spacer(Modifier.height(8.dp)); Text(backendDetail, color = MUTED, fontSize = 12.sp)
    Text("Uptime API: " + if (backendState == "Terhubung") uptime else "—", color = MUTED, fontSize = 12.sp)
   }
   Row(verticalAlignment = Alignment.CenterVertically) { Text("Koneksi Bot", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
   if (botItems.isEmpty()) {
    Column(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(16.dp)).padding(16.dp)) { Text(if (demoMode) "Mode Demo" else "Status belum tersedia", fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(5.dp)); Text(botError.ifBlank { "Menunggu hasil pemeriksaan..." }, color = MUTED, fontSize = 12.sp) }
   } else {
    botItems.forEach { item ->
     val color = when (item.status) { "online" -> GREEN; "connecting", "starting", "reconnecting" -> CYAN; "offline" -> Color(0xFFFF9A9A); else -> MUTED }
     val label = when (item.status) { "online" -> "Aktif • Terhubung"; "connecting", "starting" -> "Menghubungkan"; "reconnecting" -> "Menyambung ulang"; "offline" -> "Tidak aktif"; else -> "Belum diketahui" }
     Row(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(16.dp)).border(1.dp, CARD2, RoundedCornerShape(16.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
      Box(Modifier.size(40.dp).background(color.copy(alpha = .14f), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.SmartToy, null, tint = color) }
      Spacer(Modifier.width(11.dp))
      Column(Modifier.weight(1f)) { Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp); Text(label, color = color, fontWeight = FontWeight.Bold, fontSize = 11.sp); if (item.status != "online" && item.detail.isNotBlank()) Text(item.detail, color = MUTED, fontSize = 10.sp) }
     }
    }
   }
   if (botError.isNotBlank() && botItems.isNotEmpty()) Text(botError, color = Color(0xFFFF9A9A), fontSize = 11.sp)
   Button(enabled = !loading && baseUrl.isNotBlank(), onClick = { scope.launch { refreshStatus() } }, modifier = Modifier.fillMaxWidth().height(50.dp)) { if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Tes Ulang Jaringan") }
   Text("Status bot berasal dari supervisor Discord di server. APK hanya membaca status; tidak menyimpan token bot dan tidak mengirim perintah pengaturan.", color = MUTED, fontSize = 11.sp, lineHeight = 16.sp)
  }
 }
}
@Composable fun SystemTestScreen(baseUrl: String, token: String, demoMode: Boolean, botNames: List<String>, back: () -> Unit) {
 var serverBots by remember { mutableStateOf(emptyList<String>()) }
 var listError by remember { mutableStateOf("") }
 LaunchedEffect(baseUrl, token, demoMode) {
  if (demoMode) return@LaunchedEffect
  try {
   val array = ControlCenterApi.botStatus(baseUrl, token).getJSONArray("bots")
   serverBots = (0 until array.length()).map { array.getJSONObject(it).getString("name") }
  } catch (e: Exception) { listError = e.message ?: "Daftar bot tidak dapat dimuat." }
 }
 val systems = listOf("Koneksi API") + (if (demoMode) botNames else serverBots).distinct()
 val results = remember { androidx.compose.runtime.mutableStateMapOf<String, String>() }
 var allResult by remember { mutableStateOf("") }
 var loading by remember { mutableStateOf("") }
 val scope = rememberCoroutineScope()
 val prefs = LocalContext.current.getSharedPreferences("kota_kita_app", android.content.Context.MODE_PRIVATE)
 fun persistResults() {
  val editor = prefs.edit().putString("test_updated_at", java.text.SimpleDateFormat("dd-MM-yyyy", java.util.Locale("id", "ID")).format(java.util.Date()))
  val checkedCount = results.keys.count { results.containsKey(it) }
  val checkStatus = when {
   checkedCount == 0 -> "Belum diperiksa"
   checkedCount >= systems.size -> "Sudah diperiksa"
   else -> "Sebagian diperiksa"
  }
  editor.putString("test_status", checkStatus)
  editor.apply()
 }

 fun statusLabel(status: String): String = when (status.lowercase()) {
  "online" -> "ONLINE"
  "offline" -> "OFFLINE"
  "reconnecting" -> "MENYAMBUNG ULANG"
  "starting" -> "MEMULAI"
  "connecting" -> "MENGHUBUNGKAN"
  else -> "BELUM DIKETAHUI"
 }

 suspend fun checkOne(name: String): String {
  if (demoMode) return "Simulasi berhasil • sistem tetap offline"
  if (baseUrl.isBlank()) return "Gagal • alamat API belum diatur"
  if (name == "Koneksi API") {
   val health = ControlCenterApi.health(baseUrl)
   return if (health.optString("status") == "online") "ONLINE" else "GAGAL • API tidak online"
  }
  val response = ControlCenterApi.botStatus(baseUrl, token)
  val items = response.optJSONArray("bots") ?: return "BELUM DIKETAHUI • data bot kosong"
  for (i in 0 until items.length()) {
   val item = items.optJSONObject(i) ?: continue
   if (item.optString("name").trim().replace(Regex("\\s+"), " ").equals(name.trim().replace(Regex("\\s+"), " "), ignoreCase = true)) {
    val status = item.optString("status", "unknown")
    val detail = item.optString("detail")
    return statusLabel(status) + if (status != "online" && detail.isNotBlank()) " • " + detail else ""
   }
  }
  return "BELUM DIKETAHUI • bot tidak ditemukan"
 }

 Column(Modifier.fillMaxSize().background(BG)) {
  Header("Tes Sistem", if (demoMode) "Simulasi layanan • Mode Demo" else "Pemeriksaan langsung dari backend", showBrand = false, onBack = back)
  Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 17.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
   if (listError.isNotBlank()) Text(listError, color = Color(0xFFFF9A9A), fontSize = 12.sp)
   systems.forEach { name ->
    Row(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(17.dp)).border(1.dp, CARD2, RoundedCornerShape(17.dp)).padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
     Box(Modifier.size(42.dp).background(PURPLE.copy(alpha = .16f), CircleShape), contentAlignment = Alignment.Center) {
      Icon(if (name == "Koneksi API") Icons.Default.Cloud else Icons.Default.SmartToy, null, tint = PURPLE, modifier = Modifier.size(23.dp))
     }
     Spacer(Modifier.width(12.dp))
     Column(Modifier.weight(1f)) {
      Text(name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
      Text(results[name] ?: if (demoMode) "Belum diuji • Offline (Demo)" else "Belum diperiksa", color = if (results[name]?.startsWith("ONLINE") == true) GREEN else MUTED, fontSize = 12.sp)
     }
     Spacer(Modifier.width(8.dp))
     OutlinedButton(enabled = loading.isEmpty(), onClick = {
      scope.launch {
       loading = name
       results[name] = try { checkOne(name) } catch (e: Exception) { "GAGAL • " + (e.message ?: "Pemeriksaan gagal") }
       persistResults()
       loading = ""
       allResult = ""
      }
     }, contentPadding = PaddingValues(horizontal = 15.dp, vertical = 7.dp), shape = RoundedCornerShape(12.dp)) {
      if (loading == name) CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp) else Text("Tes", fontSize = 13.sp)
     }
    }
   }
   Button(enabled = loading.isEmpty(), onClick = {
    scope.launch {
     loading = "all"
     val targets = if (demoMode) systems else listOf("Koneksi API") + runCatching {
      val array = ControlCenterApi.botStatus(baseUrl, token).getJSONArray("bots")
      (0 until array.length()).map { array.getJSONObject(it).getString("name") }.also { serverBots = it; listError = "" }
     }.getOrDefault(serverBots)
     if (demoMode) {
      systems.forEach { results[it] = "Simulasi berhasil • sistem tetap offline" }
      allResult = "Semua tes simulasi selesai. Tidak ada koneksi atau perintah yang dikirim."
     } else {
      results["Koneksi API"] = try { checkOne("Koneksi API") } catch (e: Exception) { "GAGAL • " + (e.message ?: "Pemeriksaan gagal") }
      val botResult = runCatching { ControlCenterApi.botStatus(baseUrl, token) }
      if (botResult.isSuccess) {
       val items = botResult.getOrThrow().optJSONArray("bots")
       targets.filter { it != "Koneksi API" }.forEach { name ->
        val item = (0 until (items?.length() ?: 0)).mapNotNull { items?.optJSONObject(it) }.firstOrNull { it.optString("name").trim().replace(Regex("\\s+"), " ").equals(name.trim().replace(Regex("\\s+"), " "), ignoreCase = true) }
        results[name] = if (item == null) "BELUM DIKETAHUI • bot tidak ditemukan" else statusLabel(item.optString("status")) + item.optString("detail").takeIf { item.optString("status") != "online" && it.isNotBlank() }?.let { " • $it" }.orEmpty()
       }
       allResult = "Pemeriksaan selesai. Status ditampilkan sesuai respons backend."
      } else {
       targets.filter { it != "Koneksi API" }.forEach { results[it] = "GAGAL • " + (botResult.exceptionOrNull()?.message ?: "Status bot tidak dapat diambil") }
       allResult = "API diperiksa; status bot gagal diambil. Periksa koneksi atau sesi login."
      }
     }
     persistResults()
     loading = ""
    }
   }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(15.dp)) {
    if (loading == "all") CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Default.PlayArrow, null)
    Spacer(Modifier.width(8.dp)); Text("Tes Semua Sistem", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
   }
   if (allResult.isNotBlank()) Text(allResult, color = if (demoMode) GREEN else MUTED, fontSize = 13.sp, lineHeight = 19.sp)
   Text(if (demoMode) "Mode Demo hanya mensimulasikan hasil tes. Tidak menghubungkan bot, mengubah konfigurasi server, atau mengirim perintah ke Discord." else "Pemeriksaan ini hanya membaca kesehatan API dan status bot dari server. Tidak mengubah konfigurasi atau mengirim perintah ke Discord.", color = MUTED, fontSize = 12.sp, lineHeight = 18.sp)
  }
 }
}
@Composable fun DemoCreateAccountScreen(back: () -> Unit) {
 var usernameSuffix by remember { mutableStateOf(kotlin.random.Random.nextInt(1000, 10000).toString()) }
 var displayName by remember { mutableStateOf("") }
 val username = displayName.trim().lowercase().filter { it.isLetterOrDigit() } + usernameSuffix
 var password by remember { mutableStateOf("") }
 var confirmPassword by remember { mutableStateOf("") }
 var roleChoice by remember { mutableStateOf("Pengurus") }
 var expanded by remember { mutableStateOf(false) }
 var result by remember { mutableStateOf("") }
 Column(Modifier.fillMaxSize().background(BG)) {
  Header("Buat Akun", "Mode Demo • akun contoh tidak disimpan", showBrand = false, onBack = back)
  Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
   Text("Username", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
   OutlinedTextField(value = username.ifBlank { usernameSuffix }, onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Username") }, supportingText = { Text("Username mengikuti nama pengguna dan mempertahankan ID 4 angka di belakang.") })
   OutlinedTextField(displayName, { displayName = it; result = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Nama Pengguna") })
   OutlinedTextField(password, { password = it; result = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Password (minimal 8 karakter)") }, visualTransformation = PasswordVisualTransformation())
   OutlinedTextField(confirmPassword, { confirmPassword = it; result = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Ulangi Password") }, visualTransformation = PasswordVisualTransformation())
   Box {
    OutlinedTextField(value = roleChoice, onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth().clickable { expanded = true }, label = { Text("Role") }, trailingIcon = { IconButton(onClick = { expanded = true }) { Icon(Icons.Default.ExpandMore, "Pilih role") } })
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
     listOf("Owner", "Pengurus", "Developer").forEach { choice -> DropdownMenuItem(text = { Text(choice) }, onClick = { roleChoice = choice; expanded = false }) }
    }
   }
   Button(enabled = displayName.isNotBlank() && password.length >= 8 && password == confirmPassword, onClick = {
    result = "SIMULASI BERHASIL • Akun '$username' ($displayName) dengan role $roleChoice hanya contoh. Tidak dikirim ke server."
    usernameSuffix = kotlin.random.Random.nextInt(1000, 10000).toString()
    displayName = ""; password = ""; confirmPassword = ""
   }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(15.dp)) {
    Icon(Icons.Default.PersonAdd, null); Spacer(Modifier.width(8.dp)); Text("Buat Akun Demo")
   }
   if (result.isNotBlank()) Text(result, color = GREEN, fontSize = 13.sp, lineHeight = 19.sp)
   Column(Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(16.dp)).border(1.dp, CARD2, RoundedCornerShape(16.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
    Text("Daftar Akun Tersedia", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    Text("Mode Demo tidak menyimpan akun yang dibuat. Daftar akun server hanya tersedia saat masuk menggunakan akun Owner.", color = MUTED, fontSize = 12.sp, lineHeight = 18.sp)
   }
   Text("Akun Demo hanya simulasi sementara. Tidak ada data akun yang disimpan ke perangkat atau server.", color = MUTED, fontSize = 12.sp, lineHeight = 18.sp)
  }
 }
}
@Composable fun Nav(current: String, choose: (String) -> Unit) {
 val items = listOf("Home" to Icons.Default.Home, "Log" to Icons.Default.ReceiptLong, "Pengaturan" to Icons.Default.Tune, "Profil" to Icons.Default.Person)
 Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 3.dp, vertical = 1.dp).clip(RoundedCornerShape(23.dp))
  .background(Brush.verticalGradient(listOf(Color(0xFF141735), Color(0xFF0D0F26))))
  .border(1.dp, Color(0xFF2B2E5C), RoundedCornerShape(23.dp))
  .navigationBarsPadding().padding(horizontal = 5.dp, vertical = 4.dp),
  verticalAlignment = Alignment.CenterVertically) {
  items.take(2).forEach { (name, icon) -> NavItem(name, icon, current == name) { choose(name) } }
  Box(Modifier.weight(1f).height(64.dp).clickable { choose("Home") }, contentAlignment = Alignment.Center) {
   BrandLogo(Modifier.size(64.dp))
  }
  items.drop(2).forEach { (name, icon) -> NavItem(name, icon, current == name) { choose(name) } }
 }
}
@Composable private fun RowScope.NavItem(name: String, icon: ImageVector, active: Boolean, click: () -> Unit) {
 Column(Modifier.weight(1f).clickable(onClick = click).padding(vertical = 1.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
  Box(Modifier.size(30.dp).then(if (active) Modifier.shadow(12.dp, CircleShape, ambientColor = PURPLE, spotColor = PURPLE).clip(CircleShape).background(Brush.radialGradient(listOf(PURPLE.copy(alpha = .38f), PURPLE.copy(alpha = .12f), Color.Transparent)), CircleShape) else Modifier), contentAlignment = Alignment.Center) {
   Icon(icon, null, tint = if (active) Color(0xFFD46CFF) else Color(0xFF8F95D2), modifier = Modifier.size(23.dp))
  }
  Spacer(Modifier.height(2.dp))
  Text(name, color = if (active) Color(0xFFD46CFF) else Color(0xFFA4A8DA), fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
 }
}
