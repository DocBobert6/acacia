package app.acacia

import java.net.URLEncoder

/** Turns typed address-pill text into a URL to load. */
object Address {

    const val HOME_URL = "https://www.wikipedia.org/"

    fun normalize(input: String): String {
        val text = input.trim()
        if (text.isEmpty()) return HOME_URL
        if (text.startsWith("http://", ignoreCase = true) ||
            text.startsWith("https://", ignoreCase = true) ||
            text.startsWith("about:", ignoreCase = true)
        ) {
            return text
        }
        val looksLikeHost = !text.contains(' ') &&
            (text.contains('.') || text.startsWith("localhost"))
        return if (looksLikeHost) {
            "https://$text"
        } else {
            "https://duckduckgo.com/?q=" + URLEncoder.encode(text, "UTF-8")
        }
    }

    /** Short host label for the pill when not editing. */
    fun displayHost(url: String): String {
        val noScheme = url.substringAfter("://", url)
        return noScheme.substringBefore('/').removePrefix("www.")
            .ifEmpty { url }
    }
}
