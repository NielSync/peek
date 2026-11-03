package com.peek.search.data

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Fetches search suggestions from an engine's public suggest API. */
class SuggestClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    /** Returns suggestions, or an empty list on any failure. Never throws. */
    fun fetch(engine: SearchEngine, query: String): List<String> {
        val url = Engines.suggestUrl(engine, query) ?: return emptyList()
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", Engines.USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string() ?: return emptyList()
                parseSuggestions(body)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {

        /**
         * Universal parser covering every shape seen in the wild:
         *  - OpenSearch style: ["query", ["s1", "s2", ...]] (DuckDuckGo, Brave, Ecosia)
         *  - {"suggestions": [...]} (Startpage-style, if it comes back)
         *  - Qwant style: {"status":.., "data": {"items": [{"value": ".."}]}}
         */
        fun parseSuggestions(body: String): List<String> {
            val trimmed = body.trim()
            if (trimmed.isEmpty()) return emptyList()
            return try {
                when {
                    trimmed.startsWith("[") -> parseArray(JSONArray(trimmed))
                    trimmed.startsWith("{") -> parseObject(JSONObject(trimmed))
                    else -> emptyList()
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

        private fun parseArray(root: JSONArray): List<String> =
            if (root.length() >= 2 && root.opt(1) is JSONArray) {
                mapItems(root.getJSONArray(1))
            } else {
                mapItems(root)
            }

        private fun parseObject(root: JSONObject): List<String> = when {
            root.has("suggestions") -> mapItems(root.optJSONArray("suggestions") ?: JSONArray())
            root.has("data") -> {
                val data = root.optJSONObject("data")
                (data?.optJSONArray("items") ?: data?.optJSONArray("suggestions"))
                    ?.let { mapItems(it) } ?: emptyList()
            }
            else -> emptyList()
        }

        private fun mapItems(items: JSONArray): List<String> = buildList {
            for (i in 0 until items.length()) {
                val text = when (val item = items.opt(i)) {
                    is String -> item
                    is JSONObject -> sequenceOf("phrase", "text", "value", "suggestion")
                        .map { item.optString(it) }
                        .firstOrNull { it.isNotBlank() }
                    else -> null
                }
                if (!text.isNullOrBlank() && text !in this) add(text)
            }
        }
    }
}
