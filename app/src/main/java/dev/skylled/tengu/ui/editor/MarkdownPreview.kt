package dev.skylled.tengu.ui.editor

import android.widget.TextView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.skylled.tengu.ui.markdown.MarkwonFactory
import java.io.File

/**
 * Markwon-rendered, scrollable preview of the editor buffer.
 *
 * Relative image links are resolved against [imageBaseDir] (the directory of
 * the file being edited) so `![](images/x.png)` works the same as in a desktop
 * markdown viewer.
 */
@Composable
fun MarkdownPreview(
    markdown: String,
    imageBaseDir: File?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val markwon = remember { MarkwonFactory.create(context) }
    val resolved = remember(markdown, imageBaseDir) {
        resolveRelativeImageLinks(markdown, imageBaseDir)
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        if (markdown.isBlank()) {
            Text(
                "Nothing to preview yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            AndroidView(
                factory = { ctx -> TextView(ctx).apply { setTextIsSelectable(true) } },
                update = { textView -> markwon.setMarkdown(textView, resolved) },
            )
        }
    }
}

private val INLINE_IMAGE = Regex("""(!\[[^\]]*]\()([^)\s]+)(\))""")

/**
 * Rewrites relative `![](src)` paths to absolute `file://` URIs. Absolute URLs,
 * `data:` URIs and repo-absolute paths are left untouched.
 */
internal fun resolveRelativeImageLinks(markdown: String, baseDir: File?): String {
    if (baseDir == null) return markdown
    return INLINE_IMAGE.replace(markdown) { match ->
        val src = match.groupValues[2]
        val resolved = when {
            src.contains("://") || src.startsWith("data:") || src.startsWith("/") -> src
            else -> "file://" + File(baseDir, src).absolutePath
        }
        match.groupValues[1] + resolved + match.groupValues[3]
    }
}
