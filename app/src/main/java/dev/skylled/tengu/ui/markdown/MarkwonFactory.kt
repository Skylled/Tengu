package dev.skylled.tengu.ui.markdown

import android.content.Context
import io.noties.markwon.Markwon
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.ext.tasklist.TaskListPlugin
import io.noties.markwon.image.ImagesPlugin
import io.noties.markwon.linkify.LinkifyPlugin

/**
 * Builds the configured [Markwon] instance used to render the editor preview.
 *
 * Core markdown is always on. Tables, strikethrough, task lists, linkify and
 * images are added explicitly.
 *
 * Syntax highlighting (`markwon-syntax-highlight`) is intentionally NOT wired:
 * it requires a Prism4j [io.noties.prism4j.GrammarLocator], normally generated
 * by the `prism4j-bundler` annotation processor. That setup is deferred — fenced
 * code blocks still render in a monospace block via the core plugin. Flagged
 * here rather than shipping a half-configured plugin that throws at runtime.
 */
object MarkwonFactory {

    fun create(context: Context): Markwon =
        Markwon.builder(context)
            .usePlugin(TablePlugin.create(context))
            .usePlugin(StrikethroughPlugin.create())
            .usePlugin(TaskListPlugin.create(context))
            .usePlugin(LinkifyPlugin.create())
            // Handles file:// and data: image URIs. The preview pre-resolves
            // relative image paths to absolute file:// URIs before rendering.
            .usePlugin(ImagesPlugin.create())
            .build()
}
