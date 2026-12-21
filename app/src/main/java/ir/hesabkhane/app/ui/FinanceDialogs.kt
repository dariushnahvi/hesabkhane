package ir.hesabkhane.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import ir.hesabkhane.app.data.AssetItem
import ir.hesabkhane.app.data.FinanceAccount
import ir.hesabkhane.app.data.FinanceEntry
import ir.hesabkhane.app.data.InstallmentPlan
import ir.hesabkhane.app.data.MoneyFormat
import ir.hesabkhane.app.data.SavingGoal
import java.util.Calendar
import java.util.UUID

@Composable
fun AccountSelector(
    accounts: List<FinanceAccount>,
    selectedId: String,
    label: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = accounts.firstOrNull { it.id == selectedId }?.name ?: "انتخاب حساب"
    Column {
        Text(label)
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

@Composable
fun EntryDialog(
    initial: FinanceEntry?,
    accounts: List<FinanceAccount>,
    onDismiss: () -> Unit,
    onSave: (FinanceEntry) -> Unit
) {
    var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var amount by rememberSaveable(initial?.id) { mutableStateOf(initial?.amount?.toString().orEmpty()) }
    var category by rememberSaveable(initial?.id) { mutableStateOf(initial?.category.orEmpty()) }
    var isIncome by rememberSaveable(initial?.id) { mutableStateOf(initial?.isIncome ?: false) }
    var accountId by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.accountId ?: accounts.firstOrNull()?.id.orEmpty())
    }
    val parsed = MoneyFormat.parseToman(amount)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "ثبت تراکنش جدید" else "ویرایش تراکنش") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isIncome) Button(onClick = { isIncome = true }, modifier = Modifier.weight(1f)) { Text("درآمد") }
                    else OutlinedButton(onClick = { isIncome = true }, modifier = Modifier.weight(1f)) { Text("درآمد") }
                    if (!isIncome) Button(onClick = { isIncome = false }, modifier = Modifier.weight(1f)) { Text("هزینه") }
                    else OutlinedButton(onClick = { isIncome = false }, modifier = Modifier.weight(1f)) { Text("هزینه") }
                }
                AccountSelector(accounts, accountId, "حساب", { accountId = it })
                OutlinedTextField(title, { title = it }, label = { Text("عنوان") }, singleLine = true)
                OutlinedTextField(
                    amount, { amount = it }, label = { Text("مبلغ به تومان") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(category, { category = it }, label = { Text("دسته‌بندی") }, singleLine = true)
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
                                category = category.trim().ifBlank { "متفرقه" },
                                createdAt = initial?.createdAt ?: System.currentTimeMillis(),
                                accountId = accountId
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && parsed != null && parsed > 0L && accountId.isNotBlank()
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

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
    val parsed = MoneyFormat.parseToman(opening) ?: 0L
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
                    opening, { opening = it }, label = { Text("موجودی اولیه به تومان") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onSave(name.trim(), type, parsed) }, enabled = name.isNotBlank()) {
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتقال بین حساب‌ها") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                AccountSelector(accounts, fromId, "از حساب", { fromId = it })
                AccountSelector(accounts, toId, "به حساب", { toId = it })
                OutlinedTextField(
                    amount, { amount = it }, label = { Text("مبلغ به تومان") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(note, { note = it }, label = { Text("شرح (اختیاری)") }, singleLine = true)
                if (fromId == toId) Text("حساب مبدأ و مقصد باید متفاوت باشند.")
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
fun GoalDialog(onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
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
            TextButton(
                onClick = { if (title.isNotBlank() && parsed != null && parsed > 0L) onSave(title.trim(), parsed) },
                enabled = title.isNotBlank() && parsed != null && parsed > 0L
            ) { Text("ایجاد هدف") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun ContributionDialog(goal: SavingGoal, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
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
            TextButton(onClick = { if (parsed != null && parsed > 0L) onSave(parsed) },
                enabled = parsed != null && parsed > 0L) { Text("ثبت پس‌انداز") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun InstallmentDialog(
    accounts: List<FinanceAccount>,
    onDismiss: () -> Unit,
    onSave: (String, Long, Int, String, String) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var total by rememberSaveable { mutableStateOf("") }
    var periods by rememberSaveable { mutableStateOf("۱۲") }
    var note by rememberSaveable { mutableStateOf("") }
    var accountId by rememberSaveable { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    val parsedTotal = MoneyFormat.parseToman(total)
    val parsedPeriods = MoneyFormat.normalizeDigits(periods).toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت خرید اقساطی یا بدهی") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountSelector(accounts, accountId, "حساب پرداخت اقساط", { accountId = it })
                OutlinedTextField(title, { title = it }, label = { Text("عنوان") }, singleLine = true)
                OutlinedTextField(
                    total, { total = it }, label = { Text("مبلغ کل به تومان") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    periods, { periods = it }, label = { Text("تعداد قسط") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(note, { note = it }, label = { Text("یادداشت (اختیاری)") }, singleLine = true)
                Text("اولین سررسید به‌صورت پیش‌فرض یک ماه بعد ثبت می‌شود.")
                Text("با ثبت هر پرداخت، مبلغ قسط به‌عنوان هزینه از حساب انتخاب‌شده کم می‌شود.")
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank() && parsedTotal != null && parsedTotal > 0L &&
                        parsedPeriods != null && parsedPeriods in 1..600 && accountId.isNotBlank()
                    ) onSave(title.trim(), parsedTotal, parsedPeriods, note.trim(), accountId)
                },
                enabled = title.isNotBlank() && parsedTotal != null && parsedTotal > 0L &&
                    parsedPeriods != null && parsedPeriods in 1..600 && accountId.isNotBlank()
            ) { Text("ثبت اقساط") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun AssetDialog(onDismiss: () -> Unit, onSave: (String, String, String, Long, String) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf("سایر") }
    var quantity by rememberSaveable { mutableStateOf("۱") }
    var value by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    val parsed = MoneyFormat.parseToman(value)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت دارایی") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("نام دارایی") }, singleLine = true)
                OutlinedTextField(kind, { kind = it }, label = { Text("نوع (طلا، خودرو، ملک...)") }, singleLine = true)
                OutlinedTextField(quantity, { quantity = it }, label = { Text("مقدار یا تعداد") }, singleLine = true)
                OutlinedTextField(
                    value, { value = it }, label = { Text("ارزش تقریبی به تومان") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(note, { note = it }, label = { Text("یادداشت") }, singleLine = true)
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
            ) { Text("ثبت دارایی") }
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
