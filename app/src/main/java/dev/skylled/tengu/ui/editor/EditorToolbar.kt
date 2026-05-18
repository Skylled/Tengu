package dev.skylled.tengu.ui.editor

import android.widget.EditText
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.filled.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * Sticky formatting toolbar shown below the editor surface. Each button applies
 * a [MarkdownActions] transform to the live [EditText]; buttons no-op until the
 * EditText exists.
 */
@Composable
fun EditorToolbar(
    editText: EditText?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        tonalElevation = 3.dp,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
        ) {
            ToolbarButton(Icons.Default.FormatBold, "Bold") { editText?.let(MarkdownActions::bold) }
            ToolbarButton(Icons.Default.FormatItalic, "Italic") {
                editText?.let(MarkdownActions::italic)
            }
            ToolbarButton(Icons.Default.Code, "Code") {
                editText?.let(MarkdownActions::inlineCode)
            }
            ToolbarButton(Icons.Default.Link, "Link") { editText?.let(MarkdownActions::link) }
            ToolbarButton(Icons.Default.Title, "Heading") {
                editText?.let(MarkdownActions::cycleHeading)
            }
            ToolbarButton(Icons.AutoMirrored.Filled.FormatListBulleted, "Bullet list") {
                editText?.let(MarkdownActions::bulletList)
            }
            ToolbarButton(Icons.Default.FormatListNumbered, "Numbered list") {
                editText?.let(MarkdownActions::numberedList)
            }
            ToolbarButton(Icons.Default.Checklist, "Task list") {
                editText?.let(MarkdownActions::taskList)
            }
            ToolbarButton(Icons.Default.FormatQuote, "Blockquote") {
                editText?.let(MarkdownActions::blockquote)
            }
            VerticalDivider(modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp))
            ToolbarButton(Icons.AutoMirrored.Filled.FormatIndentDecrease, "Outdent") {
                editText?.let(MarkdownActions::outdent)
            }
            ToolbarButton(Icons.AutoMirrored.Filled.FormatIndentIncrease, "Indent") {
                editText?.let(MarkdownActions::indent)
            }
        }
    }
}

@Composable
private fun ToolbarButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = description)
    }
}
