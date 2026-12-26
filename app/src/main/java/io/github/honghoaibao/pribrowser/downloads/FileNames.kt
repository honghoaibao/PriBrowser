package io.github.honghoaibao.pribrowser.downloads

/** File names come from web servers, so they are treated as untrusted input. */
object FileNames {
    private const val MAX_LENGTH = 120
    private const val FALLBACK = "download"
    private val forbidden = Regex("[\\\\/:*?\"<>|\\p{Cc}\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]")

    /**
     * Removes path separators, control characters and bidirectional overrides
     * (used to disguise extensions), and leading dots. Keeps the extension when truncating.
     */
    fun sanitize(name: String): String {
        val cleaned = name.replace(forbidden, "_").trim().trimStart('.').trim()
        if (cleaned.isEmpty()) return FALLBACK
        if (cleaned.length <= MAX_LENGTH) return cleaned
        val dot = cleaned.lastIndexOf('.')
        val extension = if (dot > 0 && cleaned.length - dot <= 10) cleaned.substring(dot) else ""
        return cleaned.take(MAX_LENGTH - extension.length) + extension
    }
}
