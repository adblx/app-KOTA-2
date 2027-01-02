package id.kotakita.app2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONObject

private val BG_PAGE = Color(0xFF080A1D)
private val CARD_PAGE = Color(0xFF191C3D)
private val MUTED_PAGE = Color(0xFFA4A8DA)
private val DISCORD_BG = Color(0xFF313338)

private fun JSONObject.list(name: String): List<JSONObject> =
    optJSONArray(name)?.let { array -> (0 until array.length()).map { array.getJSONObject(it) } } ?: emptyList()

@Composable
private fun Block(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(CARD_PAGE, RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
}

@Composable
fun ApprovalScreen(baseUrl: String, token: String, approvalId: String, back: () -> Unit) {
    val scope = rememberCoroutineScope()
    var item by remember { mutableStateOf<JSONObject?>(null) }
    var history by remember { mutableStateOf(emptyList<JSONObject>()) }
    var canDecide by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf<Pair<String, String>?>(null) }
    val previews = remember { mutableStateMapOf<String, Pair<String, String>>() }

    LaunchedEffect(approvalId) {
        try {
            val response = ControlCenterApi.request(baseUrl, "/api/v1/approvals", token = token)
            item = response.list("approvals").firstOrNull { it.getString("id") == approvalId }
            history = response.list("history")
            canDecide = response.optBoolean("can_decide")
        } catch (e: Exception) { message = e.message ?: "Approval tidak dapat dimuat." }
        finally { loading = false }
    }

    fun preview(option: String) = scope.launch {
        busy = "Membuat preview..."
        message = ""
        try {
            val response = ControlCenterApi.request(baseUrl, "/api/v1/approvals/$approvalId/preview", "POST",
                JSONObject().put("option", option).put("fresh", option in previews), token)
            previews[option] = response.getString("channel") to response.getString("text")
        } catch (e: Exception) { message = e.message ?: "Preview gagal dibuat." }
        finally { busy = "" }
    }

    fun decide(decision: String) = scope.launch {
        busy = "Mengirim keputusan..."
        message = ""
        try {
            ControlCenterApi.request(baseUrl, "/api/v1/approvals/$approvalId", "POST",
                JSONObject().put("decision", decision).put("reason", reason.trim()), token)
            back()
        } catch (e: Exception) { message = e.message ?: "Keputusan gagal dikirim." }
        finally { busy = "" }
    }

    confirm?.let { (decision, label) ->
        AlertDialog(onDismissRequest = { confirm = null },
            title = { Text(label) },
            text = { Text("Keputusan ini tidak bisa dibatalkan.") },
            confirmButton = { TextButton(onClick = { confirm = null; decide(decision) }) { Text("Ya, lanjutkan") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Batal") } })
    }

    Column(Modifier.fillMaxSize().background(BG_PAGE)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.Default.ArrowBack, "Kembali") }
            Text("Approval", fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        if (loading || busy.isNotBlank()) LinearProgressIndicator(Modifier.fillMaxWidth())
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).imePadding().padding(17.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            if (busy.isNotBlank()) Text(busy, color = MUTED_PAGE, fontSize = 12.sp)
            if (message.isNotBlank()) SelectionContainer { Text(message, color = Color(0xFFFFA0A0), fontSize = 12.sp) }
            val current = item
            if (current == null) {
                if (!loading) Text("Pengajuan ini sudah diputuskan atau kedaluwarsa.", color = MUTED_PAGE)
            } else {
                Block {
                    Text(current.optString("title"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("${current.optString("worker")} • berlaku sampai ${formatServerTimestamp(current.optString("expires_at"))}",
                        color = MUTED_PAGE, fontSize = 11.sp)
                    SelectionContainer { Text(current.optString("text"), fontSize = 12.sp) }
                }
                current.list("options").forEach { option ->
                    val id = option.getString("id")
                    if (option.optString("text").isNotBlank() || option.optBoolean("preview")) Block {
                        Text(option.getString("label"), fontWeight = FontWeight.Bold)
                        if (option.optString("text").isNotBlank()) SelectionContainer { Text(option.getString("text"), fontSize = 12.sp) }
                        previews[id]?.let { (channel, text) ->
                            Text("Yang akan terbit di $channel", color = MUTED_PAGE, fontSize = 11.sp)
                            Column(Modifier.fillMaxWidth().background(DISCORD_BG, RoundedCornerShape(8.dp)).padding(12.dp)) {
                                Text("AI Marketing", color = Color(0xFF8D9BFF), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(text, color = Color(0xFFDBDEE1), fontSize = 13.sp)
                            }
                        }
                        if (canDecide && option.optBoolean("preview")) OutlinedButton(
                            onClick = { preview(id) }, enabled = busy.isBlank(), modifier = Modifier.fillMaxWidth()
                        ) { Text(if (id in previews) "Buat preview lain" else "Lihat preview") }
                    }
                }
                if (canDecide) {
                    current.list("options").forEach { option ->
                        val id = option.getString("id")
                        val label = if (id == "approve") "Setujui" else "Setujui ${option.getString("label")}"
                        Button(onClick = { confirm = id to label }, enabled = busy.isBlank(), modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF248046), contentColor = Color.White)) { Text(label) }
                    }
                    OutlinedTextField(reason, { reason = it.take(1000) }, label = { Text("Alasan penolakan") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { confirm = "reject" to "Tolak" }, enabled = busy.isBlank() && reason.trim().length >= 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDA373C), contentColor = Color.White)) { Text("Tolak") }
                    if (current.optString("worker") == "AI Manager Proposal") OutlinedButton(
                        onClick = { confirm = "reject_halt" to "Tolak dan hentikan" },
                        enabled = busy.isBlank() && reason.trim().length >= 3, modifier = Modifier.fillMaxWidth()
                    ) { Text("Tolak dan jangan buat alternatif") }
                } else Text("Hanya Owner yang bisa memutuskan.", color = MUTED_PAGE, fontSize = 12.sp)
            }
            if (history.isNotEmpty()) Block {
                Text("Riwayat keputusan", fontWeight = FontWeight.Bold)
                history.forEach {
                    val status = when (it.optString("status")) { "APPROVED" -> "Disetujui"; "REJECTED" -> "Ditolak"; else -> "Kedaluwarsa" }
                    Text("$status • ${it.optString("title")}", fontSize = 12.sp)
                    if (it.optString("reason").isNotBlank()) Text(it.getString("reason"), color = MUTED_PAGE, fontSize = 11.sp)
                }
            }
        }
    }
}
