package ir.hesabkhane.app.data

import java.util.Locale
import kotlin.math.roundToInt

data class SmartInsight(
    val title: String,
    val detail: String,
    val tone: String = "neutral"
)

data class MarketPressureIndex(
    val score: Int,
    val usdChangePercent: Double,
    val goldChangePercent: Double,
    val averageChangePercent: Double,
    val label: String
)

object SmartFinanceEngine {
    fun suggestCategory(title: String, isIncome: Boolean): String? =
        suggestCategoryDetails(title, isIncome)?.category

    fun suggestCategoryDetails(title: String, isIncome: Boolean): FinanceCategorySuggestion? =
        IranianCategoryCatalog.suggest(title, isIncome)

    fun analyze(entries: List<FinanceEntry>, now: Long = System.currentTimeMillis()): List<SmartInsight> {
        val dayMillis = 86_400_000L
        val currentStart = now - 30L * dayMillis
        val previousStart = now - 60L * dayMillis
        val recent = entries.filter { it.createdAt in currentStart..now }
        val previous = entries.filter { it.createdAt in previousStart until currentStart }
        if (recent.isEmpty()) {
            return listOf(
                SmartInsight(
                    "هنوز دادهٔ کافی برای تحلیل نیست",
                    "با ثبت چند تراکنش در دفتر، روند هزینه‌ها، دسته‌های پرتکرار و مقایسهٔ ۳۰روزه نمایش داده می‌شود."
                )
            )
        }

        val recentIncome = recent.filter { it.isIncome }.sumOf { it.amount }
        val recentExpenses = recent.filterNot { it.isIncome }
        val recentExpense = recentExpenses.sumOf { it.amount }
        val insights = mutableListOf<SmartInsight>()

        if (recentExpense > recentIncome) {
            insights += SmartInsight(
                "هزینه از درآمد بیشتر بوده",
                "در ۳۰ روز اخیر، هزینه‌ها " + MoneyFormat.formatTomanWithWords(recentExpense - recentIncome) +
                    " بیشتر از درآمد ثبت‌شده بوده‌اند.",
                "warning"
            )
        } else if (recentIncome > 0L) {
            insights += SmartInsight(
                "جریان خالص مثبت است",
                "در ۳۰ روز اخیر، درآمد ثبت‌شده " + MoneyFormat.formatTomanWithWords(recentIncome - recentExpense) +
                    " بیشتر از هزینه‌ها بوده است.",
                "positive"
            )
        }

        val previousExpense = previous.filterNot { it.isIncome }.sumOf { it.amount }
        if (previousExpense > 0L) {
            val delta = (recentExpense - previousExpense).toDouble() / previousExpense.toDouble() * 100.0
            val changeWord = if (delta >= 0.0) "افزایش" else "کاهش"
            insights += SmartInsight(
                "مقایسه با ۳۰ روز قبل",
                "هزینهٔ ثبت‌شده نسبت به بازهٔ ۳۰روزهٔ قبل، حدود " +
                    kotlin.math.abs(delta.roundToInt()) + "٪ " + changeWord + " داشته است.",
                if (delta > 10.0) "warning" else "neutral"
            )
        }

        val topCategory = recentExpenses
            .groupBy { it.category.ifBlank { "متفرقه" } }
            .mapValues { (_, rows) -> rows.sumOf { it.amount } }
            .maxByOrNull { it.value }
        if (topCategory != null && recentExpense > 0L) {
            val share = (topCategory.value.toDouble() / recentExpense.toDouble() * 100.0).roundToInt()
            insights += SmartInsight(
                "بیشترین سهم هزینه",
                "دستهٔ «" + topCategory.key + "» با حدود " + share +
                    "٪ از هزینه‌های ثبت‌شده، بیشترین سهم را در این بازه داشته است."
            )
        }

        val repeated = recentExpenses
            .groupBy { normalize(it.title) }
            .filter { it.key.isNotBlank() && it.value.size >= 3 }
            .maxByOrNull { it.value.size }
        if (repeated != null) {
            insights += SmartInsight(
                "هزینهٔ پرتکرار شناسایی شد",
                "عنوان «" + repeated.value.first().title + "» دست‌کم " + repeated.value.size +
                    " بار در این بازه ثبت شده است. می‌توانی برای آن بودجه یا یادآور بسازی."
            )
        }
        return insights.take(5)
    }

    fun marketPressure(rates: List<MarketRate>): MarketPressureIndex? {
        val usd = rates.firstOrNull { it.id == "usd" }?.changePercent ?: return null
        val gold = rates.firstOrNull { it.id == "gold-18k" }?.changePercent ?: return null
        val average = (usd + gold) / 2.0
        // Illustrative scale: average zero movement = 50; +10% = 100; -10% = 0.
        val score = (50.0 + average * 5.0).roundToInt().coerceIn(0, 100)
        val label = when {
            score >= 80 -> "بالا"
            score >= 60 -> "رو به بالا"
            score >= 40 -> "میانه"
            score >= 20 -> "رو به پایین"
            else -> "پایین"
        }
        return MarketPressureIndex(score, usd, gold, average, label)
    }

    private fun normalize(value: String): String =
        IranianCategoryCatalog.normalize(value)
}
