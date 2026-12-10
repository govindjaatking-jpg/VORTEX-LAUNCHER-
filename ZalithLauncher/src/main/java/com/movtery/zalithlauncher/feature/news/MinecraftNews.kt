package com.movtery.zalithlauncher.feature.news

import com.movtery.zalithlauncher.feature.log.Logging
import com.movtery.zalithlauncher.utils.path.UrlManager
import net.kdt.pojavlaunch.Tools
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class MinecraftNewsItem(
    val title: String,
    val summary: String,
    val date: String,
    val url: String,
    val imageUrl: String?
)

/** Uses the same public Java-edition news feed as the vanilla launcher. */
object MinecraftNews {
    private const val FEED_URL = "https://launchercontent.mojang.com/v2/news.json"
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()
    @Volatile private var cached: List<MinecraftNewsItem> = emptyList()

    fun cached(): List<MinecraftNewsItem> = cached

    fun refresh(): List<MinecraftNewsItem> {
        cached.takeIf { it.isNotEmpty() }?.let { return it }
        val request = Request.Builder().url(FEED_URL)
            .header("User-Agent", "VORTEX-LAUNCHER").header("Accept", "application/json").build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("News HTTP ${response.code}")
                val body = response.body?.string().orEmpty()
                val entries = JSONObject(body).getJSONArray("entries")
                val items = ArrayList<MinecraftNewsItem>()
                for (i in 0 until minOf(entries.length(), 20)) {
                    val entry = entries.getJSONObject(i)
                    val url = entry.optString("readMoreLink").ifBlank { entry.optString("link") }
                    if (url.isBlank()) continue
                    items.add(MinecraftNewsItem(
                        entry.optString("title").ifBlank { "Minecraft" },
                        entry.optString("text").replace(Regex("<[^>]+>"), "").trim(),
                        entry.optString("date"),
                        url,
                        entry.optJSONObject("image")?.optString("url")
                    ))
                }
                cached = items
                items
            }
        } catch (e: Exception) {
            Logging.e("MinecraftNews", "Unable to load official news", e)
            emptyList()
        }
    }
}
