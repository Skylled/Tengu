package dev.skylled.tengu.ui.editor

import android.widget.EditText

/**
 * Toolbar text transforms applied directly to the editor's [EditText].
 *
 * The EditText is the live source of truth while typing; every transform here
 * mutates its [android.text.Editable] and selection, and the attached
 * `TextWatcher` then propagates the change to the ViewModel. Keeping these
 * operations next to the EditText (rather than in the ViewModel) avoids piping
 * selection state through state holders.
 */
object MarkdownActions {

    /** Wraps the selection in [prefix]/[suffix], or inserts a placeholder. */
    fun wrap(editText: EditText, prefix: String, suffix: String, placeholder: String) {
        val editable = editText.text
        val start = selectionStart(editText)
        val end = selectionEnd(editText)
        if (start == end) {
            editable.insert(start, prefix + placeholder + suffix)
            editText.setSelection(start + prefix.length, start + prefix.length + placeholder.length)
        } else {
            val selected = editable.subSequence(start, end).toString()
            editable.replace(start, end, prefix + selected + suffix)
            editText.setSelection(start + prefix.length, end + prefix.length)
        }
    }

    fun bold(editText: EditText) = wrap(editText, "**", "**", "bold text")

    fun italic(editText: EditText) = wrap(editText, "_", "_", "italic text")

    fun inlineCode(editText: EditText) = wrap(editText, "`", "`", "code")

    /** Inserts a markdown link, wrapping any selection as the link text. */
    fun link(editText: EditText) {
        val editable = editText.text
        val start = selectionStart(editText)
        val end = selectionEnd(editText)
        val label = if (start == end) "link text" else editable.subSequence(start, end).toString()
        val inserted = "[$label](https://)"
        editable.replace(start, end, inserted)
        // Place the cursor inside the empty URL parens.
        val urlPos = start + inserted.length - 1
        editText.setSelection(urlPos)
    }

    /** Cycles the current line through no heading → H1 → H2 → H3 → none. */
    fun cycleHeading(editText: EditText) {
        val editable = editText.text
        val lineStart = lineStart(editText, selectionStart(editText))
        val lineEnd = lineEnd(editText, selectionStart(editText))
        val line = editable.subSequence(lineStart, lineEnd).toString()
        val hashes = line.takeWhile { it == '#' }.length
        val body = line.removePrefix("#".repeat(hashes)).trimStart()
        val next = when (hashes) {
            0 -> "# $body"
            1 -> "## $body"
            2 -> "### $body"
            else -> body
        }
        editable.replace(lineStart, lineEnd, next)
        editText.setSelection(lineStart + next.length)
    }

    fun bulletList(editText: EditText) = toggleLinePrefix(editText, "- ")

    fun numberedList(editText: EditText) = toggleLinePrefix(editText, "1. ")

    fun taskList(editText: EditText) = toggleLinePrefix(editText, "- [ ] ")

    fun blockquote(editText: EditText) = toggleLinePrefix(editText, "> ")

    /** Indents every selected line by two spaces (list nesting). */
    fun indent(editText: EditText) = transformLines(editText) { "  $it" }

    /** Removes up to two leading spaces (or one tab) from each selected line. */
    fun outdent(editText: EditText) = transformLines(editText) { line ->
        when {
            line.startsWith("  ") -> line.removePrefix("  ")
            line.startsWith("\t") -> line.removePrefix("\t")
            line.startsWith(" ") -> line.removePrefix(" ")
            else -> line
        }
    }

    /** Adds [prefix] to each selected line, or removes it if all lines have it. */
    private fun toggleLinePrefix(editText: EditText, prefix: String) {
        val editable = editText.text
        val rangeStart = lineStart(editText, selectionStart(editText))
        val rangeEnd = lineEnd(editText, selectionEnd(editText))
        val block = editable.subSequence(rangeStart, rangeEnd).toString()
        val lines = block.split("\n")
        val allPrefixed = lines.all { it.startsWith(prefix) }
        val updated = lines.joinToString("\n") { line ->
            if (allPrefixed) line.removePrefix(prefix) else prefix + line
        }
        editable.replace(rangeStart, rangeEnd, updated)
        editText.setSelection(rangeStart, rangeStart + updated.length)
    }

    private fun transformLines(editText: EditText, transform: (String) -> String) {
        val editable = editText.text
        val rangeStart = lineStart(editText, selectionStart(editText))
        val rangeEnd = lineEnd(editText, selectionEnd(editText))
        val updated = editable.subSequence(rangeStart, rangeEnd).toString()
            .split("\n")
            .joinToString("\n", transform = transform)
        editable.replace(rangeStart, rangeEnd, updated)
        editText.setSelection(rangeStart, rangeStart + updated.length)
    }

    private fun selectionStart(editText: EditText) =
        minOf(editText.selectionStart, editText.selectionEnd).coerceAtLeast(0)

    private fun selectionEnd(editText: EditText) =
        maxOf(editText.selectionStart, editText.selectionEnd).coerceAtLeast(0)

    private fun lineStart(editText: EditText, offset: Int): Int {
        val text = editText.text
        var i = offset.coerceIn(0, text.length) - 1
        while (i >= 0 && text[i] != '\n') i--
        return i + 1
    }

    private fun lineEnd(editText: EditText, offset: Int): Int {
        val text = editText.text
        var i = offset.coerceIn(0, text.length)
        while (i < text.length && text[i] != '\n') i++
        return i
    }
}
