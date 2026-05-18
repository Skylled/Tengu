package dev.skylled.tengu.ui.common

import java.util.concurrent.TimeUnit

/** "synced 2h ago" / "never synced" copy for the repo list. */
fun formatLastSync(lastSyncAt: Long?, now: Long = System.currentTimeMillis()): String {
    if (lastSyncAt == null) return "never synced"
    val diff = (now - lastSyncAt).coerceAtLeast(0)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    return when {
        minutes < 1 -> "synced just now"
        minutes < 60 -> "synced ${minutes}m ago"
        hours < 24 -> "synced ${hours}h ago"
        days < 30 -> "synced ${days}d ago"
        else -> "synced ${days / 30}mo ago"
    }
}

/** Human-readable file size for the viewer / unsupported-file placeholder. */
fun formatFileSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.1f MB".format(mb)
    return "%.1f GB".format(mb / 1024.0)
}
