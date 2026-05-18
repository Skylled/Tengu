package dev.skylled.tengu.ui.editor

import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import dev.skylled.tengu.ui.markdown.MarkwonFactory
import io.noties.markwon.editor.MarkwonEditor
import io.noties.markwon.editor.MarkwonEditorTextWatcher

/**
 * The markdown editing surface.
 *
 * TRADEOFF (per spec dev-note 4): this uses an `AndroidView { EditText }` rather
 * than a Compose `BasicTextField` + `VisualTransformation`. Markwon Editor does
 * inline highlighting through an `Editable`/`TextWatcher`, which pairs directly
 * with `EditText`; reproducing that as a Compose `VisualTransformation` is
 * fragile (selection mapping, span translation) and Markwon offers no Compose
 * binding. The EditText path is the spec-sanctioned fallback and is flagged
 * here deliberately — not a silent regression.
 *
 * The EditText is the live source of truth while typing. Three watchers run:
 *  1. [ListContinuationWatcher] — auto-continues markdown lists.
 *  2. Markwon's highlighting watcher — inline heading/bold/code/etc. styling.
 *  3. a sync watcher — reports every change to the ViewModel.
 */
@Composable
fun MarkdownEditText(
    initialText: String,
    onTextChanged: (String) -> Unit,
    onEditTextCreated: (EditText) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val markwon = remember { MarkwonFactory.create(context) }
    val editor = remember { MarkwonEditor.create(markwon) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            EditText(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                background = null
                gravity = Gravity.TOP or Gravity.START
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setHorizontallyScrolling(false)
                isVerticalScrollBarEnabled = true
                val pad = (16 * resources.displayMetrics.density).toInt()
                setPadding(pad, pad, pad, pad)

                setText(initialText)
                setSelection(initialText.length)

                addTextChangedListener(ListContinuationWatcher())
                addTextChangedListener(MarkwonEditorTextWatcher.withProcess(editor))
                addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
                    override fun afterTextChanged(s: Editable?) {
                        onTextChanged(s?.toString().orEmpty())
                    }
                })

                onEditTextCreated(this)
            }
        },
    )
}
