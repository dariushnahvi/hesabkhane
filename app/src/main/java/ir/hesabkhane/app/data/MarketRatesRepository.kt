package ir.hesabkhane.app.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object MarketRatesRepository {
    private val featuredIds = listOf("usd", "eur", "usdt", "gold-18k", "coin-emami", "azn")

    fun fetchLatest(): List<MarketRate> {
        val connection = URL("https://nerkhara.com/api/v1/latest.json")
            .openConnection() as HttpURLConnection
        connection.connectTimeout = 12_000
        connection.readTimeout = 15_000
        connection.requestMethod = "GET"
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "HesabKhane-Android/0.4")
        return try {
            val code = connection.responseCode
            require(code in 200..299) { "دریافت نرخ‌ها ناموفق بود (HTTP $code)." }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(body)
            val items = root.getJSONArray("items")
            val byId = buildMap {
                for (index in 0 until items.length()) {
                    val item = items.getJSONObject(index)
                    put(item.optString("id"), item)
                }
            }
            featuredIds.mapNotNull { id ->
                val item = byId[id] ?: return@mapNotNull null
                if (!item.has("price")) return@mapNotNull null
                val name = item.optJSONObject("name")?.optString("fa")
                    ?.takeIf { !it.isNullOrBlank() } ?: item.optString("name", id)
                val change = if (item.isNull("change_pct")) null else item.optDouble("change_pct")
                MarketRate(
                    id = id,
                    name = name,
                    price = item.optDouble("price"),
                    unit = item.optString("unit", "IRT"),
                    changePercent = change,
                    updatedUtc = item.optString("updated_utc", root.optString("generated_utc")),
                    stale = item.optBoolean("stale", false)
                )
            }
        } finally {
            connection.disconnect()
        }
    }
}
