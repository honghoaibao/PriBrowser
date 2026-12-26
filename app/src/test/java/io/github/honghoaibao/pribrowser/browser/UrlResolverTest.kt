package io.github.honghoaibao.pribrowser.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlResolverTest {
    @Test
    fun blankInputIsIgnored() {
        assertNull(UrlResolver.resolve("   "))
    }

    @Test
    fun webUrlsAreKept() {
        assertEquals("https://example.com/a?b=1", UrlResolver.resolve(" https://example.com/a?b=1 "))
        assertEquals("HTTP://example.com", UrlResolver.resolve("HTTP://example.com"))
    }

    @Test
    fun bareHostsGetHttps() {
        listOf(
            "example.com",
            "sub.example.com.vn/path",
            "localhost:8080",
            "192.168.1.1/admin",
            "[::1]:3000",
            "tên-miền.vn",
            "example.xn--p1ai",
        ).forEach { assertEquals("https://$it", UrlResolver.resolve(it)) }
    }

    @Test
    fun otherTextIsSearched() {
        assertEquals("https://duckduckgo.com/?q=th%E1%BB%9Di+ti%E1%BA%BFt", UrlResolver.resolve("thời tiết"))
        assertEquals("https://duckduckgo.com/?q=3.14", UrlResolver.resolve("3.14"))
        assertEquals("https://duckduckgo.com/?q=kotlin", UrlResolver.resolve("kotlin"))
    }

    @Test
    fun nonWebSchemesAreNeverOpened() {
        listOf("javascript:alert(1)", "file:///sdcard/a", "data:text/html,x", "about:config").forEach {
            val result = UrlResolver.resolve(it)!!
            assertEquals(true, result.startsWith("https://duckduckgo.com/?q="))
        }
    }

    @Test
    fun displayAddressShowsOnlyTheHostOfSecurePages() {
        assertEquals("example.com", UrlResolver.displayAddress("https://www.example.com/a?b=c"))
        assertEquals("evil.test", UrlResolver.displayAddress("https://bank.test@evil.test/login"))
        assertEquals("http://example.com/", UrlResolver.displayAddress("http://example.com/"))
        assertEquals("", UrlResolver.displayAddress(""))
    }

    @Test
    fun siteLetterSkipsTheScheme() {
        assertEquals("E", UrlResolver.siteLetter("https://www.example.com"))
        assertEquals("N", UrlResolver.siteLetter("http://news.test"))
        assertEquals("•", UrlResolver.siteLetter(""))
    }
}
