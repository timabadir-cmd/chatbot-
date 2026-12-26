package com.example.util

/**
 * In-memory snapshot entry for Draft Version History (Undo / Redo / Restore).
 */
data class DraftVersionEntry(
    val id: String,
    val label: String,
    val text: String,
    val timestampMillis: Long,
) {
    val wordCount: Int
        get() = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
}

/**
 * Pure Kotlin bounded undo/redo history stack per case for reliable draft editing.
 */
class DraftHistoryStack(
    private val maxEntries: Int = 15,
) {
    private val entries = ArrayList<DraftVersionEntry>()
    private var cursor: Int = -1

    fun snapshot(): List<DraftVersionEntry> = entries.toList()
    fun currentIndex(): Int = cursor
    fun canUndo(): Boolean = cursor > 0
    fun canRedo(): Boolean = cursor in 0 until entries.lastIndex

    fun push(label: String, text: String, timestampMillis: Long = System.currentTimeMillis()): Boolean {
        val clean = text.trim()
        if (clean.isEmpty()) return false
        if (cursor in entries.indices && entries[cursor].text.trim() == clean) {
            return false
        }
        // Truncate redo tail when branching with a new version
        while (entries.lastIndex > cursor) {
            entries.removeAt(entries.lastIndex)
        }
        val entry = DraftVersionEntry(
            id = "v_${timestampMillis}_${entries.size}",
            label = label,
            text = text,
            timestampMillis = timestampMillis,
        )
        entries.add(entry)
        if (entries.size > maxEntries) {
            entries.removeAt(0)
        }
        cursor = entries.lastIndex
        return true
    }

    fun undo(): DraftVersionEntry? {
        if (!canUndo()) return null
        cursor--
        return entries[cursor]
    }

    fun redo(): DraftVersionEntry? {
        if (!canRedo()) return null
        cursor++
        return entries[cursor]
    }

    fun jumpTo(index: Int): DraftVersionEntry? {
        if (index !in entries.indices) return null
        cursor = index
        return entries[cursor]
    }
}
