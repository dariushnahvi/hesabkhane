package ir.hesabkhane.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.hesabkhane.app.data.AssetItem
import ir.hesabkhane.app.data.FinanceEntry
import ir.hesabkhane.app.data.MarketRate
import ir.hesabkhane.app.data.MoneyFormat
import ir.hesabkhane.app.data.SmartFinanceEngine
import kotlin.math.roundToLong

@Composable
fun CapitalMarketScreen(
    assets: List<AssetItem>,
    rates: List<MarketRate>,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onManageAssets: () -> Unit
) {
    val estimates = assets.map { asset -> asset to estimateAssetValue(asset, rates) }
    val total = estimates.sumOf { (it.second.valueToman ?: it.first.estimatedValue).coerceAtLeast(0L) }
    val rateById = rates.associateBy { it.id }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("سرمایه و ارزش روز دارایی‌ها", fontSize = 19.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("ارزش تخمینی کل", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Text(MoneyFormat.formatTomanWithWords(total), fontSize = 20.sp,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("دارایی‌های قابل قیمت‌گذاری با نرخ مرجع و سایر دارایی‌ها با برآورد دستی جمع شده‌اند.",
                        fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onManageAssets, modifier = Modifier.weight(1f)) { Text("مدیریت دارایی‌ها") }
                OutlinedButton(onClick = onRefresh, enabled = !loading, modifier = Modifier.weight(1f)) {
                    Text(if (loading) "در حال دریافت…" else "به‌روزرسانی نرخ‌ها")
                }
            }
            if (!error.isNullOrBlank()) {
                Text(error, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
            }
        }
        item { Text("دارایی‌های ثبت‌شده", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
        if (estimates.isEmpty()) {
            item {
                Text("هنوز دارایی‌ای ثبت نشده است. طلا، ارز، سکه یا سایر دارایی‌ها را از بخش مدیریت دارایی‌ها اضافه کن.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(14.dp))
            }
        } else {
            items(estimates, key = { it.first.id }) { row ->
                val asset = row.first
                val estimate = row.second
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(asset.title, fontWeight = FontWeight.SemiBold)
                        Text(asset.kind + " · مقدار: " + asset.quantity,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                        Text(MoneyFormat.formatTomanWithWords(estimate.valueToman ?: asset.estimatedValue),
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(estimate.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    }
                }
            }
        }
        item { Text("نرخ‌های مرجع", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
        val displayedRates = listOf("usd", "gold-18k", "coin-emami").mapNotNull(rateById::get)
        if (displayedRates.isEmpty()) {
            item {
                Text("نرخ بازار هنوز دریافت نشده است. اتصال اینترنت را بررسی و نرخ‌ها را به‌روزرسانی کن.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
        } else {
            items(displayedRates, key = { it.id }) { rate ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(rate.name, fontWeight = FontWeight.Medium)
                            Text(if (rate.stale) "دادهٔ قدیمی" else "دریافت‌شده",
                                color = if (rate.stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp)
                        }
                        Text(if (rate.unit == "IRT") MoneyFormat.formatTomanWithWords(rate.price.toLong())
                            else rate.price.toString() + " " + rate.unit, fontWeight = FontWeight.Bold)
                        rate.changePercent?.let { change ->
                            Text("تغییر ۲۴ ساعته: " + "%.2f".format(java.util.Locale.US, change) + "٪",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
        item {
            Text(
                "ارزش روز فقط برای نوع‌های «طلای ۱۸ عیار»، «دلار» و «سکه امامی» با مقدار واردشده محاسبه می‌شود؛ مقدار به‌ترتیب باید بر حسب گرم، دلار یا تعداد باشد. سایر دارایی‌ها از ارزش دستی استفاده می‌کنند. این ارقام تخمینی‌اند.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp
            )
        }
    }
}

@Composable
fun SmartAnalysisScreen(
    entries: List<FinanceEntry>,
    rates: List<MarketRate>,
    loading: Boolean,
    error: String?,
    onRefreshRates: () -> Unit,
    onViewCapital: () -> Unit
) {
    val insights = SmartFinanceEngine.analyze(entries)
    val pressure = SmartFinanceEngine.marketPressure(rates)
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("تحلیل هوشمند مالی", fontSize = 19.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 10.dp))
            Text("تحلیل تراکنش‌های ثبت‌شده به‌صورت محلی؛ بدون ارسال اطلاعات مالی به سرور.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("شاخص فشار دلار و طلا", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (pressure == null) {
                        Text("برای محاسبه، تغییر ۲۴ ساعتهٔ دلار و طلای ۱۸ عیار هر دو باید موجود باشند.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        OutlinedButton(onClick = onRefreshRates, enabled = !loading) {
                            Text(if (loading) "در حال دریافت نرخ‌ها…" else "دریافت نرخ‌های بازار")
                        }
                    } else {
                        Text(pressure.score.toString() + " از ۱۰۰ · " + pressure.label, fontSize = 22.sp,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("دلار: " + "%.2f".format(java.util.Locale.US, pressure.usdChangePercent) +
                            "٪ · طلای ۱۸ عیار: " + "%.2f".format(java.util.Locale.US, pressure.goldChangePercent) + "٪",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("میانگین سادهٔ تغییر این دو نرخ: " +
                            "%.2f".format(java.util.Locale.US, pressure.averageChangePercent) + "٪",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = onRefreshRates, enabled = !loading) {
                            Text(if (loading) "در حال به‌روزرسانی…" else "به‌روزرسانی شاخص")
                        }
                    }
                    if (!error.isNullOrBlank()) {
                        Text(error, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                    }
                }
            }
        }
        item {
            Text("این شاخص رسمی یا پیش‌بینی اقتصادی نیست. میانگین تغییر ۲۴ ساعتهٔ دلار و طلای ۱۸ عیار را به مقیاس ۰ تا ۱۰۰ تبدیل می‌کند؛ اثر تورم، درآمد، هزینهٔ خانوار و سایر بازارها در آن محاسبه نمی‌شود.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("بینش‌های دفتر مالی", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                TextButton(onClick = onViewCapital) { Text("سرمایه و نرخ‌ها") }
            }
        }
        items(insights) { insight ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(insight.title, fontWeight = FontWeight.SemiBold)
                    Text(insight.detail, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
            }
        }
    }
}

private data class AssetEstimate(val valueToman: Long?, val description: String)

private fun estimateAssetValue(asset: AssetItem, rates: List<MarketRate>): AssetEstimate {
    val kind = asset.kind.lowercase(java.util.Locale.ROOT)
    val rateId = when {
        "سکه" in kind || "coin" in kind -> "coin-emami"
        "دلار" in kind || "usd" in kind -> "usd"
        "طلای ۱۸" in kind || "طلا ۱۸" in kind || "18k" in kind || "18 عیار" in kind -> "gold-18k"
        else -> null
    } ?: return AssetEstimate(asset.estimatedValue, "ارزش دستی ثبت‌شده")
    val normalized = MoneyFormat.normalizeDigits(asset.quantity)
        .replace(",", "").replace("٬", "").replace("٫", ".")
    val quantity = Regex("[0-9]+(?:\\.[0-9]+)?").find(normalized)?.value?.toDoubleOrNull()
        ?: return AssetEstimate(asset.estimatedValue, "مقدار قابل تشخیص نیست؛ ارزش دستی نمایش داده شد")
    if (quantity <= 0.0 || !quantity.isFinite()) {
        return AssetEstimate(asset.estimatedValue, "مقدار معتبر نیست؛ ارزش دستی نمایش داده شد")
    }
    val rate = rates.firstOrNull { it.id == rateId }
        ?: return AssetEstimate(asset.estimatedValue, "نرخ متناظر در دسترس نیست؛ ارزش دستی نمایش داده شد")
    val value = rate.price * quantity
    if (!value.isFinite() || value > Long.MAX_VALUE.toDouble()) {
        return AssetEstimate(asset.estimatedValue, "محاسبهٔ نرخ ممکن نشد؛ ارزش دستی نمایش داده شد")
    }
    return AssetEstimate(
        value.roundToLong().coerceAtLeast(0L),
        "برآورد بر اساس نرخ " + rate.name + if (rate.stale) " (دادهٔ قدیمی)" else ""
    )
}