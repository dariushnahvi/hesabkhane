package ir.hesabkhane.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.hesabkhane.app.data.AssetItem
import ir.hesabkhane.app.data.FinanceAccount
import ir.hesabkhane.app.data.DateDisplay
import ir.hesabkhane.app.data.FinanceEntry
import ir.hesabkhane.app.data.InstallmentPlan
import ir.hesabkhane.app.data.IranianCategoryCatalog
import ir.hesabkhane.app.data.MoneyFormat
import ir.hesabkhane.app.data.SavingGoal
import ir.hesabkhane.app.data.SmartFinanceEngine
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

@Composable
fun FormValidationHint(message: String?) {
    if (!message.isNullOrBlank()) {
        Text(message, modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String = "حذف",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun AccountSelector(
    accounts: List<FinanceAccount>,
    selectedId: String,
    label: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = accounts.firstOrNull { it.id == selectedId }?.name ?: "انتخاب حساب"
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label)
        if (accounts.isEmpty()) {
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    "هنوز حسابی ساخته نشده است؛ ابتدا از صفحهٔ «حساب‌ها» یک حساب مالی بساز.",
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            androidx.compose.foundation.layout.Box {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(selectedName)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    accounts.forEach { account ->
                        DropdownMenuItem(
                            text = { Text(account.name) },
                            onClick = {
                                onSelect(account.id)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EntryDialog(
    initial: FinanceEntry?,
    accounts: List<FinanceAccount>,
    categories: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (FinanceEntry) -> Unit
) {
    var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var amount by rememberSaveable(initial?.id) { mutableStateOf(initial?.amount?.toString().orEmpty()) }
    var category by rememberSaveable(initial?.id) { mutableStateOf(initial?.category.orEmpty()) }
    var note by rememberSaveable(initial?.id) { mutableStateOf(initial?.note.orEmpty()) }
    var isIncome by rememberSaveable(initial?.id) { mutableStateOf(initial?.isIncome ?: false) }
    var accountId by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.accountId ?: accounts.firstOrNull()?.id.orEmpty())
    }
    var showAllCategories by rememberSaveable(initial?.id) { mutableStateOf(false) }
    var transactionDate by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.createdAt ?: System.currentTimeMillis())
    }
    var showDatePicker by rememberSaveable(initial?.id) { mutableStateOf(false) }
    val parsed = MoneyFormat.parseToman(amount)
    val categorySuggestion = SmartFinanceEngine.suggestCategoryDetails(title,isIncome)
    val suggestedCategory = categorySuggestion?.category
    val quickCategoryOptions = (categories.distinct().take(4) + IranianCategoryCatalog.quickChoices(isIncome).take(4)).distinct()
    val validationMessage = when {
        title.isBlank() -> "عنوان تراکنش را وارد کن."
        parsed == null -> "مبلغ را با رقم معتبر وارد کن."
        parsed <= 0L -> "مبلغ تراکنش باید بیشتر از صفر باشد."
        accountId.isBlank() -> "برای ثبت، یک حساب مالی انتخاب کن."
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "ثبت تراکنش جدید" else "ویرایش تراکنش") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (initial?.installmentPlanId == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isIncome) Button(onClick = { isIncome = true }, modifier = Modifier.weight(1f)) { Text("درآمد") }
                        else OutlinedButton(onClick = { isIncome = true }, modifier = Modifier.weight(1f)) { Text("درآمد") }
                        if (!isIncome) Button(onClick = { isIncome = false }, modifier = Modifier.weight(1f)) { Text("هزینه") }
                        else OutlinedButton(onClick = { isIncome = false }, modifier = Modifier.weight(1f)) { Text("هزینه") }
                    }
                } else {
                    Text("این تراکنش به پرداخت قسط متصل است و نوع آن قابل تغییر نیست.")
                }
                AccountSelector(accounts, accountId, "حساب", { accountId = it })
                OutlinedTextField(title, { title = it }, label = { Text("عنوان") }, singleLine = true)
                OutlinedTextField(
                    amount, { amount = it }, label = { Text("مبلغ به ${MoneyFormat.currencyLabel()}") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("تاریخ تراکنش: ${formatEntryDate(transactionDate)}")
                }
                OutlinedTextField(category, { category = it }, label = { Text("دسته‌بندی") }, singleLine = true)
                Box {
                    TextButton(onClick = { showAllCategories = true }) {
                        Text("انتخاب از دسته‌ها و زیردسته‌های آماده", fontSize = 11.sp)
                    }
                    DropdownMenu(
                        expanded = showAllCategories,
                        onDismissRequest = { showAllCategories = false },
                        modifier = Modifier.heightIn(max = 340.dp)
                    ) {
                        IranianCategoryCatalog.allOptions(isIncome).forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option, fontSize = 11.sp) },
                                onClick = { category = option; showAllCategories = false }
                            )
                        }
                    }
                }
                OutlinedTextField(note, { note = it }, label = { Text("توضیحات") }, minLines = 2)
                if (category.isBlank() && categorySuggestion != null) {
                    TextButton(onClick = { category = categorySuggestion.category }) {
                        Text(
                            "پیشنهاد دسته: " + categorySuggestion.category + " · " +
                                (categorySuggestion.confidence * 100).toInt() + "٪",
                            fontSize = 11.sp
                        )
                    }
                }
                quickCategoryOptions.chunked(3).forEach { group ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        group.forEach { option ->
                            TextButton(onClick = { category = option }) { Text(option, fontSize = 10.sp) }
                        }
                    }
                }
                FormValidationHint(validationMessage)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank() && parsed != null && parsed > 0L && accountId.isNotBlank()) {
                        onSave(
                            FinanceEntry(
                                id = initial?.id ?: UUID.randomUUID().toString(),
                                title = title.trim(),
                                amount = parsed,
                                isIncome = isIncome,
                                category = category.trim().ifBlank { "دسته‌بندی نشده" },
                                createdAt = transactionDate,
                                accountId = accountId,
                                installmentPlanId = initial?.installmentPlanId,
                                note = note.trim()
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && parsed != null && parsed > 0L && accountId.isNotBlank()
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = localDateToUtcMillis(transactionDate))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { transactionDate = utcDateToLocalMillis(it) }
                    showDatePicker = false
                }) { Text("انتخاب تاریخ") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("انصراف") }
            }
        ) {
            DatePicker(state = dateState, showModeToggle = false)
        }
    }
}

private fun localDateToUtcMillis(timestamp: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = timestamp }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    }.timeInMillis
}

private fun utcDateToLocalMillis(timestamp: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = timestamp }
    return Calendar.getInstance().apply {
        clear()
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
    }.timeInMillis
}

private fun formatEntryDate(timestamp: Long): String = DateDisplay.format(timestamp)

@Composable
fun AccountDialog(
    initial: FinanceAccount?,
    onDismiss: () -> Unit,
    onSave: (String, String, Long) -> Unit
) {
    var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var type by rememberSaveable(initial?.id) { mutableStateOf(initial?.type ?: "cash") }
    var opening by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.openingBalance?.toString() ?: "۰")
    }
    val parsed = MoneyFormat.parseToman(opening)
    val validationMessage = when {
        name.isBlank() -> "نام حساب را وارد کن."
        parsed == null -> "موجودی اولیه را با رقم معتبر وارد کن."
        parsed < 0L -> "موجودی اولیه نمی‌تواند منفی باشد."
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "افزودن حساب" else "ویرایش حساب") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (initial != null) {
                    Text("تغییر موجودی اولیه، ماندهٔ نهایی حساب را هم تغییر می‌دهد؛ تراکنش‌های قبلی حفظ می‌شوند.")
                }
                OutlinedTextField(name, { name = it }, label = { Text("نام حساب") }, singleLine = true)
                Text("نوع حساب")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("cash" to "نقدی", "bank" to "بانکی", "wallet" to "کیف پول").forEach { (value, label) ->
                        if (type == value) Button(onClick = { type = value }) { Text(label) }
                        else OutlinedButton(onClick = { type = value }) { Text(label) }
                    }
                }
                OutlinedTextField(
                    opening, { opening = it }, label = { Text("موجودی اولیه به ${MoneyFormat.currencyLabel()}") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                FormValidationHint(validationMessage)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank() && parsed != null) onSave(name.trim(), type, parsed) },
                enabled = name.isNotBlank() && parsed != null && parsed >= 0L) {
                Text(if (initial == null) "افزودن" else "ذخیره تغییرات")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun TransferDialog(
    accounts: List<FinanceAccount>,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, String) -> Unit
) {
    var fromId by rememberSaveable { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    var toId by rememberSaveable { mutableStateOf(accounts.getOrNull(1)?.id ?: accounts.firstOrNull()?.id.orEmpty()) }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    val parsed = MoneyFormat.parseToman(amount)
    val validationMessage = when {
        accounts.size < 2 -> "برای انتقال، دست‌کم دو حساب مالی لازم است."
        fromId.isBlank() || toId.isBlank() -> "حساب مبدأ و مقصد را انتخاب کن."
        fromId == toId -> "حساب مبدأ و مقصد باید متفاوت باشند."
        parsed == null -> "مبلغ انتقال را وارد کن."
        parsed <= 0L -> "مبلغ انتقال باید بیشتر از صفر باشد."
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتقال بین حساب‌ها") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                AccountSelector(accounts, fromId, "از حساب", { fromId = it })
                AccountSelector(accounts, toId, "به حساب", { toId = it })
                OutlinedTextField(
                    amount, { amount = it }, label = { Text("مبلغ به ${MoneyFormat.currencyLabel()}") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(note, { note = it }, label = { Text("شرح (اختیاری)") }, singleLine = true)
                FormValidationHint(validationMessage)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (fromId != toId && parsed != null && parsed > 0L) onSave(fromId, toId, parsed, note.trim())
                },
                enabled = fromId.isNotBlank() && toId.isNotBlank() && fromId != toId && parsed != null && parsed > 0L
            ) { Text("ثبت انتقال") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun GoalDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit,
    initial: SavingGoal? = null
) {
    var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var target by rememberSaveable(initial?.id) { mutableStateOf(initial?.targetAmount?.toString().orEmpty()) }
    val parsed = MoneyFormat.parseToman(target)
    val validationMessage = when {
        title.isBlank() -> "نام هدف را وارد کن."
        parsed == null -> "مبلغ هدف را با رقم معتبر وارد کن."
        parsed <= 0L -> "مبلغ هدف باید بیشتر از صفر باشد."
        parsed < (initial?.savedAmount ?: 0L) -> "مبلغ هدف نمی‌تواند از مبلغ ذخیره‌شده کمتر باشد."
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if(initial==null) "ساخت هدف پس‌انداز" else "ویرایش هدف پس‌انداز") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("نام هدف") }, singleLine = true)
                OutlinedTextField(
                    target, { target = it }, label = { Text("مبلغ هدف به ${MoneyFormat.currencyLabel()}") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                FormValidationHint(validationMessage)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (title.isNotBlank() && parsed != null && parsed > 0L && parsed >= (initial?.savedAmount ?: 0L)) onSave(title.trim(), parsed) },
                enabled = title.isNotBlank() && parsed != null && parsed > 0L && parsed >= (initial?.savedAmount ?: 0L)
            ) { Text(if(initial==null) "ایجاد هدف" else "ذخیره تغییرات") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun ContributionDialog(
    goal: SavingGoal,
    accounts: List<FinanceAccount>,
    onDismiss: () -> Unit,
    onSave: (Long, String) -> Unit
) {
    var amount by rememberSaveable(goal.id) { mutableStateOf("") }
    var accountId by rememberSaveable(goal.id) {
        mutableStateOf(accounts.firstOrNull { it.id == goal.accountId }?.id ?: accounts.firstOrNull()?.id.orEmpty())
    }
    val parsed = MoneyFormat.parseToman(amount)
    val remaining = (goal.targetAmount - goal.savedAmount).coerceAtLeast(0L)
    val validationMessage = when {
        accounts.isEmpty() -> "برای واریز به هدف، ابتدا یک حساب مالی بساز."
        accountId.isBlank() -> "حساب مبدأ را انتخاب کن."
        parsed == null -> "مبلغ واریز را وارد کن."
        parsed <= 0L -> "مبلغ واریز باید بیشتر از صفر باشد."
        parsed > remaining -> "مبلغ واریز از مبلغ باقی‌ماندهٔ هدف بیشتر است."
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن به ${goal.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("مبلغ باقی‌مانده تا هدف: ${MoneyFormat.formatTomanWithWords(remaining)}")
                AccountSelector(accounts, accountId, "برداشت از حساب", { accountId = it })
                OutlinedTextField(
                    amount, { amount = it }, label = { Text("مبلغ به ${MoneyFormat.currencyLabel()}") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                FormValidationHint(validationMessage)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (parsed != null && parsed > 0L && parsed <= remaining && accountId.isNotBlank()) {
                        onSave(parsed, accountId)
                    }
                },
                enabled = parsed != null && parsed > 0L && parsed <= remaining && accountId.isNotBlank()
            ) { Text("ثبت انتقال به پس‌انداز") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun WithdrawalDialog(
    goal: SavingGoal,
    accounts: List<FinanceAccount>,
    maximumAmount: Long,
    onDismiss: () -> Unit,
    onSave: (Long, String) -> Unit
) {
    var amount by rememberSaveable(goal.id) { mutableStateOf("") }
    var destinationAccountId by rememberSaveable(goal.id) {
        mutableStateOf(accounts.firstOrNull { it.id == goal.accountId }?.id ?: accounts.firstOrNull()?.id.orEmpty())
    }
    val parsed = MoneyFormat.parseToman(amount)
    val validationMessage = when {
        accounts.isEmpty() -> "برای مقصد برداشت، ابتدا یک حساب مالی بساز."
        destinationAccountId.isBlank() -> "حساب مقصد را انتخاب کن."
        parsed == null -> "مبلغ برداشت را وارد کن."
        parsed <= 0L -> "مبلغ برداشت باید بیشتر از صفر باشد."
        parsed > maximumAmount -> "مبلغ برداشت از موجودی قابل برداشت بیشتر است."
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("برداشت از ${goal.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("موجودی واقعی قابل برداشت: ${MoneyFormat.formatTomanWithWords(maximumAmount)}")
                AccountSelector(accounts, destinationAccountId, "واریز به حساب", { destinationAccountId = it })
                OutlinedTextField(
                    amount, { amount = it }, label = { Text("مبلغ برداشت به ${MoneyFormat.currencyLabel()}") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                FormValidationHint(validationMessage)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (parsed != null && parsed > 0L && parsed <= maximumAmount && destinationAccountId.isNotBlank()) {
                        onSave(parsed, destinationAccountId)
                    }
                },
                enabled = parsed != null && parsed > 0L && parsed <= maximumAmount && destinationAccountId.isNotBlank()
            ) { Text("ثبت برداشت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun InstallmentDialog(
    initial: InstallmentPlan?,
    accounts: List<FinanceAccount>,
    onDismiss: () -> Unit,
    onSave: (String, Long, Int, String, String, Long) -> Unit
) {
    val initialDue = remember(initial?.id) {
        initial?.nextDueAt ?: Calendar.getInstance().apply { add(Calendar.MONTH, 1) }.timeInMillis
    }
    var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var total by rememberSaveable(initial?.id) { mutableStateOf(initial?.totalAmount?.toString().orEmpty()) }
    var periods by rememberSaveable(initial?.id) { mutableStateOf(initial?.totalPeriods?.toString() ?: "۱۲") }
    var note by rememberSaveable(initial?.id) { mutableStateOf(initial?.note.orEmpty()) }
    var accountId by rememberSaveable(initial?.id) {
        mutableStateOf(accounts.firstOrNull { it.id == initial?.accountId }?.id ?: accounts.firstOrNull()?.id.orEmpty())
    }
    var nextDueAt by rememberSaveable(initial?.id) { mutableStateOf(initialDue) }
    var showDueDatePicker by rememberSaveable(initial?.id) { mutableStateOf(false) }
    val parsedTotal = MoneyFormat.parseToman(total)
    val parsedPeriods = MoneyFormat.normalizeDigits(periods).toIntOrNull()
    val validationMessage = when {
        title.isBlank() -> "عنوان قسط یا بدهی را وارد کن."
        accounts.isEmpty() -> "برای پرداخت اقساط، ابتدا یک حساب مالی بساز."
        accountId.isBlank() -> "حساب پرداخت اقساط را انتخاب کن."
        parsedTotal == null -> "مبلغ کل را وارد کن."
        parsedTotal <= 0L -> "مبلغ کل باید بیشتر از صفر باشد."
        parsedTotal < (initial?.paidAmount ?: 0L) -> "مبلغ کل نمی‌تواند از مبلغ پرداخت‌شده کمتر باشد."
        parsedPeriods == null || parsedPeriods !in 1..600 -> "تعداد اقساط باید بین ۱ تا ۶۰۰ باشد."
        parsedPeriods < (initial?.paidPeriods ?: 0) -> "تعداد اقساط نمی‌تواند از تعداد اقساط پرداخت‌شده کمتر باشد."
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "ثبت خرید اقساطی یا بدهی" else "ویرایش برنامهٔ قسط") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountSelector(accounts, accountId, "حساب پرداخت اقساط", { accountId = it })
                OutlinedTextField(title, { title = it }, label = { Text("عنوان") }, singleLine = true)
                OutlinedTextField(
                    total, { total = it }, label = { Text("مبلغ کل به ${MoneyFormat.currencyLabel()}") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    periods, { periods = it }, label = { Text("تعداد قسط") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(note, { note = it }, label = { Text("یادداشت (اختیاری)") }, singleLine = true)
                OutlinedButton(onClick = { showDueDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("سررسید بعدی: ${formatEntryDate(nextDueAt)}")
                }
                if (initial != null) {
                    Text("پرداخت‌شده تا امروز: ${MoneyFormat.formatTomanWithWords(initial.paidAmount)} در ${initial.paidPeriods} قسط")
                } else {
                    Text("اولین سررسید به‌صورت پیش‌فرض یک ماه بعد ثبت می‌شود.")
                }
                Text("با ثبت هر پرداخت، مبلغ قسط به‌عنوان هزینه از حساب انتخاب‌شده کم می‌شود.")
                FormValidationHint(validationMessage)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank() && parsedTotal != null && parsedTotal > 0L &&
                        parsedTotal >= (initial?.paidAmount ?: 0L) &&
                        parsedPeriods != null && parsedPeriods in 1..600 &&
                        parsedPeriods >= (initial?.paidPeriods ?: 0) && accountId.isNotBlank()
                    ) onSave(title.trim(), parsedTotal, parsedPeriods, note.trim(), accountId, nextDueAt)
                },
                enabled = title.isNotBlank() && parsedTotal != null && parsedTotal > 0L &&
                    parsedTotal >= (initial?.paidAmount ?: 0L) &&
                    parsedPeriods != null && parsedPeriods in 1..600 &&
                    parsedPeriods >= (initial?.paidPeriods ?: 0) && accountId.isNotBlank()
            ) { Text(if (initial == null) "ثبت اقساط" else "ذخیره تغییرات") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
    if (showDueDatePicker) {
        val dueDateState = rememberDatePickerState(initialSelectedDateMillis = localDateToUtcMillis(nextDueAt))
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dueDateState.selectedDateMillis?.let { nextDueAt = utcDateToLocalMillis(it) }
                    showDueDatePicker = false
                }) { Text("انتخاب سررسید") }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text("انصراف") }
            }
        ) {
            DatePicker(state = dueDateState, showModeToggle = false)
        }
    }
}

@Composable
fun AssetDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, String) -> Unit,
    initial: AssetItem? = null
) {
    var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var kind by rememberSaveable(initial?.id) { mutableStateOf(initial?.kind ?: "سایر") }
    var quantity by rememberSaveable(initial?.id) { mutableStateOf(initial?.quantity ?: "۱") }
    var value by rememberSaveable(initial?.id) { mutableStateOf(initial?.estimatedValue?.toString().orEmpty()) }
    var note by rememberSaveable(initial?.id) { mutableStateOf(initial?.note.orEmpty()) }
    val parsed = MoneyFormat.parseToman(value)
    val validationMessage = when {
        title.isBlank() -> "نام دارایی را وارد کن."
        parsed == null -> "ارزش تقریبی را با رقم معتبر وارد کن."
        parsed < 0L -> "ارزش دارایی نمی‌تواند منفی باشد."
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if(initial==null) "ثبت دارایی" else "ویرایش دارایی") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("نام دارایی") }, singleLine = true)
                OutlinedTextField(kind, { kind = it }, label = { Text("نوع (طلا، خودرو، ملک...)") }, singleLine = true)
                OutlinedTextField(quantity, { quantity = it }, label = { Text("مقدار یا تعداد") }, singleLine = true)
                OutlinedTextField(
                    value, { value = it }, label = { Text("ارزش تقریبی به ${MoneyFormat.currencyLabel()}") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(note, { note = it }, label = { Text("یادداشت") }, singleLine = true)
                FormValidationHint(validationMessage)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank() && parsed != null && parsed >= 0L) {
                        onSave(title.trim(), kind.trim(), quantity.trim(), parsed, note.trim())
                    }
                },
                enabled = title.isNotBlank() && parsed != null && parsed >= 0L
            ) { Text(if(initial==null) "ثبت دارایی" else "ذخیره تغییرات") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun BackupPasswordDialog(
    title: String,
    help: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    val validationMessage = if (password.length < 8) "رمز پشتیبان باید دست‌کم ۸ نویسه داشته باشد." else null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(help)
                OutlinedTextField(
                    password,
                    { password = it },
                    label = { Text("رمز پشتیبان (حداقل ۸ نویسه)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
                FormValidationHint(validationMessage)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (password.length >= 8) onConfirm(password) }, enabled = password.length >= 8) {
                Text("ادامه")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
