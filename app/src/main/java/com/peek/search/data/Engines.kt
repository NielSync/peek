package com.peek.search.data

import java.net.URLEncoder

/**
 * A search engine and everything Peek needs to drive it: the results-page URL,
 * its (optional) suggestion API, and the hosts whose pages stay inside the app
 * (everything else is handed to the external browser).
 */
data class SearchEngine(
    val id: String,
    val name: String,
    val searchUrlTemplate: String,
    val suggestUrlTemplate: String?,
    val allowHosts: List<String>,
    val privacyNote: String,
    val isPrivate: Boolean = true,
)

/**
 * A search region override, applied through each engine's own URL parameters —
 * the server-side way to say "I'm in another country" without a VPN.
 */
data class Region(
    val id: String,
    val label: String,
    val country: String, // ISO 3166-1 alpha-2, e.g. "US"
    val language: String, // ISO 639-1, e.g. "en"
) {
    val ddgCode: String get() = "$language-${country.lowercase()}" // kl=us-en
    val bingMkt: String get() = "$language-$country" // mkt=en-US
    val qwantLocale: String get() = "${language}_$country" // locale=en_US
    val braveCountry: String get() = country.lowercase() // country=us
    val searxLanguage: String get() = "$language-$country" // language=en-US
}

object Regions {
    val all: List<Region> = listOf(
        Region("us", "United States", "US", "en"),
        Region("gb", "United Kingdom", "GB", "en"),
        Region("ca", "Canada", "CA", "en"),
        Region("au", "Australia", "AU", "en"),
        Region("de", "Germany", "DE", "de"),
        Region("fr", "France", "FR", "fr"),
        Region("es", "Spain", "ES", "es"),
        Region("it", "Italy", "IT", "it"),
        Region("nl", "Netherlands", "NL", "nl"),
        Region("jp", "Japan", "JP", "ja"),
        Region("in", "India", "IN", "en"),
    )

    fun byId(id: String?): Region? = all.firstOrNull { it.id == id }
}

object Engines {

    /** Clean mobile-Chrome UA: some engines reject the default WebView UA (it contains "wv"). */
    const val USER_AGENT: String =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    /**
     * Privacy-friendly engines first, then the big trackers. Startpage is excluded
     * on purpose: its anti-bot wall TLS-fingerprints the WebView and blocks embedded
     * clients ("verify your request") no matter the cookies/headers we control.
     */
    val all: List<SearchEngine> = listOf(
        SearchEngine(
            id = "ddg",
            name = "DuckDuckGo",
            searchUrlTemplate = "https://duckduckgo.com/?q=%s",
            suggestUrlTemplate = "https://duckduckgo.com/ac/?q=%s&type=list",
            allowHosts = listOf("duckduckgo.com", "duck.co"),
            privacyNote = "No tracking, no search profiles",
        ),
        SearchEngine(
            id = "brave",
            name = "Brave Search",
            searchUrlTemplate = "https://search.brave.com/search?q=%s",
            suggestUrlTemplate = "https://search.brave.com/api/suggest?q=%s",
            allowHosts = listOf("brave.com"),
            privacyNote = "Independent index, no profiling",
        ),
        SearchEngine(
            id = "searxng",
            name = "SearXNG",
            searchUrlTemplate = "https://searx.be/search?q=%s",
            suggestUrlTemplate = null, // public instances gate JSON autocomplete behind bot checks
            allowHosts = listOf("searx.be"),
            privacyNote = "Metasearch aggregating many sources, untracked",
        ),
        SearchEngine(
            id = "qwant",
            name = "Qwant",
            searchUrlTemplate = "https://www.qwant.com/?q=%s",
            suggestUrlTemplate = "https://api.qwant.com/v3/suggest/?q=%s&locale=en_US",
            allowHosts = listOf("qwant.com"),
            privacyNote = "European, no tracking cookies",
        ),
        SearchEngine(
            id = "google",
            name = "Google",
            searchUrlTemplate = "https://www.google.com/search?q=%s",
            suggestUrlTemplate = "https://suggestqueries.google.com/complete/search?client=firefox&q=%s",
            allowHosts = listOf("google.com"),
            privacyNote = "Not private — builds a profile on you",
            isPrivate = false,
        ),
        SearchEngine(
            id = "bing",
            name = "Bing",
            searchUrlTemplate = "https://www.bing.com/search?q=%s",
            suggestUrlTemplate = "https://api.bing.com/osjson.aspx?query=%s",
            allowHosts = listOf("bing.com"),
            privacyNote = "Not private — Microsoft tracking",
            isPrivate = false,
        ),
        SearchEngine(
            id = "yandex",
            name = "Yandex",
            searchUrlTemplate = "https://yandex.com/search/?text=%s",
            suggestUrlTemplate = null, // no suggest endpoint reachable/verifiable
            allowHosts = listOf("yandex.com"),
            privacyNote = "Not private — Yandex tracking",
            isPrivate = false,
        ),
    )

    val default: SearchEngine get() = all.first()

    fun byId(id: String): SearchEngine = all.firstOrNull { it.id == id } ?: default

    /**
     * Builds the results URL, applying the universal region override through each
     * engine's own parameters (DuckDuckGo kl=, Brave country=, Qwant locale=,
     * Bing mkt/cc=, Google gl/hl=, SearXNG language=, Yandex lang=).
     */
    fun searchUrl(engine: SearchEngine, query: String, region: Region? = null): String {
        val base = engine.searchUrlTemplate.replace("%s", urlEncode(query))
        if (region == null) return base
        val param = when (engine.id) {
            "ddg" -> "kl=${region.ddgCode}"
            "brave" -> "country=${region.braveCountry}"
            "searxng" -> "language=${region.searxLanguage}"
            "qwant" -> "locale=${region.qwantLocale}"
            "google" -> "gl=${region.country}&hl=${region.language}"
            "bing" -> "mkt=${region.bingMkt}&cc=${region.country}"
            "yandex" -> "lang=${region.language}"
            else -> return base
        }
        return "$base&$param"
    }

    fun suggestUrl(engine: SearchEngine, query: String): String? =
        engine.suggestUrlTemplate?.replace("%s", urlEncode(query))

    /** True when [host] is the engine's own domain (or a subdomain of it). */
    fun isAllowedHost(engine: SearchEngine, host: String): Boolean {
        val h = host.lowercase().trimEnd('.')
        return engine.allowHosts.any { allowed -> h == allowed || h.endsWith(".$allowed") }
    }

    private fun urlEncode(query: String): String =
        URLEncoder.encode(query, "UTF-8").replace("+", "%20")
}
