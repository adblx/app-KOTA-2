package id.kotakita.app2

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private fun rotated(source: Bitmap, matrix: Matrix) =
    Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)

/** Baca foto (diperkecil bila sangat besar) dan luruskan sesuai EXIF. */
fun loadUprightBitmap(context: Context, uri: Uri): Bitmap {
    fun open() = context.contentResolver.openInputStream(uri) ?: error("Foto tidak dapat dibaca.")
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open().use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
    val decoded = open().use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
        ?: error("Foto tidak dapat dibaca.")
    val orientation = open().use {
        android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)
    }
    val matrix = Matrix().apply {
        when (orientation) {
            2 -> postScale(-1f, 1f)
            3 -> postRotate(180f)
            4 -> postScale(1f, -1f)
            5 -> { postRotate(90f); postScale(-1f, 1f) }
            6 -> postRotate(90f)
            7 -> { postRotate(270f); postScale(-1f, 1f) }
            8 -> postRotate(270f)
        }
    }
    return if (matrix.isIdentity) decoded else rotated(decoded, matrix)
}

private fun encodeJpeg(bitmap: Bitmap): String {
    var quality = 82
    var bytes: ByteArray
    do {
        val output = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
        bytes = output.toByteArray()
        quality -= 8
    } while (bytes.size > 450_000 && quality >= 50)
    require(bytes.size <= 512_000) { "Ukuran foto terlalu besar. Pilih foto lain." }
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
}

@Composable
fun PhotoCropDialog(source: Bitmap, onCancel: () -> Unit, onConfirm: (String) -> Unit) {
    var bitmap by remember(source) { mutableStateOf(source) }
    var zoom by remember(source) { mutableFloatStateOf(1f) }
    var offset by remember(source) { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf("") }

    fun scaleFor(z: Float) = viewport / minOf(bitmap.width, bitmap.height) * z
    // Gambar selalu menutup penuh area potong.
    fun clamp(value: Offset, z: Float): Offset {
        val maxX = ((bitmap.width * scaleFor(z) - viewport) / 2f).coerceAtLeast(0f)
        val maxY = ((bitmap.height * scaleFor(z) - viewport) / 2f).coerceAtLeast(0f)
        return Offset(value.x.coerceIn(-maxX, maxX), value.y.coerceIn(-maxY, maxY))
    }
    fun rotate(degrees: Float) {
        bitmap = rotated(bitmap, Matrix().apply { postRotate(degrees) })
        zoom = 1f
        offset = Offset.Zero
    }

    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize().background(Color(0xFF080A1D)).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Sesuaikan Foto", color = Color.White, style = MaterialTheme.typography.titleLarge)
            Text("Geser dan cubit untuk memperbesar atau memperkecil", color = Color(0xFF94A2BA), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(16.dp))
            Canvas(
                Modifier.fillMaxWidth().aspectRatio(1f).clipToBounds()
                    .onSizeChanged { viewport = it.width.toFloat() }
                    .pointerInput(bitmap, viewport) {
                        detectTransformGestures { centroid, pan, gestureZoom, _ ->
                            val next = (zoom * gestureZoom).coerceIn(1f, 5f)
                            val focus = centroid - Offset(viewport / 2f, viewport / 2f)
                            offset = clamp(focus - (focus - offset) * (next / zoom) + pan, next)
                            zoom = next
                        }
                    }
            ) {
                if (viewport > 0f) {
                    val scale = scaleFor(zoom)
                    val matrix = Matrix().apply {
                        postScale(scale, scale)
                        postTranslate(
                            viewport / 2f - bitmap.width * scale / 2f + offset.x,
                            viewport / 2f - bitmap.height * scale / 2f + offset.y
                        )
                    }
                    drawIntoCanvas { it.nativeCanvas.drawBitmap(bitmap, matrix, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)) }
                    val mask = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                        addOval(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                    }
                    drawPath(mask, Color(0x99000000))
                    drawCircle(Color.White, radius = size.width / 2f - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { rotate(-90f) }) { Icon(Icons.Default.RotateLeft, null); Spacer(Modifier.width(6.dp)); Text("Putar kiri") }
                OutlinedButton(onClick = { rotate(90f) }) { Icon(Icons.Default.RotateRight, null); Spacer(Modifier.width(6.dp)); Text("Putar kanan") }
            }
            if (error.isNotBlank()) Text(error, color = Color(0xFFFFA0A0))
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onCancel) { Text("Batal") }
                Button(enabled = viewport > 0f, onClick = {
                    runCatching {
                        val scale = scaleFor(zoom)
                        val side = (viewport / scale).toInt().coerceIn(1, minOf(bitmap.width, bitmap.height))
                        val left = (bitmap.width / 2f - offset.x / scale - side / 2f).toInt().coerceIn(0, bitmap.width - side)
                        val top = (bitmap.height / 2f - offset.y / scale - side / 2f).toInt().coerceIn(0, bitmap.height - side)
                        val square = Bitmap.createBitmap(bitmap, left, top, side, side)
                        encodeJpeg(if (side > 512) Bitmap.createScaledBitmap(square, 512, 512, true) else square)
                    }.onSuccess(onConfirm).onFailure { error = it.message ?: "Foto tidak dapat diproses." }
                }) { Text("Pakai Foto") }
            }
        }
    }
}
