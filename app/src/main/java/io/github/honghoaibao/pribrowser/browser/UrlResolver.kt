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
}
