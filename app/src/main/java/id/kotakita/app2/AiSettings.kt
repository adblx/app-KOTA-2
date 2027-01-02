package id.kotakita.app2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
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
import org.json.JSONObject

private val AI_CARD = Color(0xFF191C3D)
private val AI_MUTED = Color(0xFFA4A8DA)
private const val AI_PATH = "/api/v1/ai"

private fun JSONObject.items(name: String): List<JSONObject> =
    optJSONArray(name)?.let { array -> (0 until array.length()).map { array.getJSONObject(it) } } ?: emptyList()

@Composable
private fun AiCard(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(AI_CARD, RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
fun AiSettings(baseUrl: String, token: String) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var state by remember { mutableStateOf<JSONObject?>(null) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }

    fun send(path: String, method: String, body: JSONObject?, done: String) = scope.launch {
        busy = true
        try {
            state = ControlCenterApi.request(baseUrl, path, method, body, token)
            version++
            message = done
        } catch (e: Exception) { message = e.message ?: "Permintaan gagal." }
        finally { busy = false }
    }
    LaunchedEffect(baseUrl, token) { send(AI_PATH, "GET", null, "") }

    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (message.isNotBlank()) SelectionContainer { Text(message, color = Color(0xFFFFD98A), fontSize = 12.sp) }
    val current = state ?: return
    val providers = current.items("providers")
    val ids = providers.map { it.getString("id") }

    AiCard {
        Text("AI utama tiap bot", fontWeight = FontWeight.Bold)
        Text("Kalau AI utama gagal, bot pindah ke AI aktif berikutnya.", color = AI_MUTED, fontSize = 11.sp)
        current.items("bots").forEach { bot ->
            var open by remember { mutableStateOf(false) }
            val primary = bot.optString("primary")
            Text(bot.getString("name"), color = AI_MUTED, fontSize = 11.sp)
            Box {
                OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                    Text(providers.firstOrNull { it.getString("id") == primary }?.getString("name") ?: "Ikuti urutan", Modifier.weight(1f))
                    Icon(Icons.Default.ExpandMore, null)
                }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    (listOf("" to "Ikuti urutan") + providers.map { it.getString("id") to it.getString("name") }).forEach { (id, name) ->
                        DropdownMenuItem(text = { Text(name) }, onClick = {
                            open = false
                            send(AI_PATH, "PUT", JSONObject().put("primary", JSONObject().put(bot.getString("id"), id)), "Tersimpan.")
                        })
                    }
                }
            }
        }
    }

    providers.forEachIndexed { index, provider ->
        val id = provider.getString("id")
        key(id, version) {
            var apiKey by remember { mutableStateOf("") }
            var account by remember { mutableStateOf("") }
            var result by remember { mutableStateOf("") }
            var confirmDelete by remember { mutableStateOf(false) }
            val custom = provider.optBoolean("custom")
            AiCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${index + 1}. ${provider.getString("name")}", fontWeight = FontWeight.Bold)
                        Text(provider.getString("model"), color = AI_MUTED, fontSize = 11.sp)
                    }
                    Switch(provider.optBoolean("enabled"), enabled = !busy, onCheckedChange = { on ->
                        val disabled = providers.filter { !it.optBoolean("enabled") }.map { it.getString("id") }
                        val next = if (on) disabled - id else disabled + id
                        send(AI_PATH, "PUT", JSONObject().put("disabled", JSONArray(next)), "Tersimpan.")
                    })
                }
                if (custom) Text(provider.optString("base_url"), color = AI_MUTED, fontSize = 11.sp)
                OutlinedTextField(apiKey, { apiKey = it.trim() }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    label = { Text("Kunci API: " + provider.optString("key_hint").ifBlank { "belum diisi" }) })
                if (id == "cloudflare") OutlinedTextField(account, { account = it.trim() }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Account ID: " + provider.optString("account_hint").ifBlank { "belum diisi" }) })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = !busy && (apiKey.isNotBlank() || account.isNotBlank()), modifier = Modifier.weight(1f), onClick = {
                        send("$AI_PATH/providers/$id", "PUT", JSONObject().put("key", apiKey).put("account_id", account), "Tersimpan ke .env.")
                    }) { Text("Simpan") }
                    OutlinedButton(enabled = !busy, modifier = Modifier.weight(1f), onClick = {
                        scope.launch {
                            busy = true
                            result = try {
                                val response = ControlCenterApi.request(baseUrl, "$AI_PATH/providers/$id/test", "POST", JSONObject(), token)
                                (if (response.optBoolean("working")) "Berhasil. " else "Gagal: ") + response.optString("detail")
                            } catch (e: Exception) { "Gagal: ${e.message}" }
                            busy = false
                        }
                    }) { Text("Tes") }
                }
                if (result.isNotBlank()) {
                    SelectionContainer {
                        Text(result, fontSize = 11.sp,
                            color = if (result.startsWith("Berhasil")) Color(0xFF66DDB5) else Color(0xFFFFA0A0))
                    }
                    TextButton(onClick = { clipboard.setText(AnnotatedString("${provider.getString("name")}: $result")) }) { Text("Salin pesan") }
                }
                Row {
                    TextButton(enabled = !busy && index > 0, onClick = {
                        val order = ids.toMutableList().apply { add(index - 1, removeAt(index)) }
                        send(AI_PATH, "PUT", JSONObject().put("order", JSONArray(order)), "Urutan diubah.")
                    }) { Text("Naikkan") }
                    Spacer(Modifier.weight(1f))
                    TextButton(enabled = !busy, onClick = { confirmDelete = true }) {
                        Text(if (custom) "Hapus AI" else "Hapus kunci", color = Color(0xFFFF9090))
                    }
                }
            }
            if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false },
                title = { Text(if (custom) "Hapus AI ini?" else "Hapus kunci API?") },
                text = { Text("Kunci dihapus dari .env di server.") },
                confirmButton = { TextButton(onClick = {
                    confirmDelete = false
                    send("$AI_PATH/providers/$id", "DELETE", null, "Dihapus.")
                }) { Text("Hapus") } },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } })
        }
    }

    key(version) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        var model by remember { mutableStateOf("") }
        var apiKey by remember { mutableStateOf("") }
        var open by remember { mutableStateOf(false) }
        AiCard {
            TextButton(onClick = { open = !open }) { Text(if (open) "Batal tambah AI" else "+ Tambah AI") }
            if (open) {
                Text("Layanan di luar tiga bawaan bisa BERBAYAR dan ditagih ke akun Anda. Hanya layanan yang kompatibel dengan format OpenAI.",
                    color = Color(0xFFFFD98A), fontSize = 11.sp)
                OutlinedTextField(name, { name = it }, label = { Text("Nama") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(url, { url = it.trim() }, label = { Text("Alamat API, contoh https://.../v1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(model, { model = it.trim() }, label = { Text("Nama model") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(apiKey, { apiKey = it.trim() }, label = { Text("Kunci API") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Button(enabled = !busy && listOf(name, url, model, apiKey).all { it.isNotBlank() }, modifier = Modifier.fillMaxWidth(), onClick = {
                    send("$AI_PATH/providers", "POST",
                        JSONObject().put("name", name).put("base_url", url).put("model", model).put("key", apiKey), "AI ditambahkan.")
                }) { Text("Tambahkan") }
            }
        }
    }
}
