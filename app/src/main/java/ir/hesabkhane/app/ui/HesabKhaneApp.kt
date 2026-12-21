package ir.hesabkhane.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.hesabkhane.app.data.FinanceEntry
import ir.hesabkhane.app.data.LocalFinanceStore
import ir.hesabkhane.app.data.MoneyFormat
import ir.hesabkhane.app.data.SavingGoal
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val AppGreen = Color(0xFF176B55)
private val SoftGreen = Color(0xFFE7F2ED)
private val AppRed = Color(0xFFC34A4A)
private val Ink = Color(0xFF202A26)
private val Muted = Color(0xFF738079)

private enum class Screen(val title: String, val mark: String) {
    HOME("خانه", "⌂"), TRANSACTIONS("تراکنش‌ها", "⇄"), SAVINGS("پس‌انداز", "◎")
}

@Composable
fun HesabKhaneApp() {
    val context = LocalContext.current
    val entries = remember { mutableStateListOf<FinanceEntry>().apply { addAll(LocalFinanceStore.loadEntries(context)) } }
    val goals = remember { mutableStateListOf<SavingGoal>().apply { addAll(LocalFinanceStore.loadGoals(context)) } }
    var currentScreen by rememberSaveable { mutableStateOf(Screen.HOME.name) }
    var showEntryDialog by rememberSaveable { mutableStateOf(false) }
    var showGoalDialog by rememberSaveable { mutableStateOf(false) }
    var contributionGoalId by rememberSaveable { mutableStateOf<String?>(null) }

    val income = entries.filter { it.isIncome }.sumOf { it.amount }
    val expense = entries.filterNot { it.isIncome }.sumOf { it.amount }
    val balance = income - expense

    fun addEntry(title: String, amount: Long, isIncome: Boolean, category: String) {
        entries.add(
            0,
            FinanceEntry(
                id = UUID.randomUUID().toString(),
                title = title.trim(),
                amount = amount,
                isIncome = isIncome,
                category = category.trim().ifBlank { "متفرقه" },
                createdAt = System.currentTimeMillis()
            )
        )
        LocalFinanceStore.saveEntries(context, entries)
    }

    fun addGoal(title: String, targetAmount: Long) {
        goals.add(0, SavingGoal(UUID.randomUUID().toString(), title.trim(), targetAmount, 0L))
        LocalFinanceStore.saveGoals(context, goals)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = AppGreen,
                onPrimary = Color.White,
                secondary = Color(0xFF78A895),
                background = Color(0xFFF5F8F6),
                surface = Color.White,
                onSurface = Ink
            )
        ) {
            Scaffold(
                containerColor = Color(0xFFF5F8F6),
                bottomBar = {
                    NavigationBar(containerColor = Color.White) {
                        Screen.entries.forEach { screen ->
                            NavigationBarItem(
                                selected = currentScreen == screen.name,
                                onClick = { currentScreen = screen.name },
                                icon = { Text(screen.mark, fontSize = 20.sp) },
                                label = { Text(screen.title, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF5F8F6))
                        .padding(padding)
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Text("حساب‌خانه", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = AppGreen)
                        Text("مدیریت مالی شخصی", fontSize = 12.sp, color = Muted)
                    }
                    when (Screen.valueOf(currentScreen)) {
                        Screen.HOME -> HomeScreen(
                            entries, goals, income, expense, balance,
                            onAdd = { showEntryDialog = true },
                            onGoToTransactions = { currentScreen = Screen.TRANSACTIONS.name }
                        )
                        Screen.TRANSACTIONS -> TransactionsScreen(
                            entries,
                            onAdd = { showEntryDialog = true },
                            onDelete = { entry ->
                                entries.remove(entry)
                                LocalFinanceStore.saveEntries(context, entries)
                            }
                        )
                        Screen.SAVINGS -> SavingsScreen(
                            goals,
                            onAdd = { showGoalDialog = true },
                            onContribute = { contributionGoalId = it.id },
                            onDelete = { goal ->
                                goals.remove(goal)
                                LocalFinanceStore.saveGoals(context, goals)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEntryDialog) {
        EntryDialog(
            onDismiss = { showEntryDialog = false },
            onSave = { title, amount, isIncome, category ->
                addEntry(title, amount, isIncome, category)
                showEntryDialog = false
            }
        )
    }
    if (showGoalDialog) {
        GoalDialog(
            onDismiss = { showGoalDialog = false },
            onSave = { title, target ->
                addGoal(title, target)
                showGoalDialog = false
            }
        )
    }
    contributionGoalId?.let { id ->
        goals.firstOrNull { it.id == id }?.let { goal ->
            ContributionDialog(
                goal = goal,
                onDismiss = { contributionGoalId = null },
                onSave = { amount ->
                    val index = goals.indexOfFirst { it.id == id }
                    if (index >= 0) {
                        val updated = goals[index].copy(
                            savedAmount = (goals[index].savedAmount + amount).coerceAtMost(goals[index].targetAmount)
                        )
                        goals[index] = updated
                        LocalFinanceStore.saveGoals(context, goals)
                    }
                    contributionGoalId = null
                }
            )
        } ?: run { contributionGoalId = null }
    }
}

@Composable
private fun HomeScreen(
    entries: List<FinanceEntry>,
    goals: List<SavingGoal>,
    income: Long,
    expense: Long,
    balance: Long,
    onAdd: () -> Unit,
    onGoToTransactions: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = AppGreen)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("موجودی خالص ثبت‌شده", color = Color.White.copy(alpha = .82f), fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("${MoneyFormat.formatToman(balance)} تومان", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 27.sp)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SummaryBox("درآمد", income, Modifier.weight(1f))
                        SummaryBox("هزینه", expense, Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onAdd, modifier = Modifier.weight(1f)) { Text("＋ ثبت تراکنش") }
                OutlinedButton(onClick = onGoToTransactions, modifier = Modifier.weight(1f)) { Text("همه تراکنش‌ها") }
            }
        }
        item { SectionTitle("آخرین تراکنش‌ها") }
        if (entries.isEmpty()) {
            item { EmptyCard("هنوز تراکنشی ثبت نشده است", "اولین درآمد یا هزینه را ثبت کن تا گزارش مالی‌ات شکل بگیرد.") }
        } else {
            items(entries.take(5), key = { it.id }) { EntryCard(it) }
        }
        item { SectionTitle("هدف‌های پس‌انداز") }
        if (goals.isEmpty()) {
            item { EmptyCard("هنوز هدف پس‌اندازی نداری", "از بخش پس‌انداز می‌توانی برای هدف‌هایت برنامه‌ریزی کنی.") }
        } else {
            items(goals.take(3), key = { it.id }) { GoalCard(it) }
        }
    }
}

@Composable
private fun TransactionsScreen(
    entries: List<FinanceEntry>,
    onAdd: () -> Unit,
    onDelete: (FinanceEntry) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("تراکنش‌ها", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Button(onClick = onAdd) { Text("＋ جدید") }
        }
        if (entries.isEmpty()) {
            EmptyCard("فهرست تراکنش‌ها خالی است", "برای شروع یک درآمد یا هزینه ثبت کن.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                items(entries, key = { it.id }) { entry -> EntryCard(entry, onDelete = { onDelete(entry) }) }
            }
        }
    }
}

@Composable
private fun SavingsScreen(
    goals: List<SavingGoal>,
    onAdd: () -> Unit,
    onContribute: (SavingGoal) -> Unit,
    onDelete: (SavingGoal) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("هدف‌های پس‌انداز", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Button(onClick = onAdd) { Text("＋ هدف جدید") }
        }
        if (goals.isEmpty()) {
            EmptyCard("هنوز هدفی نساخته‌ای", "مثلاً برای سفر، خرید وسیله یا صندوق اضطراری هدف بساز.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                items(goals, key = { it.id }) { goal ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(goal.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            GoalProgress(goal)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onContribute(goal) }) { Text("افزودن پس‌انداز") }
                                TextButton(onClick = { onDelete(goal) }) { Text("حذف", color = AppRed) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryBox(label: String, value: Long, modifier: Modifier = Modifier) {
    Surface(modifier, color = Color.White.copy(alpha = .14f), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(10.dp)) {
            Text(label, color = Color.White.copy(alpha = .82f), fontSize = 12.sp)
            Text("${MoneyFormat.formatToman(value)} تومان", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
}

@Composable
private fun EntryCard(entry: FinanceEntry, onDelete: (() -> Unit)? = null) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = if (entry.isIncome) SoftGreen else Color(0xFFFFEEEE), shape = RoundedCornerShape(12.dp)) {
                Text(if (entry.isIncome) "＋" else "−", modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = if (entry.isIncome) AppGreen else AppRed, fontSize = 20.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.title, fontWeight = FontWeight.SemiBold)
                Text("${entry.category} · ${formatDate(entry.createdAt)}", color = Muted, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${if (entry.isIncome) "+" else "−"}${MoneyFormat.formatToman(entry.amount)}",
                    color = if (entry.isIncome) AppGreen else AppRed,
                    fontWeight = FontWeight.Bold
                )
                Text("تومان", fontSize = 10.sp, color = Muted)
                if (onDelete != null) TextButton(onClick = onDelete) { Text("حذف", color = AppRed) }
            }
        }
    }
}

@Composable
private fun GoalCard(goal: SavingGoal) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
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
            Text("${MoneyFormat.formatToman(goal.savedAmount)} تومان", color = AppGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("از ${MoneyFormat.formatToman(goal.targetAmount)} تومان", color = Muted, fontSize = 11.sp)
        }
        androidx.compose.material3.LinearProgressIndicator(
            progress = { fraction }, modifier = Modifier.fillMaxWidth(), color = AppGreen
        )
        Text("${(fraction * 100).toInt()}٪ تکمیل شده", fontSize = 11.sp, color = Muted)
    }
}

@Composable
private fun EmptyCard(title: String, description: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("○", fontSize = 26.sp, color = AppGreen)
            Text(title, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(description, color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun EntryDialog(onDismiss: () -> Unit, onSave: (String, Long, Boolean, String) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var isIncome by rememberSaveable { mutableStateOf(false) }
    val parsed = MoneyFormat.parseToman(amount)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت تراکنش جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isIncome) Button(onClick = { isIncome = true }, modifier = Modifier.weight(1f)) { Text("درآمد") }
                    else OutlinedButton(onClick = { isIncome = true }, modifier = Modifier.weight(1f)) { Text("درآمد") }
                    if (!isIncome) Button(onClick = { isIncome = false }, modifier = Modifier.weight(1f)) { Text("هزینه") }
                    else OutlinedButton(onClick = { isIncome = false }, modifier = Modifier.weight(1f)) { Text("هزینه") }
                }
                OutlinedTextField(title, { title = it }, label = { Text("عنوان") }, singleLine = true)
                OutlinedTextField(
                    amount, { amount = it }, label = { Text("مبلغ به تومان") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(category, { category = it }, label = { Text("دسته‌بندی (اختیاری)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (title.isNotBlank() && parsed != null && parsed > 0) onSave(title, parsed, isIncome, category) },
                enabled = title.isNotBlank() && parsed != null && parsed > 0
            ) { Text("ثبت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun GoalDialog(onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf("") }
    val parsed = MoneyFormat.parseToman(target)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ساخت هدف پس‌انداز") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("نام هدف") }, singleLine = true)
                OutlinedTextField(
                    target, { target = it }, label = { Text("مبلغ هدف به تومان") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (title.isNotBlank() && parsed != null && parsed > 0) onSave(title, parsed) },
                enabled = title.isNotBlank() && parsed != null && parsed > 0) { Text("ایجاد هدف") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun ContributionDialog(goal: SavingGoal, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var amount by rememberSaveable { mutableStateOf("") }
    val parsed = MoneyFormat.parseToman(amount)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن به ${goal.title}") },
        text = {
            OutlinedTextField(
                amount, { amount = it }, label = { Text("مبلغ به تومان") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        },
        confirmButton = {
            TextButton(onClick = { if (parsed != null && parsed > 0) onSave(parsed) },
                enabled = parsed != null && parsed > 0) { Text("ثبت پس‌انداز") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

private fun formatDate(millis: Long): String = runCatching {
    DateFormat.getDateInstance(DateFormat.MEDIUM, Locale("fa", "IR")).format(Date(millis))
}.getOrDefault("")
