package id.kotakita.app2

import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable
private fun FeatureForm(baseUrl: String, token: String, feature: JSONObject, onSaved: () -> Unit) {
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
            runCatching {
                withContext(Dispatchers.IO) {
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
            val result = ControlCenterApi.request(baseUrl, "$CAMAT_PATH/$id/preview", "POST", body, token)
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
                ControlCenterApi.request(baseUrl, "$CAMAT_PATH/$id", "PUT", body, token)
                newMedia?.let { savedMedia = it.isNotBlank() }
                newMedia = null
                message = "Tersimpan di server."
                onSaved()
            } catch (e: Exception) {
                message = e.message ?: "Gagal menyimpan."
            } finally { busy = false }
        }
    }) { Text(if (busy) "Menyimpan..." else "Simpan") }
    if (message.isNotBlank()) Text(message, color = PAGE_MUTED, fontSize = 12.sp)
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

@Composable
fun BotSettingsPage(baseUrl: String, token: String, allowed: Boolean, back: () -> Unit) {
    val scope = rememberCoroutineScope()
    var bots by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    var botId by remember { mutableStateOf("") }
    var features by remember { mutableStateOf(emptyList<JSONObject>()) }
    var featureId by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    suspend fun loadFeatures() {
        try {
            val array = ControlCenterApi.request(baseUrl, CAMAT_PATH, token = token).getJSONArray("features")
            features = (0 until array.length()).map { array.getJSONObject(it) }
            error = ""
        } catch (e: Exception) { error = e.message ?: "Pengaturan tidak dapat dimuat." }
    }
    LaunchedEffect(baseUrl, token) {
        if (!allowed) return@LaunchedEffect
        try {
            val array = ControlCenterApi.botStatus(baseUrl, token).getJSONArray("bots")
            bots = (0 until array.length()).map { array.getJSONObject(it).let { bot -> bot.getString("id") to bot.getString("name") } }
        } catch (e: Exception) { error = e.message ?: "Daftar bot tidak dapat dimuat." }
    }
    LaunchedEffect(botId) { if (botId == "pak_camat") loadFeatures() }

    Column(Modifier.fillMaxSize().background(PAGE_BG)) {
        Header("Pengaturan", "Pengaturan setiap bot", showBrand = false, onBack = back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).imePadding().padding(17.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            if (!allowed) {
                Text("Pengaturan bot hanya untuk Owner dan Developer.", color = PAGE_MUTED)
                return@Column
            }
            Picker("Bot", bots.firstOrNull { it.first == botId }?.second ?: "Pilih bot", bots) {
                botId = it; featureId = ""; error = ""
            }
            if (botId == "pak_camat") {
                Picker("Fitur", features.firstOrNull { it.getString("id") == featureId }?.getString("name") ?: "Pilih fitur",
                    features.map { it.getString("id") to it.getString("name") }) { featureId = it }
                features.firstOrNull { it.getString("id") == featureId }?.let { feature ->
                    key(featureId) {
                        if (feature.optString("kind") == "role_batch") RoleBatchForm(baseUrl, token, feature)
                        else FeatureForm(baseUrl, token, feature) { scope.launch { loadFeatures() } }
                    }
                }
            } else if (botId.isNotBlank()) {
                Text("Pengaturan bot ini belum tersedia.", color = PAGE_MUTED)
            }
            if (error.isNotBlank()) Text(error, color = Color(0xFFFFA0A0), fontSize = 12.sp)
        }
    }
}
