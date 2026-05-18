package dev.skylled.tengu.ui.editor

import android.text.Editable
import android.text.TextWatcher

/**
 * Auto-continues markdown lists.
 *
 * Pressing Enter inside a `- `, `* `, `+ `, `1. ` or `- [ ] ` line inserts the
 * matching marker on the new line. Pressing Enter on an *empty* list item
 * removes the marker instead, exiting the list.
 */
class ListContinuationWatcher : TextWatcher {

    // Position of a just-inserted newline, or -1. Captured in onTextChanged
    // and acted on in afterTextChanged.
    private var newlinePosition = -1

    // Guards against re-entrancy when this watcher edits the text itself.
    private var editing = false

    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

    override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
        newlinePosition = if (!editing && before == 0 && count == 1 &&
            start < s.length && s[start] == '\n'
        ) {
            start
        } else {
            -1
        }
    }

    override fun afterTextChanged(editable: Editable) {
        if (editing) return
        val newlineAt = newlinePosition
        newlinePosition = -1
        if (newlineAt < 0) return

        val asString = editable.toString()
        val lineStart = asString.lastIndexOf('\n', newlineAt - 1) + 1
        val previousLine = asString.substring(lineStart, newlineAt)

        val marker = ListMarker.detect(previousLine) ?: return

        editing = true
        if (marker.contentIsEmpty) {
            // Empty list item + Enter → exit the list: drop the marker.
            editable.delete(lineStart, newlineAt)
        } else {
            // Continue the list on the new line.
            editable.insert(newlineAt + 1, marker.continuation)
        }
        editing = false
    }
}

/** A recognised list marker on a line, plus what the next line should start with. */
private data class ListMarker(
    val continuation: String,
    val contentIsEmpty: Boolean,
) {
    companion object {
        private val NUMBERED = Regex("""^(\s*)(\d+)\.\s""")
        private val TASK = Regex("""^(\s*)([-*+])\s\[[ xX]]\s""")
        private val BULLET = Regex("""^(\s*)([-*+])\s""")

        fun detect(line: String): ListMarker? {
            TASK.find(line)?.let { m ->
                val indent = m.groupValues[1]
                val rest = line.substring(m.value.length)
                return ListMarker("$indent${m.groupValues[2]} [ ] ", rest.isBlank())
            }
            NUMBERED.find(line)?.let { m ->
                val indent = m.groupValues[1]
                val next = (m.groupValues[2].toIntOrNull() ?: 0) + 1
                val rest = line.substring(m.value.length)
                return ListMarker("$indent$next. ", rest.isBlank())
            }
            BULLET.find(line)?.let { m ->
                val indent = m.groupValues[1]
                val rest = line.substring(m.value.length)
                return ListMarker("$indent${m.groupValues[2]} ", rest.isBlank())
            }
            return null
        }
    }
}
