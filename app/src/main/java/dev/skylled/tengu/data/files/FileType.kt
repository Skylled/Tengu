package dev.skylled.tengu.data.files

/** How a file should be opened and what badge the browser shows. */
enum class FileType(val badge: String) {
    MARKDOWN("MD"),
    TEXT("TXT"),
    IMAGE("IMG"),
    OTHER("FILE"),
    FOLDER("DIR"),
    ;

    companion object {
        private val MARKDOWN_EXT = setOf("md", "markdown")

        private val IMAGE_EXT = setOf("jpg", "jpeg", "png", "webp", "gif", "avif")

        // Plain-text formats + common source-code extensions. Shown read-only in
        // a monospace viewer; no syntax highlighting in v1.
        private val TEXT_EXT = setOf(
            "txt", "json", "yml", "yaml", "toml", "csv", "ini", "cfg", "conf",
            "properties", "gradle", "kts", "kt", "java", "js", "ts", "jsx", "tsx",
            "py", "rb", "go", "rs", "c", "cc", "cpp", "h", "hpp", "cs", "swift",
            "php", "sh", "bash", "zsh", "xml", "html", "htm", "css", "scss",
            "sql", "gitignore", "env", "lua", "dart", "log", "tex",
        )

        /** Classifies by extension; pass [isDirectory] for folders. */
        fun of(name: String, isDirectory: Boolean): FileType {
            if (isDirectory) return FOLDER
            val ext = name.substringAfterLast('.', "").lowercase()
            return when {
                isMarkdown(name) -> MARKDOWN
                ext in IMAGE_EXT -> IMAGE
                ext in TEXT_EXT -> TEXT
                // dot-files like ".gitignore" have no extension after the dot
                name.lowercase() in setOf(".gitignore", ".gitattributes") -> TEXT
                else -> OTHER
            }
        }

        /** A `.md` / `.markdown` file opens in the editor. */
        fun isMarkdown(name: String): Boolean =
            name.substringAfterLast('.', "").lowercase() in MARKDOWN_EXT
    }
}
