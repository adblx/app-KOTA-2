package id.kotakita.app2

import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer

private val PAGE_BG = Color(0xFF080A1D)
private val PAGE_CARD = Color(0xFF191C3D)
private val PAGE_MUTED = Color(0xFFA4A8DA)
private const val MAX_MEDIA = 4 * 1024 * 1024
private const val CAMAT_PATH = "/api/v1/settings/bots/pak_camat"
private const val SETTINGS_PATH = "/api/v1/settings/bots"

@Composable
private fun Picker(label: String, value: String, options: List<Pair<String, String>>, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        Text(label, color = PAGE_MUTED, fontSize = 11.sp)
        Box {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Text(value, Modifier.weight(1f), color = Color.White)
                Icon(Icons.Default.ExpandMore, null)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { (id, name) ->
                    DropdownMenuItem(text = { Text(name) }, onClick = { open = false; onPick(id) })
                }
            }
        }
    }
}

/** Menampilkan gambar/GIF; GIF bergerak pada Android 9 ke atas. */
@Composable
private fun MediaPreview(bytes: ByteArray) {
    val ratio = remember(bytes) {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outHeight > 0) bounds.outWidth.toFloat() / bounds.outHeight else 16f / 9f
    }
    AndroidView(
        modifier = Modifier.fillMaxWidth().aspectRatio(ratio),
        factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
        update = { view ->
            if (view.tag !== bytes) {
                view.tag = bytes
                if (Build.VERSION.SDK_INT >= 28) {
                    runCatching { ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) }
                        .onSuccess { view.setImageDrawable(it); (it as? Animatable)?.start() }
                } else {
                    view.setImageBitmap(android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
                }
            }
        }
    )
}

/** Membaca gambar/GIF pilihan pengguna sebagai Base64. */
private suspend fun readMedia(context: android.content.Context, uri: Uri): String = withContext(Dispatchers.IO) {
    context.contentResolver.openInputStream(uri)!!.use { input ->
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(65536)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            require(output.size() <= MAX_MEDIA) { "Ukuran gambar/GIF maksimal 4 MB." }
        }
        Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }
}

@Composable
private fun FeatureForm(baseUrl: String, token: String, path: String, feature: JSONObject, onSaved: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val id = feature.getString("id")
    val fields = remember(id) {
        feature.getJSONArray("fields").let { array -> (0 until array.length()).map { array.getJSONObject(it) } }
    }
    val values = remember(id) {
        mutableStateMapOf<String, Any>().apply { fields.forEach { put(it.getString("key"), it.get("value")) } }
    }
    var newMedia by remember(id) { mutableStateOf<String?>(null) } // null = tidak diubah, "" = dihapus
    var savedMedia by remember(id) { mutableStateOf(feature.optBoolean("saved_media")) }
    var preview by remember(id) { mutableStateOf<ByteArray?>(null) }
    var previewText by remember(id) { mutableStateOf("") }
    var previewStatus by remember(id) { mutableStateOf("") }
    var message by remember(id) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching { readMedia(context, uri)
            }.onSuccess { newMedia = it; message = "Belum disimpan." }
                .onFailure { message = it.message ?: "File tidak dapat dibaca." }
        }
    }

    // Preview digambar server, diperbarui setiap isian atau gambar berubah.
    if (feature.optBoolean("preview")) LaunchedEffect(id, values.toMap(), newMedia) {
        delay(700)
        previewStatus = "Memuat preview..."
        try {
            val body = JSONObject().put("values", JSONObject(values.toMap()))
            newMedia?.let { body.put("media", it) }
            val result = ControlCenterApi.request(baseUrl, "$path/$id/preview", "POST", body, token)
            previewText = result.optString("text").replace("**", "")
            val image = result.optString("image")
            preview = if (image.isBlank()) null else Base64.decode(image, Base64.DEFAULT)
            previewStatus = ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            preview = null
            previewStatus = e.message ?: "Preview gagal dibuat."
        }
    }

    Text(feature.getString("hint"), color = PAGE_MUTED, fontSize = 11.sp)
    fields.forEach { field ->
        val key = field.getString("key")
        if (field.getString("type") == "toggle") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(field.getString("label"), Modifier.weight(1f))
                Switch(checked = values[key] as Boolean, onCheckedChange = { values[key] = it })
            }
        } else if (field.has("options")) {
            val options = field.getJSONArray("options").let { array ->
                (0 until array.length()).map { array.getJSONObject(it).let { item -> item.getString("id") to item.getString("name") } }
            }
            Picker(field.getString("label"), options.firstOrNull { it.first == values[key] }?.second ?: "Pilih channel", options) {
                values[key] = it; message = ""
            }
            if (options.isEmpty()) Text("Daftar channel muncul setelah Pak Camat online.", color = PAGE_MUTED, fontSize = 11.sp)
        } else {
            val multiline = field.getString("type") == "multiline"
            OutlinedTextField(
                value = values[key] as String, onValueChange = { values[key] = it; message = "" },
                label = { Text(field.getString("label")) }, modifier = Modifier.fillMaxWidth(),
                singleLine = !multiline, minLines = if (multiline) 4 else 1
            )
        }
    }
    if (feature.getBoolean("has_media")) {
        val hasImage = newMedia?.isNotBlank() ?: savedMedia
        Text(feature.optString("media_hint"), color = PAGE_MUTED, fontSize = 11.sp)
        OutlinedButton(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
            Text(if (hasImage) "Ganti Gambar" else "Tambah Gambar")
        }
        if (hasImage) TextButton(onClick = { newMedia = ""; message = "Belum disimpan." }) { Text("Hapus gambar") }
    }
    if (feature.optBoolean("preview")) {
        Text("Preview", fontWeight = FontWeight.Bold)
        Column(Modifier.fillMaxWidth().background(PAGE_CARD, RoundedCornerShape(14.dp)).padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (previewText.isNotBlank()) Text(previewText, fontSize = 13.sp)
            preview?.let { MediaPreview(it) }
            if (previewStatus.isNotBlank()) Text(previewStatus, color = PAGE_MUTED, fontSize = 11.sp)
        }
    }
    Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
        scope.launch {
            busy = true
            try {
                val body = JSONObject().put("values", JSONObject(values.toMap()))
                newMedia?.let { body.put("media", it) }
                ControlCenterApi.request(baseUrl, "$path/$id", "PUT", body, token)
                newMedia?.let { savedMedia = it.isNotBlank() }
                newMedia = null
                message = "Tersimpan di server."
                onSaved()
            } catch (e: Exception) {
                message = e.message ?: "Gagal menyimpan."
            } finally { busy = false }
        }
    }) { Text(if (busy) "Menyimpan..." else "Simpan") }
    if (message.isNotBlank()) SelectionContainer { Text(message, color = PAGE_MUTED, fontSize = 12.sp) }
    if (id == "harian") {
        OutlinedButton(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            scope.launch {
                busy = true
                message = "AI Marketing sedang menulis..."
                message = try {
                    ControlCenterApi.request(baseUrl, "/api/v1/marketing/daily", "POST", JSONObject(), token).getString("message")
                } catch (e: Exception) { e.message ?: "Gagal membuat postingan." }
                busy = false
            }
        }) { Text("Buat postingan sekarang") }
        Text("Tombol ini memakai pengaturan yang sudah disimpan.", color = PAGE_MUTED, fontSize = 11.sp)
    }
}

/** Pesan Owner yang dikirim ke channel oleh AI Marketing. */
@Composable
private fun ManagerSendForm(baseUrl: String, token: String) {
    val scope = rememberCoroutineScope()
    var channels by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    var sent by remember { mutableStateOf(emptyList<JSONObject>()) }
    var channel by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }

    suspend fun load() {
        try {
            val response = ControlCenterApi.request(baseUrl, "/api/v1/manager/send", token = token)
            val list = response.getJSONArray("channels")
            channels = (0 until list.length()).map { list.getJSONObject(it).let { c -> c.getString("id") to "#" + c.getString("name") } }
            val history = response.getJSONArray("sent")
            sent = (0 until history.length()).map { history.getJSONObject(it) }
        } catch (e: Exception) { message = e.message ?: "Data tidak dapat dimuat." }
    }
    LaunchedEffect(baseUrl, token) { load() }

    fun run(path: String, body: JSONObject, done: (JSONObject) -> Unit) = scope.launch {
        busy = true
        message = ""
        try {
            done(ControlCenterApi.request(baseUrl, path, "POST", body, token))
        } catch (e: Exception) { message = e.message ?: "Permintaan gagal." }
        finally { busy = false }
    }

    Picker("Channel tujuan", channels.firstOrNull { it.first == channel }?.second ?: "Pilih channel", channels) { channel = it }
    OutlinedTextField(text, { text = it.take(1900) }, label = { Text("Isi pesan") }, minLines = 5, modifier = Modifier.fillMaxWidth())
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    OutlinedButton(enabled = !busy && text.trim().length >= 5, modifier = Modifier.fillMaxWidth(), onClick = {
        run("/api/v1/manager/preview", JSONObject().put("text", text)) {
            text = it.getString("text")
            message = "Sudah dirapikan AI. Periksa dan ubah bila perlu."
        }
    }) { Text("Rapikan dengan AI") }
    Button(enabled = !busy && channel.isNotBlank() && text.isNotBlank(), modifier = Modifier.fillMaxWidth(),
        onClick = { confirm = true }) { Text("Kirim") }
    Text("Pesan terbit persis seperti yang tertulis di kotak di atas.", color = PAGE_MUTED, fontSize = 11.sp)
    if (message.isNotBlank()) SelectionContainer { Text(message, color = Color(0xFFFFD98A), fontSize = 12.sp) }
    if (sent.isNotEmpty()) {
        Text("Kiriman terakhir", fontWeight = FontWeight.Bold)
        sent.forEach { item ->
            val status = when (item.optString("status")) { "COMPLETED" -> "Terkirim"; "FAILED" -> "Gagal"; else -> "Menunggu" }
            Text("$status • ${formatServerTimestamp(item.optString("created_at"))}", fontSize = 12.sp)
            if (item.optString("status") == "FAILED") SelectionContainer {
                Text(item.optString("result"), color = Color(0xFFFFA0A0), fontSize = 11.sp)
            }
        }
        TextButton(onClick = { scope.launch { load() } }) { Text("Muat ulang status") }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Kirim pesan ini?") }, text = { Text(text) },
        confirmButton = { TextButton(onClick = {
            confirm = false
            run("/api/v1/manager/send", JSONObject().put("channel_id", channel).put("text", text)) {
                message = it.getString("message")
                text = ""
                scope.launch { kotlinx.coroutines.delay(20000); load() }
            }
        }) { Text("Kirim") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } })
}

/** Membuat beberapa role sekaligus dengan permission yang sama. */
@Composable
private fun RoleBatchForm(baseUrl: String, token: String, feature: JSONObject) {
    val scope = rememberCoroutineScope()
    val permissions = remember {
        feature.getJSONArray("permissions").let { array -> (0 until array.length()).map { array.getJSONObject(it) } }
    }
    var names by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    var history by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val list = names.lines().map { it.trim() }.filter { it.isNotBlank() }.distinct()

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val jobs = ControlCenterApi.request(baseUrl, "$CAMAT_PATH/role-jobs", token = token).getJSONArray("jobs")
                history = (0 until jobs.length()).joinToString("\n\n") {
                    val job = jobs.getJSONObject(it)
                    formatServerTimestamp(job.getString("created_at")) + " • " + job.getString("status") + "\n" + job.getString("result")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                history = e.message ?: "Riwayat tidak dapat dimuat."
            }
            delay(5000)
        }
    }

    Text(feature.getString("hint"), color = PAGE_MUTED, fontSize = 11.sp)
    OutlinedTextField(names, { names = it; message = "" }, label = { Text("Nama role (satu per baris)") },
        modifier = Modifier.fillMaxWidth(), minLines = 4)
    Text("Permission", fontWeight = FontWeight.Bold)
    permissions.forEach { permission ->
        val key = permission.getString("key")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = key in selected, onCheckedChange = { if (it) selected.add(key) else selected.remove(key) })
            Text(permission.getString("label"), fontSize = 13.sp)
        }
    }
    Button(enabled = !busy && list.isNotEmpty(), onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) {
        Text("Buat ${list.size} Role")
    }
    if (message.isNotBlank()) Text(message, color = PAGE_MUTED, fontSize = 12.sp)
    if (history.isNotBlank()) Text(history, color = PAGE_MUTED, fontSize = 11.sp)
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Buat ${list.size} role di Discord?") },
        text = { Text(list.joinToString(", ") + "\n\n${selected.size} permission untuk setiap role.") },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } },
        confirmButton = {
            TextButton(onClick = {
                confirm = false
                scope.launch {
                    busy = true
                    try {
                        val body = JSONObject().put("names", JSONArray(list)).put("permissions", JSONArray(selected.toList()))
                        ControlCenterApi.request(baseUrl, "$CAMAT_PATH/role-jobs", "POST", body, token)
                        names = ""
                        message = "Dikirim ke Pak Camat."
                    } catch (e: Exception) {
                        message = e.message ?: "Gagal mengirim."
                    } finally { busy = false }
                }
            }) { Text("Buat") }
        }
    )
}

/** Bantuan tag yang bisa dibuka dan ditutup di bawah isi pesan. */
@Composable
private fun MessageHelp() {
    var open by remember { mutableStateOf(false) }
    Column {
        Row(Modifier.clickable { open = !open }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Butuh bantuan tulis pesan?", color = Color(0xFFC993BE), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Icon(if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore, if (open) "Tutup" else "Buka",
                tint = Color(0xFFC993BE))
        }
        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.fillMaxWidth().background(PAGE_CARD, RoundedCornerShape(12.dp)).padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HelpItem("Tag role", "Nama harus sama persis dengan nama role di Discord, termasuk emojinya.",
                    "@👮🏻‍♂️ Satpol")
                HelpItem("Link channel", "Pakai ID channel, bukan namanya. Di Discord tampil sebagai nama channel yang bisa diklik.",
                    "<#123456789012345678>")
                HelpItem("Tag member", "Pakai ID member, bukan namanya.", "<@123456789012345678>")
                Text("Cara ambil ID: di Discord aktifkan Pengaturan → Lanjutan → Mode Pengembang. " +
                    "Lalu tekan lama nama channel atau member, pilih Salin ID.", color = PAGE_MUTED, fontSize = 11.sp)
                Text("Hanya berlaku di isi pesan. Preview menampilkan teks asli, dan tag tidak membunyikan notifikasi.",
                    color = PAGE_MUTED, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun HelpItem(title: String, explanation: String, example: String) {
    Column {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(explanation, color = PAGE_MUTED, fontSize = 11.sp)
        SelectionContainer { Text("Contoh: $example", fontSize = 12.sp) }
    }
}

private val EMBED_COLORS = listOf("#5865F2", "#57F287", "#FEE75C", "#ED4245", "#EB459E", "#FFFFFF")

/** Isi satu tombol di bawah pesan embed. */
private data class ButtonDraft(
    val label: String = "",
    val style: String = "blue",
    val action: String = "reply",
    val text: String = "",
    val url: String = "",
    val roles: List<String> = emptyList(),
    val channelId: String = "",
    val children: List<ButtonDraft> = emptyList(), // tombol lanjutan di bawah balasan
) {
    val complete: Boolean get() = label.isNotBlank() && when (action) {
        "reply" -> text.isNotBlank() && children.all { it.complete }
        "link" -> url.startsWith("https://") || url.startsWith("http://")
        "role_add" -> roles.isNotEmpty() && channelId.isNotBlank()
        else -> true
    }

    fun toJson(): JSONObject = JSONObject().put("label", label).put("style", style).put("action", action)
        .put("text", text).put("url", url).put("roles", org.json.JSONArray(roles)).put("channel_id", channelId)
        .put("buttons", org.json.JSONArray(if (action == "reply") children.map { it.toJson() } else emptyList<JSONObject>()))

    companion object {
        fun from(item: JSONObject): ButtonDraft {
            val roles = item.optJSONArray("roles")
            return ButtonDraft(item.optString("label"), item.optString("style", "blue"), item.optString("action"),
                item.optString("text"), item.optString("url"),
                if (roles == null) emptyList() else (0 until roles.length()).map { roles.getString(it) },
                item.optString("channel_id"),
                item.optJSONArray("buttons")?.let { list -> (0 until list.length()).map { from(list.getJSONObject(it)) } }
                    ?: emptyList())
        }
    }
}

private val BUTTON_ACTIONS = listOf("reply" to "Balasan pribadi", "role_add" to "Pasang role (perlu verifikasi)",
    "role_remove" to "Lepas role", "link" to "Buka link")
private val BUTTON_STYLES = listOf("blue" to "#5865F2", "grey" to "#4E5058", "green" to "#248046", "red" to "#DA373C")

@Composable
private fun ButtonsEditor(
    buttons: List<ButtonDraft>, channels: List<Pair<String, String>>, roles: List<Pair<String, String>>,
    nested: Boolean = false,
    onChange: (List<ButtonDraft>) -> Unit,
) {
    Text(if (nested) "Tombol lanjutan (muncul setelah balasan)" else "Tombol", fontWeight = FontWeight.Bold,
        fontSize = if (nested) 12.sp else 16.sp)
    buttons.forEachIndexed { index, button ->
        fun update(value: ButtonDraft) = onChange(buttons.mapIndexed { i, old -> if (i == index) value else old })
        Column(Modifier.fillMaxWidth().background(if (nested) PAGE_BG else PAGE_CARD, RoundedCornerShape(12.dp)).padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${if (nested) "Pilihan" else "Tombol"} ${index + 1}", Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = { onChange(buttons.filterIndexed { i, _ -> i != index }) }) { Text("Hapus") }
            }
            OutlinedTextField(button.label, { update(button.copy(label = it.take(80))) }, label = { Text("Teks tombol") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            Picker("Fungsi", BUTTON_ACTIONS.firstOrNull { it.first == button.action }?.second ?: "Pilih fungsi",
                BUTTON_ACTIONS) { update(button.copy(action = it)) }
            if (button.action != "link") Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BUTTON_STYLES.forEach { (name, hex) ->
                    Box(Modifier.size(32.dp).background(hexColor(hex), RoundedCornerShape(16.dp))
                        .clickable { update(button.copy(style = name)) }, contentAlignment = Alignment.Center) {
                        if (button.style == name) Icon(Icons.Default.Check, "Dipilih", tint = Color.White)
                    }
                }
            }
            when (button.action) {
                "reply" -> {
                    OutlinedTextField(button.text, { update(button.copy(text = it.take(1800))) },
                        label = { Text("Isi balasan") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    if (!nested) ButtonsEditor(button.children, channels, roles, nested = true) {
                        update(button.copy(children = it))
                    }
                }
                "link" -> OutlinedTextField(button.url, { update(button.copy(url = it.trim())) },
                    label = { Text("Alamat link (https://...)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                "role_add" -> {
                    Picker("Channel verifikasi", channels.firstOrNull { it.first == button.channelId }?.second
                        ?: "Pilih channel khusus staf", channels) { update(button.copy(channelId = it)) }
                    Text("Role yang boleh diminta", color = PAGE_MUTED, fontSize = 11.sp)
                    if (roles.isEmpty()) Text("Daftar role muncul setelah Pak Camat online.", color = PAGE_MUTED, fontSize = 11.sp)
                    roles.forEach { (id, name) ->
                        fun toggle() = update(button.copy(roles = if (id in button.roles) button.roles - id else button.roles + id))
                        Row(Modifier.fillMaxWidth().clickable { toggle() }, verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = id in button.roles, onCheckedChange = { toggle() })
                            Text(name, fontSize = 13.sp)
                        }
                    }
                }
                "role_remove" -> Text("Member memilih dari role miliknya. Role staf, role kasus, dan role " +
                    "ber-izin moderasi tidak bisa dilepas.", color = PAGE_MUTED, fontSize = 11.sp)
            }
        }
    }
    OutlinedButton(enabled = buttons.size < 25, onClick = { onChange(buttons + ButtonDraft()) },
        modifier = Modifier.fillMaxWidth()) { Text(if (nested) "Tambah Pilihan" else "Tambah Tombol") }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, fontSize = 13.sp)
    }
}

/** Menyusun pesan lalu meminta Pak Camat mengirimnya, atau mengedit pesan lewat link. */
@Composable
private fun EmbedForm(baseUrl: String, token: String, feature: JSONObject, editMode: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var channels by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    var channelId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var footer by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(EMBED_COLORS.first()) }
    var media by remember { mutableStateOf("") }
    var useEmbed by remember { mutableStateOf(true) }
    var overlay by remember { mutableStateOf("") }
    var rendered by remember { mutableStateOf<ByteArray?>(null) }
    var renderStatus by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var loadedLink by remember { mutableStateOf("") } // link pesan yang isinya sedang diedit
    var oldImage by remember { mutableStateOf<ByteArray?>(null) }
    var keepImage by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") } // notif sukses, hilang setelah 3 detik
    var message by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("") } // ikon footer baru
    var oldIcon by remember { mutableStateOf<ByteArray?>(null) }
    var keepIcon by remember { mutableStateOf(false) }
    val hasIcon = icon.isNotBlank() || keepIcon
    val iconBitmap = remember(icon, oldIcon, keepIcon) {
        val data = if (icon.isNotBlank()) Base64.decode(icon, Base64.DEFAULT) else if (keepIcon) oldIcon else null
        data?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching { readMedia(context, uri) }
                .onSuccess { icon = it; message = "" }
                .onFailure { message = it.message ?: "File tidak dapat dibaca." }
        }
    }
    var roles by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    var buttons by remember { mutableStateOf(emptyList<ButtonDraft>()) }
    var buttonsLocked by remember { mutableStateOf(false) } // pesan punya tombol dari fitur lain
    var voting by remember { mutableStateOf(false) }
    var useThread by remember { mutableStateOf(false) }
    var threadName by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val extrasComplete = (!useEmbed || buttons.all { it.complete }) && (editMode || !useThread || threadName.isNotBlank())
    val channelName = channels.firstOrNull { it.first == channelId }?.second
    val validColor = Regex("#[0-9a-fA-F]{6}").matches(color)
    val plainBytes = remember(media) { if (media.isBlank()) null else Base64.decode(media, Base64.DEFAULT) }
    val bytes = when {
        media.isBlank() -> if (keepImage) oldImage else null
        overlay.isBlank() -> plainBytes
        else -> rendered
    }
    val hasImage = media.isNotBlank() || keepImage
    val hasText = if (useEmbed) title.isNotBlank() || description.isNotBlank() else description.isNotBlank()
    val fits = useEmbed || description.length <= 2000
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching { readMedia(context, uri) }
                .onSuccess { media = it; message = "" }
                .onFailure { message = it.message ?: "File tidak dapat dibaca." }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val info = ControlCenterApi.request(baseUrl, "$CAMAT_PATH/embed", token = token)
                info.optJSONArray("roles")?.let { found ->
                    roles = (0 until found.length()).map {
                        found.getJSONObject(it).getString("id") to found.getJSONObject(it).getString("name")
                    }
                }
                val list = info.getJSONArray("channels")
                channels = (0 until list.length()).map {
                    val item = list.getJSONObject(it)
                    val category = item.getString("category")
                    item.getString("id") to "#" + item.getString("name") + if (category.isBlank()) "" else " • $category"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = e.message ?: "Daftar channel tidak dapat dimuat."
            }
            delay(5000)
        }
    }
    LaunchedEffect(notice) {
        if (notice.isNotBlank()) {
            delay(3000)
            notice = ""
        }
    }

    /** Menunggu Pak Camat selesai; melempar galat bila gagal. */
    suspend fun waitJob(id: Int): JSONObject {
        repeat(40) {
            delay(1500)
            val job = ControlCenterApi.request(baseUrl, "$CAMAT_PATH/embed/jobs/$id", token = token)
            when (job.getString("status")) {
                "SELESAI" -> return job
                "GAGAL", "BATAL" -> throw IllegalStateException(job.getString("result"))
            }
        }
        throw IllegalStateException("Pak Camat belum merespons. Cek halaman Notifikasi nanti.")
    }

    fun loadMessage() {
        scope.launch {
            busy = true
            loadedLink = ""; message = "Memuat pesan..."
            try {
                val target = link.trim()
                val id = ControlCenterApi.request(baseUrl, "$CAMAT_PATH/embed/load", "POST",
                    JSONObject().put("message_link", target), token).getInt("id")
                val job = waitJob(id)
                val data = job.getJSONObject("message")
                useEmbed = data.getBoolean("embed")
                title = data.getString("title")
                description = data.getString("description")
                footer = data.getString("footer")
                color = data.getString("color")
                keepImage = data.getBoolean("has_image")
                oldImage = job.optString("image").takeIf { it.isNotBlank() }?.let { Base64.decode(it, Base64.DEFAULT) }
                media = ""; overlay = ""; icon = ""
                keepIcon = data.getBoolean("has_footer_icon")
                oldIcon = data.optString("footer_icon").takeIf { it.isNotBlank() }?.let { Base64.decode(it, Base64.DEFAULT) }
                val found = data.optJSONArray("buttons")
                buttons = if (found == null) emptyList()
                    else (0 until found.length()).map { ButtonDraft.from(found.getJSONObject(it)) }
                buttonsLocked = data.optBoolean("buttons_locked")
                loadedLink = target; message = ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = e.message ?: "Pesan tidak dapat dimuat."
            } finally { busy = false }
        }
    }

    // Tulisan neon digambar server, sama persis dengan yang akan dikirim.
    LaunchedEffect(media, overlay) {
        rendered = null
        renderStatus = ""
        if (media.isBlank() || overlay.isBlank()) return@LaunchedEffect
        delay(700)
        renderStatus = "Memuat preview..."
        try {
            val body = JSONObject().put("media", media).put("overlay_text", overlay)
            val image = ControlCenterApi.request(baseUrl, "$CAMAT_PATH/embed/preview", "POST", body, token).getString("image")
            rendered = Base64.decode(image, Base64.DEFAULT)
            renderStatus = ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            renderStatus = e.message ?: "Preview gagal dibuat."
        }
    }

    Text(feature.getString("hint"), color = PAGE_MUTED, fontSize = 11.sp)
    if (editMode) {
        OutlinedTextField(link, { link = it.trim(); loadedLink = ""; message = "" }, label = { Text("Link pesan") },
            modifier = Modifier.fillMaxWidth(), singleLine = true)
        Text("Di Discord, tekan lama pesannya lalu pilih Salin Tautan Pesan.", color = PAGE_MUTED, fontSize = 11.sp)
        Button(enabled = !busy && link.isNotBlank(), onClick = { loadMessage() }, modifier = Modifier.fillMaxWidth()) {
            Text("Muat Pesan")
        }
        if (loadedLink.isBlank()) {
            if (message.isNotBlank()) Text(message, color = PAGE_MUTED, fontSize = 12.sp)
            if (notice.isNotBlank()) Notice(notice)
            return
        }
    } else {
        Picker("Channel tujuan", channelName ?: "Pilih channel", channels) { channelId = it; message = "" }
        if (channels.isEmpty()) Text("Daftar channel muncul setelah Pak Camat online (sekitar 1 menit).", color = PAGE_MUTED, fontSize = 11.sp)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        listOf(true to "Embed", false to "Pesan biasa").forEach { (value, label) ->
            Row(Modifier.clickable { useEmbed = value; message = "" }.padding(end = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = useEmbed == value, onClick = { useEmbed = value; message = "" })
                Text(label, fontSize = 13.sp)
            }
        }
    }
    if (useEmbed) OutlinedTextField(title, { title = it.take(256); message = "" }, label = { Text("Judul") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(description, { description = it.take(4000); message = "" }, label = { Text("Isi pesan") },
        modifier = Modifier.fillMaxWidth(), minLines = 5)
    MessageHelp()
    if (!fits) Text("Pesan biasa maksimal 2.000 karakter.", color = Color(0xFFFFA0A0), fontSize = 11.sp)
    if (useEmbed) {
        OutlinedTextField(footer, { footer = it.take(200); message = "" }, label = { Text("Footer (opsional)") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { iconPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
            Text(if (hasIcon) "Ganti Ikon Footer" else "Tambah Ikon Footer")
        }
        if (hasIcon) TextButton(onClick = { icon = ""; keepIcon = false }) { Text("Hapus ikon footer") }
        Text("Gambar persegi, disarankan 128×128 px. Ikon hanya tampil kalau teks footer diisi.", color = PAGE_MUTED, fontSize = 11.sp)
        Text("Warna garis", color = PAGE_MUTED, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EMBED_COLORS.forEach { hex ->
                Box(Modifier.size(34.dp).background(hexColor(hex), RoundedCornerShape(17.dp)).clickable { color = hex },
                    contentAlignment = Alignment.Center) {
                    if (color.equals(hex, ignoreCase = true)) Icon(Icons.Default.Check, "Dipilih", tint = PAGE_BG)
                }
            }
        }
        OutlinedTextField(color, { color = it.take(7); message = "" }, label = { Text("Kode warna (#RRGGBB)") },
            modifier = Modifier.fillMaxWidth(), singleLine = true, isError = !validColor)
    }
    OutlinedButton(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
        Text(if (hasImage) "Ganti Gambar/GIF" else "Tambah Gambar/GIF")
    }
    if (hasImage) TextButton(onClick = { media = ""; overlay = ""; keepImage = false }) { Text("Hapus gambar") }
    if (media.isNotBlank()) {
        OutlinedTextField(overlay, { overlay = it.take(80); message = "" }, label = { Text("Tulisan neon di tengah gambar (opsional)") },
            modifier = Modifier.fillMaxWidth(), minLines = 1, maxLines = 3)
    }

    if (useEmbed) {
        if (editMode && buttonsLocked) Text("Pesan ini punya tombol dari fitur lain, jadi tombolnya tidak diubah.",
            color = PAGE_MUTED, fontSize = 11.sp)
        else ButtonsEditor(buttons, channels, roles) { buttons = it; message = "" }
    }
    if (!editMode) {
        CheckRow("Aktifkan voting ✅ ❌", voting) { voting = it }
        CheckRow("Buat thread di bawah pesan", useThread) { useThread = it }
        if (useThread) OutlinedTextField(threadName, { threadName = it.take(100); message = "" },
            label = { Text("Judul thread") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    }

    Text("Preview", fontWeight = FontWeight.Bold)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(PAGE_CARD, RoundedCornerShape(8.dp))) {
        if (useEmbed) Box(Modifier.width(4.dp).fillMaxHeight().background(if (validColor) hexColor(color) else PAGE_MUTED))
        Column(Modifier.weight(1f).padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (useEmbed && title.isNotBlank()) Text(title, fontWeight = FontWeight.Bold)
            if (description.isNotBlank()) Text(description, fontSize = 13.sp)
            bytes?.let { MediaPreview(it) }
            if (renderStatus.isNotBlank()) Text(renderStatus, color = PAGE_MUTED, fontSize = 11.sp)
            if (useEmbed && footer.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                iconBitmap?.let {
                    Image(it, "Ikon footer", Modifier.size(20.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                    Spacer(Modifier.width(8.dp))
                }
                Text(footer, color = PAGE_MUTED, fontSize = 11.sp)
            }
            if (!hasText && !hasImage) Text("Isi pesan atau tambahkan gambar.", color = PAGE_MUTED, fontSize = 11.sp)
        }
    }
    if (useEmbed) buttons.chunked(5).forEach { row ->
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            row.forEach { button ->
                val hex = if (button.action == "link") "#4E5058" else BUTTON_STYLES.firstOrNull { it.first == button.style }?.second ?: "#5865F2"
                Text(button.label.ifBlank { "Tombol" }, color = Color.White, fontSize = 12.sp,
                    modifier = Modifier.background(hexColor(hex), RoundedCornerShape(6.dp)).padding(horizontal = 13.dp, vertical = 8.dp))
            }
        }
    }
    if (!extrasComplete) Text("Lengkapi isi tombol dan judul thread.", color = PAGE_MUTED, fontSize = 11.sp)
    Button(enabled = !busy && (editMode || channelName != null) && validColor && fits && (hasText || hasImage) && !(useEmbed && hasIcon && footer.isBlank()) && extrasComplete,
        onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) {
        Text(if (busy) "Memproses..." else if (editMode) "Simpan Perubahan" else "Kirim")
    }
    if (message.isNotBlank()) Text(message, color = PAGE_MUTED, fontSize = 12.sp)
    if (notice.isNotBlank()) Notice(notice)
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(if (editMode) "Simpan perubahan?" else "Kirim pesan?") },
        text = { Text(if (editMode) "Pesan di Discord akan diubah." else "Pesan akan dikirim ke ${channelName.orEmpty()}.") },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } },
        confirmButton = {
            TextButton(onClick = {
                confirm = false
                scope.launch {
                    busy = true
                    message = ""
                    try {
                        val body = JSONObject().put("channel_id", channelId).put("title", title)
                            .put("description", description).put("footer", footer).put("color", color).put("media", media)
                            .put("embed", useEmbed).put("overlay_text", overlay).put("footer_icon", icon)
                            .put("keep_footer_icon", keepIcon && icon.isBlank())
                        if (editMode) body.put("message_link", loadedLink).put("keep_image", keepImage && media.isBlank())
                        if (useEmbed && !(editMode && buttonsLocked))
                            body.put("buttons", org.json.JSONArray(buttons.map { it.toJson() }))
                        if (!editMode) body.put("voting", voting).put("thread_name", if (useThread) threadName else "")
                        val id = ControlCenterApi.request(baseUrl, "$CAMAT_PATH/embed", "POST", body, token).getInt("id")
                        val result = waitJob(id).getString("result")
                        title = ""; description = ""; footer = ""; media = ""; overlay = ""
                        keepImage = false; oldImage = null
                        icon = ""; keepIcon = false; oldIcon = null
                        buttons = emptyList(); buttonsLocked = false; voting = false; useThread = false; threadName = ""
                        if (editMode) { link = ""; loadedLink = "" }
                        notice = result
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        message = e.message ?: "Gagal mengirim."
                    } finally { busy = false }
                }
            }) { Text(if (editMode) "Simpan" else "Kirim") }
        }
    )
}

@Composable
private fun Notice(text: String) {
    Row(Modifier.fillMaxWidth().background(Color(0xFF12302F), RoundedCornerShape(12.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF2FF0C0))
        Spacer(Modifier.width(9.dp))
        Text(text, fontSize = 12.sp)
    }
}

private fun hexColor(hex: String) = Color(android.graphics.Color.parseColor(hex))

@Composable
fun BotSettingsPage(baseUrl: String, token: String, allowed: Boolean, back: () -> Unit) {
    val scope = rememberCoroutineScope()
    var bots by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    var botId by remember { mutableStateOf("") }
    var features by remember { mutableStateOf(emptyList<JSONObject>()) }
    var featureId by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    suspend fun loadFeatures() {
        if (botId.isBlank() || botId == "__ai") return
        val path = "$SETTINGS_PATH/$botId"
        loading = true
        try {
            val array = ControlCenterApi.request(baseUrl, path, token = token).getJSONArray("features")
            features = (0 until array.length()).map { array.getJSONObject(it) }
            error = ""
        } catch (e: Exception) { error = e.message ?: "Pengaturan tidak dapat dimuat." }
        finally { loading = false }
    }
    LaunchedEffect(baseUrl, token) {
        if (!allowed) return@LaunchedEffect
        try {
            val array = ControlCenterApi.botStatus(baseUrl, token).getJSONArray("bots")
            bots = (0 until array.length()).map { array.getJSONObject(it).let { bot -> bot.getString("id") to bot.getString("name") } }
        } catch (e: Exception) { error = e.message ?: "Daftar bot tidak dapat dimuat." }
    }
    LaunchedEffect(botId) { features = emptyList(); loadFeatures() }

    Column(Modifier.fillMaxSize().background(PAGE_BG)) {
        Header("Pengaturan", "Pengaturan setiap bot", showBrand = false, onBack = back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).imePadding().padding(17.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            if (!allowed) {
                Text("Pengaturan bot hanya untuk Owner dan Developer.", color = PAGE_MUTED)
                return@Column
            }
            val choices = bots + ("__ai" to "Pengaturan AI (semua bot)")
            Picker("Bot", choices.firstOrNull { it.first == botId }?.second ?: "Pilih bot", choices) {
                botId = it; featureId = ""; error = ""
            }
            val path = "$SETTINGS_PATH/$botId"
            if (botId == "__ai") {
                AiSettings(baseUrl, token)
            } else if (features.isNotEmpty()) {
                Picker("Fitur", features.firstOrNull { it.getString("id") == featureId }?.getString("name") ?: "Pilih fitur",
                    features.map { it.getString("id") to it.getString("name") }) { featureId = it }
                features.firstOrNull { it.getString("id") == featureId }?.let { feature ->
                    key(botId, featureId) {
                        if (feature.optString("kind") == "role_batch") RoleBatchForm(baseUrl, token, feature)
                        else if (feature.optString("kind") == "manager_send") ManagerSendForm(baseUrl, token)
                        else if (feature.optString("kind") == "embed_send") EmbedForm(baseUrl, token, feature, editMode = false)
                        else if (feature.optString("kind") == "embed_edit") EmbedForm(baseUrl, token, feature, editMode = true)
                        else FeatureForm(baseUrl, token, path, feature) { scope.launch { loadFeatures() } }
                    }
                }
            } else if (botId.isNotBlank() && error.isBlank()) {
                Text(if (loading) "Memuat pengaturan..." else "Pengaturan bot ini belum tersedia.", color = PAGE_MUTED)
            }
            if (error.isNotBlank()) Text(error, color = Color(0xFFFFA0A0), fontSize = 12.sp)
        }
    }
}
