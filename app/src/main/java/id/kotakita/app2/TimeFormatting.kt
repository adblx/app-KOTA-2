package id.kotakita.app2

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Backend timestamps are stored in UTC. Render them in the device's configured
 * timezone so WITA/WIB/WIT follows Android settings automatically.
 */
fun formatServerTimestamp(value: String, pattern: String = "dd MMM yyyy, HH:mm"): String {
    val raw = value.trim()
    if (raw.isEmpty()) return "Waktu tidak tersedia"

    val instant = runCatching { Instant.parse(raw) }.getOrNull()
        ?: runCatching { OffsetDateTime.parse(raw).toInstant() }.getOrNull()
        ?: runCatching {
            LocalDateTime.parse(raw.replace(' ', 'T')).toInstant(ZoneOffset.UTC)
        }.getOrNull()
        ?: runCatching {
            LocalDate.parse(raw).atStartOfDay(ZoneOffset.UTC).toInstant()
        }.getOrNull()
        ?: return value

    val formatter = DateTimeFormatter.ofPattern(pattern, Locale("id", "ID"))
        .withZone(ZoneId.systemDefault())
    return formatter.format(instant)
}
