package io.github.honghoaibao.pribrowser.browser

import java.net.URLEncoder

/** Turns address bar input into a URL to load. */
object UrlResolver {
    private const val DEFAULT_SEARCH_URL = "https://duckduckgo.com/?q="

    private val webUrl = Regex("^https?://\\S+$", RegexOption.IGNORE_CASE)

    // A bare host: localhost, IPv4, bracketed IPv6 or a dotted domain, with optional port and path.
    private val bareHost = Regex(
        "^(localhost|(\\d{1,3}\\.){3}\\d{1,3}|\\[[0-9a-f:]+]|" +
            "([\\p{L}\\p{M}\\p{N}-]+\\.)+(xn--[a-z0-9-]+|[\\p{L}\\p{M}]{2,}))" +
            "(:\\d{1,5})?([/?#]\\S*)?$",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Returns null for blank input. Only http and https are ever opened as
     * addresses; anything else (including javascript:, file: and data:) is
     * sent to the search engine as text.
     */
    fun resolve(input: String, searchUrl: String = DEFAULT_SEARCH_URL): String? {
        val text = input.trim()
        return when {
            text.isEmpty() -> null
            isWebUrl(text) -> text
            bareHost.matches(text) -> "https://$text"
            else -> searchUrl + URLEncoder.encode(text, "UTF-8")
        }
    }

    fun isWebUrl(url: String): Boolean = webUrl.matches(url)

    /**
     * Short form of an address for the toolbar and lists: only the host of an HTTPS
     * page. Anything else stays complete so that an insecure scheme remains visible.
     */
    fun displayAddress(url: String): String {
        if (!url.startsWith("https://", ignoreCase = true)) return url
        val host = runCatching { java.net.URI(url).host }.getOrNull() ?: return url
        return host.removePrefix("www.")
    }

    /** Letter that stands in for a site icon. */
    fun siteLetter(url: String): String =
        displayAddress(url).substringAfter("://").firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "•"
}
