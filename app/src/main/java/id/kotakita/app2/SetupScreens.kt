package id.kotakita.app2

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONArray

private val SETUP_BG = Color(0xFF080A1D)
private val SETUP_CARD = Color(0xFF191C3D)
private val SETUP_MUTED = Color(0xFFA4A8DA)
private val SETUP_ACCENT = Color(0xFF9A78FF)

@Composable
fun SetupHome(openConnection: () -> Unit, openAccounts: () -> Unit, openDiagnostics: () -> Unit, openMonitor: () -> Unit, logout: () -> Unit) {
    Column(Modifier.fillMaxSize().background(SETUP_BG)) {
        Header("Konfigurasi Awal", "Siapkan koneksi dan akun KOTA KITA")
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SetupAction("Sambungan Aplikasi", "Atur dan uji alamat backend / API", Icons.Default.SettingsEthernet, openConnection)
            SetupAction("Pembuatan Akun Owner", "Buat Owner pertama melalui backend server", Icons.Default.PersonAdd, openAccounts)
            SetupAction("Monitoring Bot", "Tes jaringan backend dan lihat seluruh bot yang terdaftar", Icons.Default.Cloud, openMonitor)
            SetupAction("Log Diagnostik", "Lihat error koneksi dan konfigurasi awal", Icons.Default.ReceiptLong, openDiagnostics)
            Text("Mode Setup hanya memiliki akses ke konfigurasi awal, monitoring, dan diagnostik Setup.", color = SETUP_MUTED, fontSize = 11.sp)
            OutlinedButton(onClick = logout, modifier = Modifier.fillMaxWidth()) { Text("Keluar dari Setup") }
        }
    }
}

@Composable
private fun SetupAction(title: String, detail: String, icon: androidx.compose.ui.graphics.vector.ImageVector, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(SETUP_CARD, RoundedCornerShape(16.dp)).clickable(onClick = click).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = SETUP_ACCENT, modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(detail, color = SETUP_MUTED, fontSize = 11.sp)
        }
        Text("›", color = SETUP_ACCENT, fontSize = 27.sp)
    }
}

@Composable
fun DiagnosticsScreen(baseUrl: String, token: String, localEntries: String, back: () -> Unit) {
    var remoteEntries by remember { mutableStateOf<List<JSONArrayEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("semua") }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    fun copy(text: String) {
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(context, "Log disalin", Toast.LENGTH_SHORT).show()
    }

    fun refresh() {
        if (baseUrl.isBlank() || token.isBlank()) {
            loadError = "Log server belum tersedia. Periksa koneksi dan sesi akun."
            return
        }
        scope.launch {
            loading = true
            loadError = ""
            try {
                val array = ControlCenterApi.diagnostics(baseUrl, token).optJSONArray("logs") ?: JSONArray()
                remoteEntries = (0 until array.length()).mapNotNull { i ->
                    val item = array.optJSONObject(i) ?: return@mapNotNull null
                    JSONArrayEntry(
                        formatServerTimestamp(item.optString("created_at")),
                        item.optString("level").ifBlank { "info" },
                        item.optString("source"),
                        item.optString("code"),
                        item.optString("operation"),
                        item.optString("message"),
                        item.optString("endpoint"),
                        item.optString("category", "sistem")
                    )
                }
            } catch (e: Exception) {
                loadError = e.message ?: "Gagal memuat log dari backend."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(baseUrl, token) {
        while (true) {
            refresh()
            kotlinx.coroutines.delay(15000)
        }
    }
    Column(Modifier.fillMaxSize().background(SETUP_BG)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.Default.ArrowBack, null) }
            Column(Modifier.weight(1f)) {
                Text("Log Diagnostik", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Ketuk log untuk menyalinnya", color = SETUP_MUTED, fontSize = 10.sp)
            }
            IconButton(onClick = { refresh() }, enabled = !loading) {
                Icon(Icons.Default.Refresh, "Muat ulang", tint = SETUP_ACCENT)
            }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (loadError.isNotBlank()) Text(loadError, color = Color(0xFFFFB4AB), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 17.dp, vertical = 6.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).background(SETUP_CARD, RoundedCornerShape(16.dp)).padding(4.dp)) {
            listOf("Semua", "Bot", "Sistem", "API", "Fatal").forEach { label ->
                val selected = filter == label.lowercase()
                Box(
                    Modifier.weight(1f).background(if (selected) SETUP_ACCENT else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable { filter = label.lowercase() }.padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White) }
            }
        }
        val shown = if (filter == "semua") remoteEntries else remoteEntries.filter { it.category == filter }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (localEntries.isNotBlank() && filter == "semua") {
                val local = localEntries.lines().filter { it.isNotBlank() }.asReversed()
                item { Text("LOG PERANGKAT", color = SETUP_ACCENT, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                items(local) { entry ->
                    Column(Modifier.fillMaxWidth().background(SETUP_CARD, RoundedCornerShape(12.dp)).clickable { copy(entry) }.padding(12.dp)) {
                        Text(entry, color = Color.White, fontSize = 11.sp)
                    }
                }
            }
            if (shown.isNotEmpty()) {
                item { Text("LOG BACKEND • ${shown.size} EVENT", color = SETUP_ACCENT, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                items(shown) { entry ->
                    val tint = when (entry.level.lowercase()) {
                        "error", "critical" -> Color(0xFFFF7777)
                        "warning", "warn" -> Color(0xFFFFB45C)
                        else -> Color(0xFF66DDB5)
                    }
                    val text = listOf(
                        "${entry.level.uppercase()} ${entry.createdAt}",
                        entry.message.ifBlank { entry.code },
                        listOf(entry.source, entry.operation, entry.code, entry.endpoint).filter { it.isNotBlank() }.joinToString(" • ")
                    ).joinToString("\n")
                    Column(Modifier.fillMaxWidth().background(SETUP_CARD, RoundedCornerShape(12.dp)).clickable { copy(text) }.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(entry.level.uppercase(), color = tint, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text(entry.createdAt, color = SETUP_MUTED, fontSize = 9.sp)
                        }
                        Text(entry.message.ifBlank { entry.code }, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(listOf(entry.source, entry.operation, entry.code).filter { it.isNotBlank() }.joinToString(" • "), color = SETUP_MUTED, fontSize = 9.sp)
                        if (entry.endpoint.isNotBlank()) Text(entry.endpoint, color = SETUP_MUTED, fontSize = 9.sp)
                    }
                }
            }
            if ((localEntries.isBlank() || filter != "semua") && shown.isEmpty() && loadError.isBlank() && !loading) {
                item { Text("Belum ada log diagnostik.", color = SETUP_MUTED, fontSize = 12.sp) }
            }
        }
    }
}

private data class JSONArrayEntry(
    val createdAt: String,
    val level: String,
    val source: String,
    val code: String,
    val operation: String,
    val message: String,
    val endpoint: String,
    val category: String
)

private data class ServerAccount(val id: String, val username: String, val displayName: String, val role: String, val active: Boolean)

@Composable
fun UserManagementScreen(baseUrl: String, token: String, isSetup: Boolean, setupPin: String, back: () -> Unit) {
    val scope = rememberCoroutineScope()
    var accounts by remember { mutableStateOf<List<ServerAccount>>(emptyList()) }
    var username by remember { mutableStateOf(kotlin.random.Random.nextInt(1000, 10000).toString()) }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("Pengurus") }
    var roleMenu by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var ownerExists by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<ServerAccount?>(null) }
    val filtered = accounts.filter { it.username.contains(searchQuery.trim(), ignoreCase = true) }
    val roles = listOf("Owner", "Pengurus", "Developer")

    fun load() {
        scope.launch {
            busy = true
            try {
                if (isSetup) ownerExists = ControlCenterApi.setupStatus(baseUrl).optBoolean("owner_exists")
                else {
                    val array = ControlCenterApi.accounts(baseUrl, token).optJSONArray("accounts") ?: JSONArray()
                    accounts = (0 until array.length()).mapNotNull { i ->
                        val a = array.optJSONObject(i) ?: return@mapNotNull null
                        ServerAccount(a.optString("id"), a.optString("username"), a.optString("display_name", a.optString("username")), a.optString("role"), a.optBoolean("active"))
                    }
                }
            } catch (e: Exception) { message = e.message ?: "Gagal memuat data server."; error = true }
            finally { busy = false }
        }
    }
    LaunchedEffect(baseUrl, token, isSetup) { load() }

    Column(Modifier.fillMaxSize().background(SETUP_BG)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.Default.ArrowBack, null) }
            Column(Modifier.weight(1f)) {
                Text(if (isSetup) "Buat Owner Pertama" else "Buat Akun", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Data akun tersimpan di backend server", color = SETUP_MUTED, fontSize = 11.sp)
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 17.dp, end = 17.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(Modifier.fillMaxWidth().background(SETUP_CARD, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isSetup) "Bootstrap Owner" else "Buat Akun Pengguna", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(if (isSetup) "Owner pertama hanya dapat dibuat satu kali." else "Username dilengkapi empat angka acak. Isi nama pengguna, password, dan role.", color = SETUP_MUTED, fontSize = 11.sp)
                    if (isSetup && ownerExists) {
                        Text("Owner pertama sudah dibuat. Keluar dari Setup lalu login dengan akun Owner.", color = Color(0xFF45D9A0), fontSize = 12.sp)
                    } else {
                        if (isSetup) OutlinedTextField(username, { username = it.filter { ch -> ch.isLetterOrDigit() }; message = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Username") }, supportingText = { Text("Username untuk Owner pertama.") })
                        if (!isSetup) OutlinedTextField(value = username, onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Username") }, supportingText = { Text("Username otomatis mengikuti nama pengguna dan mempertahankan 4 angka ID.") })
                        if (!isSetup) OutlinedTextField(displayName, { displayName = it; username = it.trim().lowercase().filter { ch -> ch.isLetterOrDigit() } + username.takeLast(4); message = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Nama Pengguna") })
                        OutlinedTextField(password, { password = it; message = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Password (minimal 8 karakter)") }, visualTransformation = PasswordVisualTransformation())
                        if (!isSetup) OutlinedTextField(confirmPassword, { confirmPassword = it; message = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Ulangi Password") }, visualTransformation = PasswordVisualTransformation())
                        if (!isSetup) {
                            Box {
                                OutlinedTextField(value = selectedRole, onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth().clickable { roleMenu = true }, label = { Text("Role") }, trailingIcon = { IconButton(onClick = { roleMenu = true }) { Icon(Icons.Default.ExpandMore, "Pilih role") } })
                                DropdownMenu(expanded = roleMenu, onDismissRequest = { roleMenu = false }) {
                                    roles.forEach { r -> DropdownMenuItem(text = { Text(when (r) { "Owner" -> "👑 Owner"; "Pengurus" -> "👤 Pengurus"; else -> "🖥️ Developer" }) }, onClick = { selectedRole = r; roleMenu = false }) }
                                }
                            }
                        }
                        Button(enabled = !busy && baseUrl.isNotBlank() && (if (isSetup) username.length in 7..32 else username.length in 4..32 && username.takeLast(4).all { it.isDigit() }) && password.length >= 8 && (isSetup || (displayName.isNotBlank() && password == confirmPassword)), onClick = {
                            scope.launch {
                                busy = true; message = ""; error = false
                                try {
                                    if (isSetup) {
                                        ControlCenterApi.bootstrap(baseUrl, setupPin, username.trim(), password)
                                        ownerExists = true
                                        message = "Owner berhasil dibuat di server. Keluar dari Setup untuk login."
                                    } else {
                                        ControlCenterApi.createAccount(baseUrl, token, username.trim(), displayName.trim(), password, selectedRole)
                                        message = "Akun berhasil dibuat di server."
                                        load()
                                    }
                                    username = kotlin.random.Random.nextInt(1000, 10000).toString(); displayName = ""; password = ""; confirmPassword = ""
                                } catch (e: Exception) { message = e.message ?: "Permintaan gagal."; error = true }
                                finally { busy = false }
                            }
                        }, modifier = Modifier.fillMaxWidth()) {
                            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else { Icon(Icons.Default.PersonAdd, null); Spacer(Modifier.width(8.dp)); Text(if (isSetup) "Buat Owner Pertama" else "Buat Akun") }
                        }
                    }
                    if (message.isNotBlank()) Text(message, color = if (error) Color(0xFFFF9A9A) else Color(0xFF45D9A0), fontSize = 11.sp)
                }
            }
            if (!isSetup) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Daftar Akun Pengguna", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            IconButton(onClick = { searchExpanded = !searchExpanded; if (!searchExpanded) searchQuery = "" }) {
                                Icon(if (searchExpanded) Icons.Default.Close else Icons.Default.Search, "Cari akun", tint = SETUP_ACCENT)
                            }
                        }
                        AnimatedVisibility(searchExpanded, enter = fadeIn(tween(180)) + expandVertically(tween(220)), exit = fadeOut(tween(120)) + shrinkVertically(tween(180))) {
                            OutlinedTextField(searchQuery, { searchQuery = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Cari nama pengguna") }, placeholder = { Text("Contoh: lisa") })
                        }
                    }
                }
                if (accounts.isEmpty()) item { Text(if (busy) "Memuat akun..." else "Belum ada akun.", color = SETUP_MUTED, fontSize = 11.sp) }
                else if (filtered.isEmpty()) item { Text("Tidak ada akun yang cocok dengan \"$searchQuery\".", color = SETUP_MUTED, fontSize = 11.sp) }
                else items(filtered, key = { it.id }) { a ->
                    var menu by remember(a.id) { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth().background(SETUP_CARD, RoundedCornerShape(13.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Cloud, null, tint = SETUP_ACCENT)
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) { Text(a.displayName.ifBlank { a.username }, fontWeight = FontWeight.SemiBold, fontSize = 14.sp); Text(a.username + " • " + a.role, color = SETUP_MUTED, fontSize = 11.sp) }
                        Box {
                            TextButton(onClick = { menu = true }) { Text(if (a.active) "Aktif" else "Nonaktif") }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem(text = { Text(if (a.active) "Nonaktifkan" else "Aktifkan") }, onClick = {
                                    menu = false
                                    scope.launch { try { ControlCenterApi.setActive(baseUrl, token, a.id, !a.active); load() } catch (e: Exception) { message = e.message ?: "Gagal."; error = true } }
                                })
                                DropdownMenuItem(text = { Text("Hapus akun", color = Color(0xFFFF9A9A)) }, onClick = { menu = false; deleteTarget = a })
                            }
                        }
                    }
                }
            }
        }
    }
    deleteTarget?.let { a ->
        AlertDialog(onDismissRequest = { deleteTarget = null }, title = { Text("Hapus akun?") }, text = { Text("Akun ${a.username} akan dihapus permanen dari server.") },
            confirmButton = { TextButton(onClick = {
                deleteTarget = null
                scope.launch { try { ControlCenterApi.deleteAccount(baseUrl, token, a.id); load() } catch (e: Exception) { message = e.message ?: "Gagal menghapus akun."; error = true } }
            }) { Text("Hapus", color = Color(0xFFFF9A9A)) } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Batal") } })
    }
}
