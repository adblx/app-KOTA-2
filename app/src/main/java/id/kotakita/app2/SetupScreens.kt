package id.kotakita.app2

import android.content.Context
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SETUP_BG = Color(0xFF090D18)
private val SETUP_CARD = Color(0xFF151F32)
private val SETUP_MUTED = Color(0xFF94A2BA)
private val SETUP_ACCENT = Color(0xFF42DDF4)

@Composable
fun SetupHome(openConnection: () -> Unit, openAccounts: () -> Unit, logout: () -> Unit) {
    Column(Modifier.fillMaxSize().background(SETUP_BG)) {
        Header("Konfigurasi Awal", "Siapkan koneksi dan akun KOTA KITA")
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SetupAction("Sambungan Aplikasi", "Atur alamat backend / API untuk aplikasi ini", Icons.Default.SettingsEthernet, openConnection)
            SetupAction("Pembuatan Akun Pengguna", "Buat akun Owner pertama atau akun pengguna lainnya", Icons.Default.PersonAdd, openAccounts)
            Spacer(Modifier.height(8.dp))
            Text("Mode Setup hanya memiliki akses ke dua pengaturan ini.", color = SETUP_MUTED, fontSize = 11.sp)
            OutlinedButton(onClick = logout, modifier = Modifier.fillMaxWidth()) { Text("Keluar dari Setup") }
        }
    }
}

@Composable
private fun SetupAction(title: String, detail: String, icon: androidx.compose.ui.graphics.vector.ImageVector, click: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(SETUP_CARD, RoundedCornerShape(16.dp)).clickable(onClick = click).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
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
fun UserManagementScreen(context: Context, back: () -> Unit) {
    var accounts by remember { mutableStateOf(LocalAccounts.all(context)) }
    var ownerExists by remember { mutableStateOf(LocalAccounts.ownerExists(context)) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedRole by remember(ownerExists) { mutableStateOf(if (ownerExists) "Admin" else "Owner") }
    var message by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val filteredAccounts = accounts.filter { it.username.contains(searchQuery.trim(), ignoreCase = true) }
    val roles = if (ownerExists) listOf("Admin", "Operator", "Viewer") else listOf("Owner")

    Column(Modifier.fillMaxSize().background(SETUP_BG)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.Default.ArrowBack, contentDescription = "Kembali") }
            Column(Modifier.weight(1f)) {
                Text("Manajemen Pengguna", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Buat akun dan tentukan hak akses", color = SETUP_MUTED, fontSize = 11.sp)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 17.dp, end = 17.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(Modifier.fillMaxWidth().background(SETUP_CARD, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (ownerExists) "Buat Akun Pengguna" else "Buat Akun Owner Pertama", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        if (ownerExists) "Akun Owner sudah tersedia. Buat akun Admin, Operator, atau Viewer."
                        else "Belum ada Owner. Buat akun Owner di sini untuk menjadi pemilik utama aplikasi.",
                        color = SETUP_MUTED, fontSize = 11.sp
                    )
                    OutlinedTextField(username, { username = it; message = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Username") })
                    OutlinedTextField(password, { password = it; message = "" }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Password (minimal 8 karakter)") }, visualTransformation = PasswordVisualTransformation())
                    Text("ROLE AKUN", color = SETUP_MUTED, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        roles.forEach { role ->
                            FilterChip(selected = selectedRole == role, onClick = { selectedRole = role }, label = { Text(role, fontSize = 10.sp) })
                        }
                    }
                    Button(
                        onClick = {
                            val result = LocalAccounts.create(context, username, password, selectedRole)
                            if (result == null) {
                                message = "Akun $selectedRole berhasil dibuat di perangkat ini."
                                error = false
                                username = ""
                                password = ""
                                accounts = LocalAccounts.all(context)
                                ownerExists = LocalAccounts.ownerExists(context)
                                selectedRole = if (ownerExists) "Admin" else "Owner"
                            } else {
                                message = result
                                error = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Icon(Icons.Default.PersonAdd, null); Spacer(Modifier.width(8.dp)); Text("Buat Akun") }
                    if (message.isNotBlank()) Text(message, color = if (error) Color(0xFFFF9A9A) else Color(0xFF45D9A0), fontSize = 11.sp)
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 5.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Daftar Akun Pengguna", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) searchQuery = ""
                        }) {
                            Icon(
                                if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = if (searchExpanded) "Tutup pencarian" else "Cari akun",
                                tint = SETUP_ACCENT
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = searchExpanded,
                        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Cari nama pengguna") },
                            placeholder = { Text("Contoh: lisa") },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Hapus pencarian")
                                    }
                                }
                            }
                        )
                    }
                }
            }
            if (accounts.isEmpty()) {
                item { Text("Belum ada akun. Buat Owner pertama untuk memulai.", color = SETUP_MUTED, fontSize = 11.sp) }
            } else if (filteredAccounts.isEmpty()) {
                item { Text("Tidak ada akun yang cocok dengan \"$searchQuery\".", color = SETUP_MUTED, fontSize = 11.sp) }
            } else {
                items(filteredAccounts) { account ->
                    Row(Modifier.fillMaxWidth().background(SETUP_CARD, RoundedCornerShape(13.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Cloud, null, tint = SETUP_ACCENT)
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(account.username, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(account.role, color = SETUP_MUTED, fontSize = 10.sp)
                        }
                        if (account.role == "Owner") Text("UTAMA", color = SETUP_ACCENT, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Text("Catatan: akun saat ini disimpan lokal dengan password yang di-hash. Setelah backend Wispbyte tersedia, penyimpanan ini dipindahkan ke database server.", color = SETUP_MUTED, fontSize = 10.sp, lineHeight = 15.sp)
            }
        }
    }
}
