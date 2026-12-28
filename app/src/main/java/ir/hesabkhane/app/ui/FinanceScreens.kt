package ir.hesabkhane.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.hesabkhane.app.data.AccountTransfer
import ir.hesabkhane.app.data.BankSmsParser
import ir.hesabkhane.app.data.BankSmsRecord
import ir.hesabkhane.app.data.BankSmsStatus
import ir.hesabkhane.app.data.BankSmsUnit
import ir.hesabkhane.app.data.DateDisplay
import ir.hesabkhane.app.data.AssetItem
import ir.hesabkhane.app.data.FinanceAccount
import ir.hesabkhane.app.data.FinanceEntry
import ir.hesabkhane.app.data.InstallmentPlan
import ir.hesabkhane.app.data.IranianCategoryCatalog
import ir.hesabkhane.app.data.MarketRate
import ir.hesabkhane.app.data.MoneyFormat
import ir.hesabkhane.app.data.SavingGoal
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private data class FlowChartBucket(
    val label: String,
    val periodLabel: String,
    val net: Long
)

@Composable
fun HomeScreen(
    entries: List<FinanceEntry>,
    goals: List<SavingGoal>,
    income: Long,
    expense: Long,
    balance: Long,
    accounts: List<FinanceAccount>,
    accountBalances: Map<String, Long>,
    bankSmsRecords: List<BankSmsRecord>,
    onAdd: () -> Unit,
    onGoToTransactions: () -> Unit,
    onGoToAccounts: () -> Unit,
    onGoToBankSms: () -> Unit
) {
    var flowRange by rememberSaveable { mutableStateOf("7D") }
    var selectedFlowIndex by rememberSaveable { mutableStateOf(-1) }
    val flowBuckets = remember(entries, flowRange) {
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val faLocale = Locale.forLanguageTag("fa-IR")

        when (flowRange) {
            "30D" -> (29 downTo 0).map { offset ->
                val start = Calendar.getInstance().apply {
                    timeInMillis = todayStart
                    add(Calendar.DAY_OF_YEAR, -offset)
                }.timeInMillis
                val end = Calendar.getInstance().apply {
                    timeInMillis = start
                    add(Calendar.DAY_OF_YEAR, 1)
                }.timeInMillis
                val net = entries.asSequence()
                    .filter { it.createdAt >= start && it.createdAt < end }
                    .sumOf { if (it.isIncome) it.amount else -it.amount }
                FlowChartBucket(
                    label = java.text.SimpleDateFormat("d", faLocale).format(Date(start)),
                    periodLabel = DateDisplay.format(start),
                    net = net
                )
            }

            "6M" -> (5 downTo 0).map { monthOffset ->
                val start = Calendar.getInstance().apply {
                    timeInMillis = todayStart
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, -monthOffset)
                }.timeInMillis
                val end = Calendar.getInstance().apply {
                    timeInMillis = start
                    add(Calendar.MONTH, 1)
                }.timeInMillis
                val net = entries.asSequence()
                    .filter { it.createdAt >= start && it.createdAt < end }
                    .sumOf { if (it.isIncome) it.amount else -it.amount }
                FlowChartBucket(
                    label = java.text.SimpleDateFormat("MMM", faLocale).format(Date(start)),
                    periodLabel = java.text.SimpleDateFormat("MMMM yyyy", faLocale).format(Date(start)),
                    net = net
                )
            }

            else -> (6 downTo 0).map { offset ->
                val start = Calendar.getInstance().apply {
                    timeInMillis = todayStart
                    add(Calendar.DAY_OF_YEAR, -offset)
                }.timeInMillis
                val end = Calendar.getInstance().apply {
                    timeInMillis = start
                    add(Calendar.DAY_OF_YEAR, 1)
                }.timeInMillis
                val net = entries.asSequence()
                    .filter { it.createdAt >= start && it.createdAt < end }
                    .sumOf { if (it.isIncome) it.amount else -it.amount }
                FlowChartBucket(
                    label = java.text.SimpleDateFormat("EEE", faLocale).format(Date(start)),
                    periodLabel = DateDisplay.format(start),
                    net = net
                )
            }
        }
    }
    val chartScale = (flowBuckets.maxOfOrNull { kotlin.math.abs(it.net.toDouble()) } ?: 0.0)
        .coerceAtLeast(1.0)
    val flowNet = flowBuckets.sumOf { it.net }
    val selectedFlowBucket = flowBuckets.getOrNull(selectedFlowIndex)
    val flowRangeLabel = when (flowRange) {
        "30D" -> "۳۰ روز اخیر"
        "6M" -> "۶ ماه اخیر"
        else -> "۷ روز اخیر"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = HesabKhaneSpacing.md,
            vertical = HesabKhaneSpacing.sm
        ),
        verticalArrangement = Arrangement.spacedBy(HesabKhaneSpacing.md)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("نمای کلی حساب‌خانه", style = MaterialTheme.typography.titleLarge)
                    Text(
                        DateDisplay.format(System.currentTimeMillis()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        "خانه",
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(HesabKhaneSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(HesabKhaneSpacing.sm)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "موجودی کل حساب‌ها",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "◉",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    AnimatedMoneyText(
                        value = balance,
                        includeCurrencyLabel = true,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    AnimatedMoneyText(
                        value = balance,
                        wordsOnly = true,
                        includeCurrencyLabel = true,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .82f)
                    )
                    Spacer(Modifier.height(HesabKhaneSpacing.xs))
                    Row(horizontalArrangement = Arrangement.spacedBy(HesabKhaneSpacing.sm)) {
                        HomeSummaryMetric(
                            label = "کل درآمد ثبت‌شده",
                            value = income,
                            valueColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        HomeSummaryMetric(
                            label = "کل هزینهٔ ثبت‌شده",
                            value = expense,
                            valueColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HesabKhaneSpacing.sm)
            ) {
                HomeActionTile(
                    title = "ثبت تراکنش",
                    subtitle = "درآمد یا هزینهٔ جدید",
                    mark = "＋",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onAdd
                )
                HomeActionTile(
                    title = "تراکنش‌ها",
                    subtitle = "مشاهده و ویرایش دفتر",
                    mark = "↗",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onGoToTransactions
                )
            }
            Spacer(Modifier.height(HesabKhaneSpacing.sm))
            OutlinedButton(
                onClick = onGoToAccounts,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("حساب‌ها و انتقال وجه")
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(HesabKhaneSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(HesabKhaneSpacing.sm)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("روند خالص جریان پول", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "ورودی و خروجی در " + flowRangeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (flowNet >= 0L) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                (if (flowNet > 0L) "+" else "") +
                                    MoneyFormat.formatToman(flowNet) + " " + MoneyFormat.currencyLabel(),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (flowNet >= 0L) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(HesabKhaneSpacing.xs)) {
                        FilterChip(
                            selected = flowRange == "7D",
                            onClick = {
                                flowRange = "7D"
                                selectedFlowIndex = -1
                            },
                            label = { Text("۷ روز") }
                        )
                        FilterChip(
                            selected = flowRange == "30D",
                            onClick = {
                                flowRange = "30D"
                                selectedFlowIndex = -1
                            },
                            label = { Text("۳۰ روز") }
                        )
                        FilterChip(
                            selected = flowRange == "6M",
                            onClick = {
                                flowRange = "6M"
                                selectedFlowIndex = -1
                            },
                            label = { Text("۶ ماه") }
                        )
                    }

                    val isThirtyDayRange = flowRange == "30D"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isThirtyDayRange) Modifier.horizontalScroll(rememberScrollState())
                                else Modifier
                            )
                            .height(94.dp),
                        horizontalArrangement = Arrangement.spacedBy(
                            if (isThirtyDayRange) 4.dp else HesabKhaneSpacing.xs
                        ),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        flowBuckets.forEachIndexed { index, bucket ->
                            val barHeight = if (bucket.net == 0L) 5f else
                                (8f + (kotlin.math.abs(bucket.net.toDouble()) / chartScale * 58.0).toFloat())
                                    .coerceIn(8f, 66f)
                            val isSelected = selectedFlowIndex == index
                            val itemWidth = if (isThirtyDayRange) Modifier.width(19.dp) else Modifier.weight(1f)
                            Column(
                                modifier = itemWidth.clickable {
                                    selectedFlowIndex = if (isSelected) -1 else index
                                },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    Modifier.fillMaxWidth().height(70.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth(if (isSelected) .82f else .56f)
                                            .height(barHeight.dp),
                                        color = if (bucket.net >= 0L) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.error,
                                        shape = RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp),
                                        tonalElevation = if (isSelected) 2.dp else 0.dp
                                    ) {}
                                }
                                Text(
                                    bucket.label,
                                    style = if (isThirtyDayRange) MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp
                                    ) else MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    val selectedFlowText = selectedFlowBucket?.let { bucket ->
                        bucket.periodLabel + ": " +
                            (if (bucket.net > 0L) "+" else "") +
                            MoneyFormat.formatToman(bucket.net) + " " + MoneyFormat.currencyLabel()
                    } ?: "برای مشاهدهٔ جزئیات، یکی از ستون‌های نمودار را لمس کن."
                    Text(
                        selectedFlowText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(HesabKhaneSpacing.md)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                Modifier.width(8.dp).height(8.dp),
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(50)
                            ) {}
                            Text("خالص مثبت", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                Modifier.width(8.dp).height(8.dp),
                                color = MaterialTheme.colorScheme.error,
                                shape = RoundedCornerShape(50)
                            ) {}
                            Text("خالص منفی", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item { BankSmsHomeCard(records = bankSmsRecords, onOpen = onGoToBankSms) }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle("حساب‌های شما")
                Text(
                    "${accounts.size} حساب",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (accounts.isEmpty()) {
            item {
                EmptyCard(
                    "هنوز حسابی نساخته‌ای",
                    "حساب بانکی، کیف پول یا موجودی نقدی را اضافه کن تا ماندهٔ کل دقیق‌تر نمایش داده شود."
                )
            }
        } else {
            items(accounts, key = { it.id }) { account ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(HesabKhaneSpacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(HesabKhaneSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    account.name.trim().firstOrNull()?.toString() ?: "•",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(account.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    accountTypeLabel(account.type),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            MoneyFormat.formatToman(accountBalances[account.id] ?: account.openingBalance) +
                                " " + MoneyFormat.currencyLabel(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            SectionTitle("آخرین تراکنش‌ها")
        }
        if (entries.isEmpty()) {
            item {
                EmptyCard(
                    "هنوز تراکنشی ثبت نشده است",
                    "اولین درآمد یا هزینه را ثبت کن تا گزارش مالی‌ات شکل بگیرد."
                )
            }
        } else {
            items(entries.take(5), key = { it.id }) {
                EntryRow(it, accounts.firstOrNull { account -> account.id == it.accountId }?.name.orEmpty())
            }
            item {
                OutlinedButton(
                    onClick = onGoToTransactions,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("مشاهدهٔ همهٔ تراکنش‌ها")
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle("هدف‌های پس‌انداز")
                Text(
                    "${goals.size} هدف",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (goals.isEmpty()) {
            item {
                EmptyCard("هنوز هدف پس‌اندازی نداری", "برای سفر، خرید وسیله یا صندوق اضطراری یک هدف بساز.")
            }
        } else {
            items(goals.take(3), key = { it.id }) { GoalRow(it) }
        }
    }
}

@Composable
private fun HomeSummaryMetric(
    label: String,
    value: Long,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface.copy(alpha = .76f),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            Modifier.fillMaxWidth().padding(HesabKhaneSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            AnimatedMoneyText(
                value = value,
                includeCurrencyLabel = true,
                style = MaterialTheme.typography.titleSmall,
                color = valueColor
            )
        }
    }
}

@Composable
private fun HomeActionTile(
    title: String,
    subtitle: String,
    mark: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) .97f else 1f,
        animationSpec = tween(durationMillis = 105),
        label = "home-action-press"
    )
    Card(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            Modifier.fillMaxWidth().padding(HesabKhaneSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(HesabKhaneSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(mark, style = MaterialTheme.typography.headlineSmall, color = contentColor)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = contentColor)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = contentColor.copy(alpha = .78f))
            }
        }
    }
}

@Composable
private fun BankSmsHomeCard(records: List<BankSmsRecord>, onOpen: () -> Unit) {
    val pendingCount = records.count {
        it.status == BankSmsStatus.PENDING || it.status == BankSmsStatus.SUSPICIOUS
    }
    val latest = records.maxByOrNull { it.transactionAt ?: it.receivedAt }
    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("پیامک‌های مالی", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Surface(color = if (pendingCount > 0) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50)) {
                    Text(pendingCount.toString() + " منتظر بررسی", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        fontSize = 10.sp, color = if (pendingCount > 0) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            if (latest == null) {
                Text("هنوز پیامک مالی در صف بررسی نیست. پیامک بانک را با حساب‌خانه به اشتراک بگذار یا صندوق ورودی را بررسی کن.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            } else {
                Text(latest.bankName + " · " + latest.kind.name.replace('_', ' '), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                latest.amount?.let { raw ->
                    val toman = BankSmsParser.toToman(raw, latest.amountUnit)
                    if (toman != null) {
                        Text(MoneyFormat.formatToman(toman) + " " + MoneyFormat.currencyLabel(),
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(MoneyFormat.amountInWords(toman) + " " + MoneyFormat.currencyLabel(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    } else {
                        val unit = when (latest.amountUnit) {
                            BankSmsUnit.RIAL -> "ریال"
                            BankSmsUnit.TOMAN -> "تومان"
                            BankSmsUnit.UNKNOWN -> "واحد نامشخص"
                        }
                        Text(MoneyFormat.formatRawAmountWithWords(raw, unit), color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
            Button(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                Text("باز کردن صف بررسی")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionsScreen(
    entries: List<FinanceEntry>,
    accounts: List<FinanceAccount>,
    onAdd: () -> Unit,
    onEdit: (FinanceEntry) -> Unit,
    onDelete: (FinanceEntry) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var kindFilter by rememberSaveable { mutableStateOf("all") }
    var accountFilter by rememberSaveable { mutableStateOf("__all_accounts__") }
    var periodFilter by rememberSaveable { mutableStateOf("all") }
    var startDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var endDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var showStartPicker by rememberSaveable { mutableStateOf(false) }
    var showEndPicker by rememberSaveable { mutableStateOf(false) }
    val accountOptions = remember(accounts) {
        listOf(FinanceAccount("__all_accounts__", "همه حساب‌ها", "cash")) + accounts
    }
    val monthStart = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val threeMonthsAgo = Calendar.getInstance().apply { add(Calendar.MONTH, -3) }.timeInMillis
    val endExclusive = endDate?.let { date ->
        Calendar.getInstance().apply {
            timeInMillis = date
            add(Calendar.DAY_OF_MONTH, 1)
        }.timeInMillis
    }
    val invalidCustomRange = startDate != null && endDate != null && startDate!! > endDate!!
    val filteredEntries = entries.filter { entry ->
        val matchesQuery = query.isBlank() ||
            entry.title.contains(query.trim(), ignoreCase = true) ||
            entry.category.contains(query.trim(), ignoreCase = true) ||
            IranianCategoryCatalog.matchesCategorySearch(entry.category, query, entry.isIncome) ||
            entry.note.contains(query.trim(), ignoreCase = true)
        val matchesKind = kindFilter == "all" ||
            (kindFilter == "income" && entry.isIncome) ||
            (kindFilter == "expense" && !entry.isIncome)
        val matchesAccount = accountFilter == "__all_accounts__" || entry.accountId == accountFilter
        val matchesPeriod = when (periodFilter) {
            "month" -> entry.createdAt >= monthStart
            "three_months" -> entry.createdAt >= threeMonthsAgo
            "custom" -> !invalidCustomRange &&
                (startDate == null || entry.createdAt >= startDate!!) &&
                (endExclusive == null || entry.createdAt < endExclusive)
            else -> true
        }
        matchesQuery && matchesKind && matchesAccount && matchesPeriod
    }.sortedByDescending { it.createdAt }

    // One scroll container owns the header, filters, empty state and transaction list.
    // This prevents the empty-state card from being clipped below the available viewport.
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("تراکنش‌ها", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Button(onClick = onAdd) { Text("＋ جدید") }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("جست‌وجوی عنوان یا دسته‌بندی") },
                singleLine = true
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                FilterChip(
                    selected = kindFilter == "all",
                    onClick = { kindFilter = "all" },
                    label = { Text("همه", maxLines = 1) }
                )
                FilterChip(
                    selected = kindFilter == "income",
                    onClick = { kindFilter = "income" },
                    label = { Text("درآمد", maxLines = 1) }
                )
                FilterChip(
                    selected = kindFilter == "expense",
                    onClick = { kindFilter = "expense" },
                    label = { Text("هزینه", maxLines = 1) }
                )
            }
        }
        item {
            AccountSelector(accountOptions, accountFilter, "حساب", { accountFilter = it })
        }
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = periodFilter == "all",
                    onClick = { periodFilter = "all" },
                    label = { Text("همه زمان", maxLines = 1) }
                )
                FilterChip(
                    selected = periodFilter == "month",
                    onClick = { periodFilter = "month" },
                    label = { Text("این ماه", maxLines = 1) }
                )
                FilterChip(
                    selected = periodFilter == "three_months",
                    onClick = { periodFilter = "three_months" },
                    label = { Text("سه ماه اخیر", maxLines = 1) }
                )
                FilterChip(
                    selected = periodFilter == "custom",
                    onClick = { periodFilter = "custom" },
                    label = { Text("دلخواه", maxLines = 1) }
                )
            }
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { showStartPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(startDate?.let { "از ${formatDate(it)}" } ?: "از تاریخ", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showEndPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(endDate?.let { "تا ${formatDate(it)}" } ?: "تا تاریخ", maxLines = 1)
                }
            }
            if (startDate != null || endDate != null) {
                TextButton(
                    onClick = {
                        startDate = null
                        endDate = null
                        periodFilter = "all"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("پاک‌کردن فیلتر تاریخ")
                }
            }
        }
        if (invalidCustomRange && periodFilter == "custom") {
            item {
                Text(
                    "تاریخ شروع باید قبل از تاریخ پایان باشد.",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 11.sp
                )
            }
        }
        item {
            Text(
                "${filteredEntries.size} تراکنش",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
        when {
            entries.isEmpty() -> item {
                EmptyCard(
                    "فهرست تراکنش‌ها خالی است",
                    "برای شروع یک درآمد یا هزینه ثبت کن."
                )
            }
            filteredEntries.isEmpty() -> item {
                EmptyCard(
                    "تراکنشی پیدا نشد",
                    "عبارت جست‌وجو یا فیلترها را تغییر بده."
                )
            }
            else -> items(filteredEntries, key = { it.id }) { entry ->
                EntryRow(
                    entry = entry,
                    accountName = accounts.firstOrNull { it.id == entry.accountId }?.name.orEmpty(),
                    onEdit = { onEdit(entry) },
                    onDelete = { onDelete(entry) }
                )
            }
        }
    }

    if (showStartPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = startDate?.let(::localDateToUtcMillis)
                ?: endDate?.let(::localDateToUtcMillis)
                ?: localDateToUtcMillis(System.currentTimeMillis())
        )
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        startDate = utcDateToLocalDayStart(it)
                        periodFilter = "custom"
                    }
                    showStartPicker = false
                }) { Text("انتخاب شروع") }
            },
            dismissButton = { TextButton(onClick = { showStartPicker = false }) { Text("انصراف") } }
        ) {
            DatePicker(state = pickerState, showModeToggle = false)
        }
    }
    if (showEndPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = endDate?.let(::localDateToUtcMillis)
                ?: startDate?.let(::localDateToUtcMillis)
                ?: localDateToUtcMillis(System.currentTimeMillis())
        )
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        endDate = utcDateToLocalDayStart(it)
                        periodFilter = "custom"
                    }
                    showEndPicker = false
                }) { Text("انتخاب پایان") }
            },
            dismissButton = { TextButton(onClick = { showEndPicker = false }) { Text("انصراف") } }
        ) {
            DatePicker(state = pickerState, showModeToggle = false)
        }
    }
}

@Composable
fun AccountsScreen(
    accounts: List<FinanceAccount>,
    accountBalances: Map<String, Long>,
    transfers: List<AccountTransfer>,
    accountsById: Map<String, FinanceAccount>,
    onAdd: () -> Unit,
    onEdit: (FinanceAccount) -> Unit,
    onTransfer: () -> Unit
) {
    val accountTransfers = transfers.filter {
        accountsById.containsKey(it.fromAccountId) && accountsById.containsKey(it.toAccountId)
    }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("حساب‌ها و کیف‌پول‌ها", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onAdd, modifier = Modifier.weight(1f)) { Text("＋ حساب جدید") }
                OutlinedButton(onClick = onTransfer, modifier = Modifier.weight(1f), enabled = accounts.size >= 2) { Text("انتقال وجه") }
            }
        }
        items(accounts, key = { it.id }) { account ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(account.name, fontWeight = FontWeight.Bold)
                        Text(accountTypeLabel(account.type), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Text("موجودی اولیه: ${MoneyFormat.formatTomanWithWords(account.openingBalance)}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${MoneyFormat.formatTomanWithWords(accountBalances[account.id] ?: account.openingBalance)}",
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("${MoneyFormat.currencyLabel()}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                        TextButton(onClick = { onEdit(account) }) { Text("ویرایش حساب") }
                    }
                }
            }
        }
        item { SectionTitle("انتقال‌های اخیر") }
        if (accountTransfers.isEmpty()) {
            item { EmptyCard("هنوز انتقالی ثبت نشده است", "انتقال بین حساب‌ها را ثبت کن تا موجودی هر حساب جداگانه محاسبه شود.") }
        } else {
            items(accountTransfers.sortedByDescending { it.createdAt }.take(10), key = { it.id }) { transfer ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${accountsById[transfer.fromAccountId]?.name ?: "حساب حذف‌شده"} ← ${accountsById[transfer.toAccountId]?.name ?: "حساب حذف‌شده"}",
                            fontWeight = FontWeight.SemiBold)
                        Text("${MoneyFormat.formatTomanWithWords(transfer.amount)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        if (transfer.note.isNotBlank()) Text(transfer.note, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Text(formatDate(transfer.createdAt), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavingsScreen(
    goals: List<SavingGoal>,
    accounts: List<FinanceAccount>,
    withdrawableAmounts: Map<String, Long>,
    onAdd: () -> Unit,
    onEdit: (SavingGoal) -> Unit,
    onContribute: (SavingGoal) -> Unit,
    onWithdraw: (SavingGoal) -> Unit,
    onDelete: (SavingGoal) -> Unit
) {
    var pendingGoalDelete by remember { mutableStateOf<SavingGoal?>(null) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text("هدف‌های پس‌انداز", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Button(onClick = onAdd) { Text("＋ هدف جدید") }
        }
        if (goals.isEmpty()) EmptyCard("هنوز هدفی نساخته‌ای", "مثلاً برای سفر، خرید وسیله یا صندوق اضطراری هدف بساز.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
            items(goals, key = { it.id }) { goal ->
                val withdrawable = withdrawableAmounts[goal.id] ?: 0L
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(goal.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("آخرین حساب واریز: ${accounts.firstOrNull { it.id == goal.accountId }?.name ?: "نامشخص"}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        GoalProgress(goal)
                        Text("موجودی واقعی قابل برداشت: ${MoneyFormat.formatTomanWithWords(withdrawable)}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(onClick = { onEdit(goal) }) { Text("ویرایش") }
                            OutlinedButton(onClick = { onContribute(goal) }) { Text("افزودن") }
                            OutlinedButton(onClick = { onWithdraw(goal) }, enabled = withdrawable > 0L) { Text("برداشت") }
                            TextButton(onClick = { pendingGoalDelete = goal }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
    }
    pendingGoalDelete?.let { goal ->
        ConfirmActionDialog(
            title = "حذف هدف پس‌انداز؟",
            message = "هدف حذف می‌شود و فقط ماندهٔ برداشت‌نشدهٔ آن به حساب‌های مبدأ برمی‌گردد. تراکنش‌ها و انتقال‌های قبلی پاک نمی‌شوند.",
            onDismiss = { pendingGoalDelete = null },
            onConfirm = { pendingGoalDelete = null; onDelete(goal) }
        )
    }
}
@Composable
fun ReportsScreen(entries:List<FinanceEntry>,assets:List<AssetItem>) {
    var from by rememberSaveable { mutableStateOf(Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH,1);set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)
    }.timeInMillis) }
    var to by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var pickFrom by rememberSaveable { mutableStateOf(false) }; var pickTo by rememberSaveable { mutableStateOf(false) }
    val endExclusive=Calendar.getInstance().apply { timeInMillis=to;add(Calendar.DAY_OF_MONTH,1) }.timeInMillis
    val current=entries.filter { it.createdAt>=from && it.createdAt<endExclusive }
    val duration=(endExclusive-from).coerceAtLeast(86_400_000L)
    val previous=entries.filter { it.createdAt>=from-duration && it.createdAt<from }
    val income=current.filter { it.isIncome }.sumOf { it.amount }
    val expense=current.filterNot { it.isIncome }.sumOf { it.amount }
    val oldIncome=previous.filter { it.isIncome }.sumOf { it.amount }
    val oldExpense=previous.filterNot { it.isIncome }.sumOf { it.amount }
    val categories=current.filterNot { it.isIncome }.groupBy { it.category }.mapValues { it.value.sumOf { row->row.amount } }
        .toList().sortedByDescending { it.second }.take(8)
    val maxCategory=categories.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
    val dateFmt=java.text.SimpleDateFormat("yyyy/MM/dd",java.util.Locale("fa"))
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),contentPadding=PaddingValues(bottom=18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
            Text("گزارش مالی",fontSize=18.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=10.dp))
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick={pickFrom=true},modifier=Modifier.weight(1f)){Text("از: ${dateFmt.format(Date(from))}")}
                OutlinedButton(onClick={pickTo=true},modifier=Modifier.weight(1f)){Text("تا: ${dateFmt.format(Date(to))}")}
            }
        }
        item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            MetricCard("درآمد",income,MaterialTheme.colorScheme.primary,Modifier.weight(1f));MetricCard("هزینه",expense,MaterialTheme.colorScheme.error,Modifier.weight(1f))
        } }
        item { MetricCard("خالص این بازه",income-expense,if(income>=expense)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,Modifier.fillMaxWidth()) }
        item {
            Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text("مقایسه با بازهٔ قبلی هم‌طول",fontWeight=FontWeight.Bold)
                    Text("درآمد قبلی: ${MoneyFormat.formatTomanWithWords(oldIncome)}",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp)
                    Text("هزینهٔ قبلی: ${MoneyFormat.formatTomanWithWords(oldExpense)}",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp)
                    Text("خالص قبلی: ${MoneyFormat.formatTomanWithWords(oldIncome-oldExpense)}",
                        color=if(oldIncome>=oldExpense)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,fontWeight=FontWeight.SemiBold)
                }
            }
        }
        item { MetricCard("ارزش تقریبی دارایی‌ها",assets.sumOf { it.estimatedValue },MaterialTheme.colorScheme.onSurface,Modifier.fillMaxWidth()) }
        item { SectionTitle("هزینه بر اساس دسته‌بندی") }
        if(categories.isEmpty()) item { EmptyCard("هزینه‌ای در این بازه ثبت نشده","بازهٔ گزارش یا تراکنش‌ها را بررسی کن.") }
        else items(categories,key={it.first}) { (category,amount)->
            Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    Text(category,fontWeight=FontWeight.Medium);Text("${MoneyFormat.formatTomanWithWords(amount)}",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp)
                }
                AnimatedProgressIndicator(
                    progress = (amount.toFloat() / maxCategory).coerceIn(0f, 1f),
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
    if(pickFrom) {
        val state=rememberDatePickerState(initialSelectedDateMillis=from)
        DatePickerDialog(onDismissRequest={pickFrom=false},
            confirmButton={TextButton(onClick={state.selectedDateMillis?.let{from=it};if(from>to)to=from;pickFrom=false}){Text("انتخاب شروع")}},
            dismissButton={TextButton(onClick={pickFrom=false}){Text("انصراف")}}){DatePicker(state=state,showModeToggle=false)}
    }
    if(pickTo) {
        val state=rememberDatePickerState(initialSelectedDateMillis=to)
        DatePickerDialog(onDismissRequest={pickTo=false},
            confirmButton={TextButton(onClick={state.selectedDateMillis?.let{to=it};if(to<from)from=to;pickTo=false}){Text("انتخاب پایان")}},
            dismissButton={TextButton(onClick={pickTo=false}){Text("انصراف")}}){DatePicker(state=state,showModeToggle=false)}
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InstallmentsScreen(
    plans: List<InstallmentPlan>,
    accounts: List<FinanceAccount>,
    remindersEnabled: Boolean,
    onAdd: () -> Unit,
    onEdit: (InstallmentPlan) -> Unit,
    onMarkPaid: (InstallmentPlan) -> Unit,
    onDelete: (InstallmentPlan) -> Unit,
    onEnableReminders: () -> Unit
) {
    var pendingPlanDelete by remember { mutableStateOf<InstallmentPlan?>(null) }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("اقساط و بدهی‌ها", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAdd, modifier = Modifier.weight(1f)) { Text("＋ ثبت قسط") }
                OutlinedButton(onClick = onEnableReminders, modifier = Modifier.weight(1f)) {
                    Text(if (remindersEnabled) "یادآورها فعال‌اند" else "فعال‌سازی یادآور")
                }
            }
        }
        if (plans.isEmpty()) item { EmptyCard("قسط یا بدهی ثبت نشده", "خریدهای اقساطی و سررسیدهایشان را اینجا مدیریت کن.") }
        else items(plans, key = { it.id }) { plan ->
            val remainingCount = (plan.totalPeriods - plan.paidPeriods).coerceAtLeast(0)
            val remainingAmount = (plan.totalAmount - plan.paidAmount).coerceAtLeast(0L)
            val overdue = remainingCount > 0 && plan.nextDueAt < System.currentTimeMillis()
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(plan.title, fontWeight = FontWeight.Bold)
                        Text(if (remainingCount == 0) "تسویه‌شده" else if (overdue) "سررسید گذشته" else "فعال",
                            color = if (remainingCount == 0) MaterialTheme.colorScheme.primary else if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    Text("کل: ${MoneyFormat.formatTomanWithWords(plan.totalAmount)}", fontSize = 12.sp)
                    Text("حساب پرداخت: ${accounts.firstOrNull { it.id == plan.accountId }?.name ?: "حساب نامشخص"}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Text("هر قسط: ${MoneyFormat.formatTomanWithWords(plan.installmentAmount)}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Text("پرداخت‌شده: ${plan.paidPeriods} از ${plan.totalPeriods} قسط", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Text("باقی‌مانده: ${MoneyFormat.formatTomanWithWords(remainingAmount)}", fontWeight = FontWeight.SemiBold)
                    if (remainingCount > 0) Text("سررسید بعدی: ${formatDate(plan.nextDueAt)}", color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    AnimatedProgressIndicator(
                        progress = if (plan.totalPeriods <= 0) 0f else
                            (plan.paidPeriods.toFloat() / plan.totalPeriods).coerceIn(0f, 1f),
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedButton(onClick = { onMarkPaid(plan) }, enabled = remainingCount > 0) { Text("پرداخت قسط") }
                        TextButton(onClick = { onEdit(plan) }) { Text("ویرایش") }
                        TextButton(onClick = { pendingPlanDelete = plan }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
    pendingPlanDelete?.let { plan ->
        ConfirmActionDialog(
            title = "حذف برنامهٔ قسط؟",
            message = "خود برنامه و یادآورهای آن حذف می‌شوند؛ تراکنش‌های پرداخت‌شده در دفتر باقی می‌مانند و دیگر به این برنامه متصل نخواهند بود.",
            onDismiss = { pendingPlanDelete = null },
            onConfirm = { pendingPlanDelete = null; onDelete(plan) }
        )
    }
}

@Composable
fun AssetsScreen(assets: List<AssetItem>, onAdd: () -> Unit, onEdit: (AssetItem) -> Unit, onDelete: (AssetItem) -> Unit) {
    var pendingAssetDelete by remember { mutableStateOf<AssetItem?>(null) }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("دارایی‌ها", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 10.dp))
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("＋ ثبت دارایی") }
            MetricCard("ارزش تقریبی کل", assets.sumOf { it.estimatedValue }, MaterialTheme.colorScheme.primary, Modifier.fillMaxWidth())
        }
        if (assets.isEmpty()) item { EmptyCard("دارایی‌ای ثبت نشده", "طلا، خودرو، ملک یا سایر دارایی‌ها را با ارزش تقریبی ثبت کن.") }
        else items(assets, key = { it.id }) { asset ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(asset.title, fontWeight = FontWeight.Bold)
                        Text(asset.kind, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    Text("مقدار: ${asset.quantity}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Text("${MoneyFormat.formatTomanWithWords(asset.estimatedValue)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    if (asset.note.isNotBlank()) Text(asset.note, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Row(Modifier.align(Alignment.End)) {
                        TextButton(onClick = { onEdit(asset) }) { Text("ویرایش") }
                        TextButton(onClick = { pendingAssetDelete = asset }) { Text("حذف دارایی", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
    pendingAssetDelete?.let { asset ->
        ConfirmActionDialog(
            title = "حذف دارایی؟",
            message = "دارایی «" + asset.title + "» از فهرست ارزش دارایی‌ها حذف می‌شود. تراکنش‌های مالی مرتبط به‌صورت خودکار تغییر نمی‌کنند.",
            onDismiss = { pendingAssetDelete = null },
            onConfirm = { pendingAssetDelete = null; onDelete(asset) }
        )
    }
}

@Composable
private fun MarketRateSkeletonCard() {
    val transition = rememberInfiniteTransition(label = "market-skeleton")
    val alpha by transition.animateFloat(
        initialValue = .32f,
        targetValue = .72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820),
            repeatMode = RepeatMode.Reverse
        ),
        label = "market-skeleton-alpha"
    )
    val skeletonColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier.fillMaxWidth(.34f).height(13.dp)
                    .clip(RoundedCornerShape(6.dp)).background(skeletonColor)
            )
            Box(
                Modifier.fillMaxWidth(.62f).height(24.dp)
                    .clip(RoundedCornerShape(7.dp)).background(skeletonColor)
            )
            Box(
                Modifier.fillMaxWidth(.46f).height(11.dp)
                    .clip(RoundedCornerShape(6.dp)).background(skeletonColor)
            )
        }
    }
}

@Composable
fun MarketScreen(
    rates: List<MarketRate>,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onOpenSource: () -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("نرخ طلا و ارز", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Button(onClick = onRefresh, enabled = !loading) { Text(if (loading) "در حال دریافت..." else "به‌روزرسانی") }
            }
            Text("نرخ‌های بازار آزاد تهران؛ واحد قیمت‌های داخلی ${MoneyFormat.currencyLabel()} است.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        if (rates.isEmpty() && loading) {
            items(3) { MarketRateSkeletonCard() }
        }
        if (error != null) item { EmptyCard("دریافت نرخ ناموفق بود", error) }
        if (rates.isEmpty() && !loading) item { EmptyCard("هنوز نرخی دریافت نشده", "اتصال اینترنت را بررسی و دوباره به‌روزرسانی کن.") }
        items(rates, key = { it.id }) { rate ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(rate.name, fontWeight = FontWeight.SemiBold)
                        if (rate.stale) Text("قدیمی", color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                    }
                    val priceText = if (rate.unit == "IRT") "${MoneyFormat.formatTomanWithWords(rate.price.toLong())}"
                        else "${String.format(Locale.US, "%.2f", rate.price)} ${rate.unit}"
                    Text(priceText, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    rate.changePercent?.let { change ->
                        Text(
                            "تغییر ۲۴ ساعته: ${String.format(Locale.US, "%.2f", change)}٪",
                            color = if (change >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            fontSize = 11.sp
                        )
                    }
                    Text("آخرین به‌روزرسانی: ${rate.updatedUtc.replace('T', ' ')} UTC", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
            }
        }
        item {
            TextButton(onClick = onOpenSource) { Text("منبع داده: نرخ‌آرا · مشاهدهٔ وب‌سایت") }
            Text("نرخ‌ها تقریبی و مربوط به بازار آزاد هستند؛ نرخ رسمی بانک مرکزی یا پیشنهاد معامله نیستند.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(onNavigate:(String)->Unit,onExportCsv:(String)->Unit) {
    val options = listOf(
        Triple("پس‌انداز", "هدف‌ها و میزان پیشرفت", "SAVINGS"),
        Triple("گزارش‌ها","تحلیل و مقایسهٔ دوره‌ها","REPORTS"),
        Triple("بودجه‌بندی","سقف هزینه و کنترل مخارج","BUDGETS"),
        Triple("جریان نقدی","روند درآمد و هزینه","CASHFLOW"),
        Triple("اقساط و بدهی‌ها", "سررسیدها و پرداخت‌ها", "INSTALLMENTS"),
        Triple("دارایی‌ها", "ارزش دارایی‌های شخصی", "ASSETS"),
        Triple("نرخ طلا و ارز", "قیمت‌های مرجع بازار", "MARKET"),
        Triple("سرمایه و ارزش روز", "برآورد ارزش دارایی‌ها", "CAPITAL"),
        Triple("تحلیل هوشمند مالی", "روندها و شاخص‌های مالی", "INSIGHTS"),
        Triple("تراکنش‌های تکرارشونده","ثبت دوره‌ای با تأیید کاربر","RECURRING"),
        Triple("قبض‌ها و بدهی‌ها","سررسید و یادآور پرداخت","BILLS"),
        Triple("دسته‌بندی‌ها","مدیریت دسته‌های مالی","CATEGORIES"),
        Triple("پشتیبان‌گیری و بازیابی","ذخیره و بازیابی امن اطلاعات","BACKUP"),
        Triple("تنظیمات","واحد پول، تقویم و حریم خصوصی","SETTINGS"),
    )
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 22.dp,top=6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Text("امکانات بیشتر",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                Text("ابزارهای مدیریت و برنامه‌ریزی مالی",color=MaterialTheme.colorScheme.onSurfaceVariant,
                    style=MaterialTheme.typography.bodySmall)
            }
        }
        item {
            FlowRow(
                modifier=Modifier.fillMaxWidth(),
                horizontalArrangement=Arrangement.spacedBy(10.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)
            ) {
                options.forEach { option ->
                    val mark = when(option.third) {
                        "SAVINGS" -> "◎"
                        "REPORTS" -> "▥"
                        "BUDGETS" -> "◫"
                        "CASHFLOW" -> "⌁"
                        "INSTALLMENTS" -> "▣"
                        "ASSETS" -> "◇"
                        "MARKET" -> "↗"
                        "CAPITAL" -> "◈"
                        "INSIGHTS" -> "✦"
                        "RECURRING" -> "↻"
                        "BILLS" -> "▤"
                        "CATEGORIES" -> "☷"
                        "BACKUP" -> "⤓"
                        "SETTINGS" -> "⚙"
                        else -> "▧"
                    }
                    val iconContainer = if(option.third=="BANK_SMS")
                        MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                    val iconTint = if(option.third=="BANK_SMS")
                        MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                    Card(
                        modifier=Modifier.fillMaxWidth(0.47f).clickable { onNavigate(option.third) }.animateContentSize(),
                        colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),
                        shape=RoundedCornerShape(18.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(13.dp),
                            verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Surface(color=iconContainer,shape=RoundedCornerShape(12.dp)) {
                                Text(mark,modifier=Modifier.padding(horizontal=10.dp,vertical=8.dp),
                                    fontSize=18.sp,fontWeight=FontWeight.Bold,color=iconTint)
                            }
                            Text(option.first,fontWeight=FontWeight.Bold,
                                color=MaterialTheme.colorScheme.onSurface,fontSize=12.sp,
                                maxLines=2,overflow=TextOverflow.Ellipsis)
                            Text(option.second,color=MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize=10.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        item {
            Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),
                shape=MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("خروجی فایل‌ها",fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
                    Text("دریافت نسخهٔ جدولی از اطلاعات حساب‌خانه",fontSize=11.sp,
                        color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick={onExportCsv("entries")},modifier=Modifier.fillMaxWidth()){
                        Text("خروجی تراکنش‌ها (CSV)")
                    }
                    FlowRow(
                        modifier=Modifier.fillMaxWidth(),
                        horizontalArrangement=Arrangement.spacedBy(8.dp),
                        verticalArrangement=Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedButton(onClick={onExportCsv("accounts")}){Text("حساب‌ها")}
                        OutlinedButton(onClick={onExportCsv("assets")}){Text("دارایی‌ها")}
                        OutlinedButton(onClick={onExportCsv("installments")}){Text("پرداخت اقساط")}
                        OutlinedButton(onClick={onExportCsv("reports")}){Text("خلاصهٔ گزارش")}
                    }
                }
            }
        }
    }
}

@Composable
fun BackupScreen(
    lastBackupAt: Long?,
    onBackup: () -> Unit,
    onRestore: () -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                "پشتیبان‌گیری و بازیابی",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("وضعیت پشتیبان", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    if (lastBackupAt == null) {
                        Text("هنوز نسخهٔ پشتیبانی نساخته‌ای.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    } else {
                        Text("آخرین پشتیبان با موفقیت در ${formatDate(lastBackupAt)} ساخته شد.", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                    }
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("تهیه نسخهٔ پشتیبان", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("یک فایل رمزگذاری‌شده از اطلاعات حساب‌خانه بساز و در محل دلخواه ذخیره کن.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Button(onClick = onBackup, modifier = Modifier.fillMaxWidth()) {
                        Text("ساخت نسخهٔ پشتیبان")
                    }
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("بازیابی اطلاعات", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("فایل پشتیبان را انتخاب کن تا پیش از جایگزینی اطلاعات، محتوای آن را بررسی کنی.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    OutlinedButton(onClick = onRestore, modifier = Modifier.fillMaxWidth()) {
                        Text("بازیابی از فایل پشتیبان")
                    }
                }
            }
        }
        item {
            Text(
                "رمز پشتیبان را جداگانه و در جای امن نگه دار. بدون آن، بازکردن فایل ممکن نیست.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun EntryRow(entry: FinanceEntry, accountName: String, onEdit: (() -> Unit)? = null, onDelete: (() -> Unit)? = null) {
    var showDeleteConfirmation by rememberSaveable(entry.id) { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = if (entry.isIncome) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                Text(if (entry.isIncome) "＋" else "−", modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    color = if (entry.isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, fontSize = 19.sp)
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.title, fontWeight = FontWeight.SemiBold)
                Text(listOf(entry.category, accountName, formatDate(entry.createdAt)).filter { it.isNotBlank() }.joinToString(" · "),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                if (entry.note.isNotBlank()) {
                    Text(entry.note, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${if (entry.isIncome) "+" else "−"}${MoneyFormat.formatTomanWithWords(entry.amount)}",
                    color = if (entry.isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                if (onEdit != null || onDelete != null) {
                    Row {
                        if (onEdit != null) TextButton(onClick = onEdit) { Text("ویرایش", fontSize = 10.sp) }
                        if (onDelete != null) TextButton(onClick = { showDeleteConfirmation = true }) { Text("حذف", color = MaterialTheme.colorScheme.error, fontSize = 10.sp) }
                    }
                }
            }
        }
    }
    if (showDeleteConfirmation && onDelete != null) {
        ConfirmActionDialog(
            title = "حذف تراکنش؟",
            message = "تراکنش «" + entry.title + "» از دفتر حذف می‌شود. اگر به برنامهٔ قسط متصل باشد، شمارنده و مبلغ پرداخت‌شدهٔ همان برنامه نیز اصلاح می‌شود.",
            onDismiss = { showDeleteConfirmation = false },
            onConfirm = { showDeleteConfirmation = false; onDelete() }
        )
    }
}

@Composable
private fun GoalRow(goal: SavingGoal) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(goal.title, fontWeight = FontWeight.SemiBold)
            GoalProgress(goal)
        }
    }
}

@Composable
private fun GoalProgress(goal: SavingGoal) {
    val fraction = if (goal.targetAmount <= 0) 0f else (goal.savedAmount.toFloat() / goal.targetAmount).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AnimatedMoneyText(
                value = goal.savedAmount,
                includeWords = true,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
            AnimatedMoneyText(
                value = goal.targetAmount,
                includeWords = true,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AnimatedProgressIndicator(progress = fraction, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
        Text("${(fraction * 100).toInt()}٪ تکمیل شده", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MetricCard(label: String, value: Long, valueColor: Color, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            AnimatedMoneyText(
                value = value,
                includeWords = true,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = valueColor
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
}

@Composable
private fun EmptyCard(title: String, description: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(19.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("○", fontSize = 25.sp, color = MaterialTheme.colorScheme.primary)
            Text(title, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}

private fun accountTypeLabel(type: String): String = when (type) {
    "bank" -> "حساب بانکی"
    "wallet" -> "کیف پول"
    else -> "نقدی"
}

private fun localDateToUtcMillis(timestamp: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = timestamp }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    }.timeInMillis
}

private fun utcDateToLocalDayStart(timestamp: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = timestamp }
    return Calendar.getInstance().apply {
        clear()
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    }.timeInMillis
}

private fun formatDate(millis: Long): String = runCatching {
    val persianLocale = Locale.forLanguageTag("fa-IR-u-ca-persian")
    val formatter = android.icu.text.SimpleDateFormat("d MMMM yyyy", persianLocale)
    formatter.calendar = android.icu.util.Calendar.getInstance(persianLocale)
    formatter.format(Date(millis))
}.getOrDefault("")
