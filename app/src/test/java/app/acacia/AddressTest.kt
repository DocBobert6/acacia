package app.acacia

import org.junit.Assert.assertEquals
import org.junit.Test

class AddressTest {

    @Test
    fun emptyGoesHome() {
        assertEquals(Address.HOME_URL, Address.normalize("  "))
    }

    @Test
    fun fullUrlPassesThrough() {
        assertEquals("https://example.org/a?b=1", Address.normalize("https://example.org/a?b=1"))
        assertEquals("http://example.org", Address.normalize("http://example.org"))
    }

    @Test
    fun bareHostGetsHttps() {
        assertEquals("https://example.org/path", Address.normalize("example.org/path"))
        assertEquals("https://localhost:8080", Address.normalize("localhost:8080"))
    }

    @Test
    fun wordsBecomeSearch() {
        assertEquals(
            "https://duckduckgo.com/?q=hello+world",
            Address.normalize("hello world"),
        )
    }

    @Test
    fun displayHostStripsSchemeWwwAndPath() {
        assertEquals("wikipedia.org", Address.displayHost("https://www.wikipedia.org/wiki/X"))
        assertEquals("example.org", Address.displayHost("https://example.org/"))
    }
}
