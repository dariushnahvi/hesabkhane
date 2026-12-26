package ir.hesabkhane.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.hesabkhane.app.data.BackupPreview
import ir.hesabkhane.app.data.CategoryBudget
import ir.hesabkhane.app.data.FinanceEntry
import ir.hesabkhane.app.data.MoneyFormat
import java.util.Calendar

@Composable
fun BudgetsScreen(budgets:List<CategoryBudget>,entries:List<FinanceEntry>,onAdd:()->Unit,
    onEdit:(CategoryBudget)->Unit,onDelete:(CategoryBudget)->Unit) {
    var pendingBudgetDelete by remember { mutableStateOf<CategoryBudget?>(null) }
    val first=Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH,1);set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0) }.timeInMillis
    val spentRows=entries.filter{!it.isIncome&&it.createdAt>=first}
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item {
            Text("بودجه‌بندی ماهانه",fontSize=19.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("هزینهٔ این ماه: ", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AnimatedMoneyText(
                    value = spentRows.sumOf { it.amount },
                    includeWords = true,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick=onAdd,modifier=Modifier.fillMaxWidth()){Text("＋ تعریف بودجهٔ دسته‌بندی")}
        }
        if(budgets.isEmpty()) item { Text("هنوز بودجه‌ای تعریف نشده است. برای هر دسته‌بندی سقف هزینه تعیین کن.",modifier=Modifier.padding(18.dp)) }
        items(budgets,key={it.id}) { budget ->
            val spent=spentRows.filter{it.category.equals(budget.category,true)}.sumOf{it.amount}
            val ratio=spent.toDouble()/budget.monthlyLimit
            val tone=if(ratio>=1) MaterialTheme.colorScheme.error else if(ratio>=.8) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(15.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text(budget.category,fontWeight=FontWeight.Bold)
                        Text(if(ratio>=1)"عبور از سقف" else if(ratio>=.8)"نزدیک سقف" else "در محدوده",color=tone,fontSize=11.sp)
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedMoneyText(
                            value = spent,
                            includeWords = true,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text("از سقف", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AnimatedMoneyText(
                            value = budget.monthlyLimit,
                            includeWords = true,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedProgressIndicator(
                        progress = ratio.toFloat().coerceIn(0f, 1f),
                        modifier = Modifier.fillMaxWidth(),
                        color = tone
                    )
                    if(ratio>=.8) Text(if(ratio>=1)"${MoneyFormat.formatTomanWithWords(spent-budget.monthlyLimit)} بیشتر از بودجه خرج شده."
                        else "${MoneyFormat.formatTomanWithWords(budget.monthlyLimit-spent)} تا سقف باقی مانده.",color=tone,fontSize=11.sp)
                    Row { TextButton(onClick={onEdit(budget)}){Text("ویرایش")};TextButton(onClick={pendingBudgetDelete=budget}){Text("حذف",color=MaterialTheme.colorScheme.error)} }
                }
            }
        }
    }
    pendingBudgetDelete?.let { budget ->
        ConfirmActionDialog(
            title = "حذف بودجه؟",
            message = "بودجهٔ دسته‌بندی «" + budget.category + "» حذف می‌شود؛ تراکنش‌ها و مبالغ ثبت‌شده تغییر نمی‌کنند.",
            onDismiss = { pendingBudgetDelete = null },
            onConfirm = { pendingBudgetDelete = null; onDelete(budget) }
        )
    }
}

@Composable
fun CategoryBudgetDialog(initial:CategoryBudget?,categories:List<String>,onDismiss:()->Unit,onSave:(String,Long)->Unit) {
    var category by rememberSaveable(initial?.id){mutableStateOf(initial?.category.orEmpty())}
    var amount by rememberSaveable(initial?.id){mutableStateOf(initial?.monthlyLimit?.toString().orEmpty())}
    val parsed=MoneyFormat.parseToman(amount)
    val validationMessage = when {
        category.isBlank() -> "دسته‌بندی بودجه را وارد کن."
        parsed == null -> "سقف ماهانه را با رقم معتبر وارد کن."
        parsed <= 0L -> "سقف ماهانه باید بیشتر از صفر باشد."
        else -> null
    }
    AlertDialog(onDismissRequest=onDismiss,title={Text(if(initial==null)"بودجهٔ جدید" else "ویرایش بودجه")},
        text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(category,{category=it},label={Text("دسته‌بندی")},singleLine=true)
            Text("دسته‌بندی‌های موجود: ${categories.distinct().take(8).joinToString("، ")}",fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(amount,{amount=it},label={Text("سقف ماهانه به ${MoneyFormat.currencyLabel()}")},singleLine=true)
            FormValidationHint(validationMessage)
        }},
        confirmButton={TextButton(onClick={if(category.isNotBlank()&&parsed!=null&&parsed>0)onSave(category.trim(),parsed)},
            enabled=category.isNotBlank()&&parsed!=null&&parsed>0){Text("ذخیره")}},
        dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}})
}

@Composable
fun BackupRestorePreviewDialog(preview:BackupPreview,onDismiss:()->Unit,onConfirm:()->Unit) {
    AlertDialog(onDismissRequest=onDismiss,title={Text("پیش‌نمایش بازیابی")},
        text={Text(preview.asPersianText(),fontSize=13.sp)},
        confirmButton={TextButton(onClick=onConfirm){Text("تأیید و جایگزینی اطلاعات")}},
        dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}})
}

@Composable
fun CashflowScreen(entries:List<FinanceEntry>) {
    val months=(5 downTo 0).map { offset ->
        val cal=Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH,1);add(Calendar.MONTH,-offset) }
        val records=entries.filter { row ->
            val d=Calendar.getInstance().apply { timeInMillis=row.createdAt }
            d.get(Calendar.YEAR)==cal.get(Calendar.YEAR) && d.get(Calendar.MONTH)==cal.get(Calendar.MONTH)
        }
        Triple(java.text.SimpleDateFormat("MMM",java.util.Locale("fa")).format(cal.time),
            records.filter{it.isIncome}.sumOf{it.amount},records.filterNot{it.isIncome}.sumOf{it.amount})
    }
    val maximum=months.maxOfOrNull{maxOf(it.second,it.third)}?.coerceAtLeast(1L) ?: 1L
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { Text("جریان نقدی شش‌ماهه",fontSize=19.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=10.dp)) }
        items(months,key={it.first}) { month ->
            Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    Text(month.first,fontWeight=FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("درآمد: ", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                        AnimatedMoneyText(
                            value = month.second,
                            includeWords = true,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    AnimatedProgressIndicator(
                        progress = month.second.toFloat() / maximum,
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("هزینه: ", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        AnimatedMoneyText(
                            value = month.third,
                            includeWords = true,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    AnimatedProgressIndicator(
                        progress = month.third.toFloat() / maximum,
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.error
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("خالص: ", fontWeight = FontWeight.SemiBold)
                        AnimatedMoneyText(
                            value = month.second - month.third,
                            includeWords = true,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}
