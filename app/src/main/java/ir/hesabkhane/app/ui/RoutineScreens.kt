package ir.hesabkhane.app.ui

import androidx.compose.foundation.layout.Arrangement
import ir.hesabkhane.app.R
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.hesabkhane.app.data.BillReminder
import ir.hesabkhane.app.data.FinanceAccount
import ir.hesabkhane.app.data.IranianCategoryCatalog
import ir.hesabkhane.app.data.MoneyFormat
import ir.hesabkhane.app.data.RecurringTransaction
import ir.hesabkhane.app.data.UserSettings
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurringScreen(
    rules:List<RecurringTransaction>,
    onAdd:()->Unit,
    onEdit:(RecurringTransaction)->Unit,
    onToggle:(RecurringTransaction)->Unit,
    onRegister:(RecurringTransaction)->Unit,
    onDelete:(RecurringTransaction)->Unit
) {
    var pendingRuleDelete by remember { mutableStateOf<RecurringTransaction?>(null) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item {
            Text("تراکنش‌های تکرارشونده",fontSize=19.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=10.dp))
            Text("ثبت خودکار انجام نمی‌شود؛ هر نوبت سررسیدشده را خودت تأیید می‌کنی.",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp)
            Button(onClick=onAdd,modifier=Modifier.fillMaxWidth()){Text("＋ تعریف تراکنش تکرارشونده")}
        }
        if(rules.isEmpty()) item { Text("هنوز قاعده‌ای ثبت نشده است.",modifier=Modifier.padding(18.dp),color=MaterialTheme.colorScheme.onSurfaceVariant) }
        items(rules,key={it.id}) { rule ->
            val due=rule.nextDueAt<=System.currentTimeMillis()
            Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text(rule.title,fontWeight=FontWeight.Bold)
                        Text(if(!rule.active)"متوقف" else if(due)"سررسید شده" else "فعال",
                            color=if(!rule.active)MaterialTheme.colorScheme.onSurfaceVariant else if(due)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,fontSize=11.sp)
                    }
                    Text("${if(rule.isIncome)"درآمد" else "هزینه"} · ${rule.category} · هر ${rule.intervalDays} روز",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp)
                    Text("${MoneyFormat.formatTomanWithWords(rule.amount)}",fontWeight=FontWeight.SemiBold)
                    Text("سررسید بعدی: ${ir.hesabkhane.app.data.DateDisplay.format(rule.nextDueAt)}",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp)
                    FlowRow(
                        modifier=Modifier.fillMaxWidth(),
                        horizontalArrangement=Arrangement.spacedBy(4.dp),
                        verticalArrangement=Arrangement.spacedBy(3.dp)
                    ) {
                        OutlinedButton(onClick={onRegister(rule)},enabled=rule.active&&due){Text("ثبت این نوبت")}
                        TextButton(onClick={onEdit(rule)}){Text("ویرایش")}
                        TextButton(onClick={onToggle(rule)}){Text(if(rule.active)"توقف" else "فعال‌سازی")}
                        TextButton(onClick={pendingRuleDelete=rule}){Text("حذف",color=MaterialTheme.colorScheme.error)}
                    }
                }
            }
        }
    }
    pendingRuleDelete?.let { rule ->
        ConfirmActionDialog(
            title = "حذف قاعدهٔ تکرارشونده؟",
            message = "قاعده حذف می‌شود و دیگر نوبت جدیدی برای آن پیشنهاد نمی‌شود؛ تراکنش‌هایی که قبلاً ثبت کرده‌ای باقی می‌مانند.",
            onDismiss = { pendingRuleDelete = null },
            onConfirm = { pendingRuleDelete = null; onDelete(rule) }
        )
    }
}

@Composable
fun RecurringDialog(
    initial:RecurringTransaction?,
    accounts:List<FinanceAccount>,
    categories:List<String>,
    onDismiss:()->Unit,
    onSave:(String,Long,Boolean,String,String,Int,Long)->Unit
) {
    var title by rememberSaveable(initial?.id){mutableStateOf(initial?.title.orEmpty())}
    var amount by rememberSaveable(initial?.id){mutableStateOf(initial?.amount?.toString().orEmpty())}
    var income by rememberSaveable(initial?.id){mutableStateOf(initial?.isIncome?:false)}
    var category by rememberSaveable(initial?.id){mutableStateOf(initial?.category?:"متفرقه")}
    var accountId by rememberSaveable(initial?.id){mutableStateOf(initial?.accountId?:accounts.firstOrNull()?.id.orEmpty())}
    var interval by rememberSaveable(initial?.id){mutableStateOf(initial?.intervalDays?.toString()?:"30")}
    var nextDue by rememberSaveable(initial?.id){mutableStateOf(initial?.nextDueAt?:System.currentTimeMillis())}
    var showDate by rememberSaveable(initial?.id){mutableStateOf(false)}
    val parsedAmount=MoneyFormat.parseToman(amount)
    val parsedInterval=MoneyFormat.normalizeDigits(interval).toIntOrNull()
    val validationMessage = when {
        title.isBlank() -> "عنوان قاعده را وارد کن."
        accounts.isEmpty() -> "برای ثبت نوبت‌های این قاعده، ابتدا یک حساب مالی بساز."
        accountId.isBlank() -> "حساب مالی را انتخاب کن."
        parsedAmount == null -> "مبلغ را با رقم معتبر وارد کن."
        parsedAmount <= 0L -> "مبلغ باید بیشتر از صفر باشد."
        category.isBlank() -> "دسته‌بندی را وارد کن."
        parsedInterval == null || parsedInterval !in 1..365 -> "فاصلهٔ تکرار باید بین ۱ تا ۳۶۵ روز باشد."
        else -> null
    }
    AlertDialog(
        onDismissRequest=onDismiss,
        title={Text(if(initial==null)"قاعدهٔ تکرارشوندهٔ جدید" else "ویرایش قاعدهٔ تکرارشونده")},
        text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    if(income) Button(onClick={income=true},modifier=Modifier.weight(1f)){Text("درآمد")}
                    else OutlinedButton(onClick={income=true},modifier=Modifier.weight(1f)){Text("درآمد")}
                    if(!income) Button(onClick={income=false},modifier=Modifier.weight(1f)){Text("هزینه")}
                    else OutlinedButton(onClick={income=false},modifier=Modifier.weight(1f)){Text("هزینه")}
                }
                AccountSelector(accounts,accountId,"حساب", { accountId=it })
                OutlinedTextField(title,{title=it},label={Text("عنوان")},singleLine=true)
                OutlinedTextField(amount,{amount=it},label={Text("مبلغ به ${MoneyFormat.currencyLabel()}")},singleLine=true,
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                OutlinedTextField(category,{category=it},label={Text("دسته‌بندی")},singleLine=true)
                Text("دسته‌های موجود: ${categories.distinct().take(6).joinToString("، ")}",fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(interval,{interval=it},label={Text("فاصلهٔ تکرار به روز (۱ تا ۳۶۵)")},singleLine=true,
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                OutlinedButton(onClick={showDate=true},modifier=Modifier.fillMaxWidth()) {
                    Text("اولین سررسید: ${ir.hesabkhane.app.data.DateDisplay.format(nextDue)}")
                }
                FormValidationHint(validationMessage)
            }
        },
        confirmButton={
            TextButton(onClick={
                if(title.isNotBlank()&&parsedAmount!=null&&parsedAmount>0&&accountId.isNotBlank()&&
                    parsedInterval!=null&&parsedInterval in 1..365&&category.isNotBlank()) {
                    onSave(title.trim(),parsedAmount,income,category.trim(),accountId,parsedInterval,nextDue)
                }
            },enabled=title.isNotBlank()&&parsedAmount!=null&&parsedAmount>0&&accountId.isNotBlank()&&
                parsedInterval!=null&&parsedInterval in 1..365&&category.isNotBlank()){Text("ذخیره")}
        },
        dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}}
    )
    if(showDate) {
        val state=rememberDatePickerState(initialSelectedDateMillis=toUtcDay(nextDue))
        DatePickerDialog(onDismissRequest={showDate=false},
            confirmButton={TextButton(onClick={state.selectedDateMillis?.let{nextDue=toLocalDay(it)};showDate=false}){Text("انتخاب تاریخ")}},
            dismissButton={TextButton(onClick={showDate=false}){Text("انصراف")}}){DatePicker(state=state,showModeToggle=false)}
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillsScreen(
    bills:List<BillReminder>,
    accounts:List<FinanceAccount>,
    onAdd:()->Unit,
    onEdit:(BillReminder)->Unit,
    onPay:(BillReminder)->Unit,
    onSnooze:(BillReminder)->Unit,
    onDelete:(BillReminder)->Unit
) {
    var pendingBillDelete by remember { mutableStateOf<BillReminder?>(null) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item {
            Text("قبض‌ها و بدهی‌ها",fontSize=19.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=10.dp))
            Button(onClick=onAdd,modifier=Modifier.fillMaxWidth()){Text("＋ یادآور جدید")}
        }
        if(bills.isEmpty()) item { Text("یادآوری ثبت نشده است.",modifier=Modifier.padding(18.dp),color=MaterialTheme.colorScheme.onSurfaceVariant) }
        items(bills.sortedBy{it.dueAt},key={it.id}) { bill ->
            val late=!bill.paid&&bill.dueAt<System.currentTimeMillis()
            Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text(bill.title,fontWeight=FontWeight.Bold)
                        Text(if(bill.paid)"پرداخت شده" else if(late)"سررسید گذشته" else "در انتظار",
                            color=if(bill.paid)MaterialTheme.colorScheme.primary else if(late)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp)
                    }
                    Text("${MoneyFormat.formatTomanWithWords(bill.amount)} · ${accounts.firstOrNull{it.id==bill.accountId}?.name?: "حساب نامشخص"}",
                        fontSize=12.sp)
                    Text("سررسید: ${ir.hesabkhane.app.data.DateDisplay.format(bill.dueAt)}",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp)
                    if(bill.repeatMonthly) Text("تکرار ماهانه فعال است.",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
                    FlowRow(
                        modifier=Modifier.fillMaxWidth(),
                        horizontalArrangement=Arrangement.spacedBy(5.dp),
                        verticalArrangement=Arrangement.spacedBy(3.dp)
                    ) {
                        OutlinedButton(onClick={onPay(bill)},enabled=!bill.paid){Text("ثبت پرداخت")}
                        TextButton(onClick={onSnooze(bill)},enabled=!bill.paid){Text("تعویق یک‌روزه")}
                        TextButton(onClick={onEdit(bill)}){Text("ویرایش")}
                        TextButton(onClick={pendingBillDelete=bill}){Text("حذف",color=MaterialTheme.colorScheme.error)}
                    }
                }
            }
        }
    }
    pendingBillDelete?.let { bill ->
        ConfirmActionDialog(
            title = "حذف یادآور قبض؟",
            message = "یادآور «" + bill.title + "» و اعلان‌های زمان‌بندی‌شدهٔ آن حذف می‌شوند. تراکنش پرداخت‌شدهٔ دفتر مالی، در صورت وجود، دست‌نخورده می‌ماند.",
            onDismiss = { pendingBillDelete = null },
            onConfirm = { pendingBillDelete = null; onDelete(bill) }
        )
    }
}

@Composable
fun BillDialog(
    initial:BillReminder?,
    accounts:List<FinanceAccount>,
    categories:List<String>,
    onDismiss:()->Unit,
    onSave:(String,Long,Long,String,String,Boolean)->Unit
) {
    var title by rememberSaveable(initial?.id){mutableStateOf(initial?.title.orEmpty())}
    var amount by rememberSaveable(initial?.id){mutableStateOf(initial?.amount?.toString().orEmpty())}
    var accountId by rememberSaveable(initial?.id){mutableStateOf(initial?.accountId?:accounts.firstOrNull()?.id.orEmpty())}
    var category by rememberSaveable(initial?.id){mutableStateOf(initial?.category?:"قبض و بدهی")}
    var dueAt by rememberSaveable(initial?.id){mutableStateOf(initial?.dueAt?:System.currentTimeMillis())}
    var monthly by rememberSaveable(initial?.id){mutableStateOf(initial?.repeatMonthly?:false)}
    var showDate by rememberSaveable(initial?.id){mutableStateOf(false)}
    val parsed=MoneyFormat.parseToman(amount.ifBlank{"0"})
    val validationMessage = when {
        title.isBlank() -> "عنوان قبض یا بدهی را وارد کن."
        accounts.isEmpty() -> "برای یادآور پرداخت، ابتدا یک حساب مالی بساز."
        accountId.isBlank() -> "حساب پرداخت را انتخاب کن."
        parsed == null -> "مبلغ را با رقم معتبر وارد کن."
        parsed < 0L -> "مبلغ نمی‌تواند منفی باشد."
        category.isBlank() -> "دسته‌بندی را وارد کن."
        else -> null
    }
    AlertDialog(onDismissRequest=onDismiss,title={Text(if(initial==null)"یادآور قبض جدید" else "ویرایش یادآور")},
        text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            AccountSelector(accounts,accountId,"حساب پرداخت", {accountId=it})
            OutlinedTextField(title,{title=it},label={Text("عنوان قبض یا بدهی")},singleLine=true)
            OutlinedTextField(amount,{amount=it},label={Text("مبلغ تقریبی به ${MoneyFormat.currencyLabel()}")},singleLine=true,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(category,{category=it},label={Text("دسته‌بندی")},singleLine=true)
            Text("دسته‌ها: ${categories.distinct().take(5).joinToString("، ")}",fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick={showDate=true},modifier=Modifier.fillMaxWidth()){
                Text("سررسید: ${ir.hesabkhane.app.data.DateDisplay.format(dueAt)}")
            }
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween,modifier=Modifier.fillMaxWidth()){
                Text("تکرار ماهانه")
                Switch(checked=monthly,onCheckedChange={monthly=it})
            }
            FormValidationHint(validationMessage)
        }},
        confirmButton={TextButton(onClick={
            if(title.isNotBlank()&&parsed!=null&&parsed>=0&&accountId.isNotBlank()&&category.isNotBlank()) {
                onSave(title.trim(),parsed,dueAt,accountId,category.trim(),monthly)
            }
        },enabled=title.isNotBlank()&&parsed!=null&&parsed>=0&&accountId.isNotBlank()&&category.isNotBlank()){Text("ذخیره")}},
        dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}})
    if(showDate) {
        val state=rememberDatePickerState(initialSelectedDateMillis=toUtcDay(dueAt))
        DatePickerDialog(onDismissRequest={showDate=false},
            confirmButton={TextButton(onClick={state.selectedDateMillis?.let{dueAt=toLocalDay(it)};showDate=false}){Text("انتخاب تاریخ")}},
            dismissButton={TextButton(onClick={showDate=false}){Text("انصراف")}}){DatePicker(state=state,showModeToggle=false)}
    }
}

@Composable
fun CategoriesScreen(categories:List<String>,onAdd:(String)->Unit,onDelete:(String)->Unit) {
    var newCategory by rememberSaveable{mutableStateOf("")}
    var showDefaults by rememberSaveable{mutableStateOf(false)}
    var pendingCategoryDelete by remember { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        item {
            Text("دسته‌بندی‌ها",fontSize=19.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=10.dp))
            Text("دسته‌های آماده برای هزینه و درآمد همراه با مترادف‌های فارسی در پیشنهاد و جست‌وجو استفاده می‌شوند.",
                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp)
            TextButton(onClick={showDefaults=!showDefaults}) {
                Text(if(showDefaults)"پنهان‌کردن دسته‌های آماده" else
                    "مشاهده " + IranianCategoryCatalog.expenseGroups.size + " دسته هزینه و " +
                        IranianCategoryCatalog.incomeGroups.size + " دسته درآمد")
            }
        }
        if(showDefaults) {
            item { Text("دسته‌های هزینه",fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=6.dp)) }
            items(IranianCategoryCatalog.expenseGroups,key={"expense-"+it.id}) { group ->
                Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),shape=RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text(group.name,fontWeight=FontWeight.SemiBold)
                        Text(group.subcategories.joinToString("، "){it.name},color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
                    }
                }
            }
            item { Text("دسته‌های درآمد",fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=8.dp)) }
            items(IranianCategoryCatalog.incomeGroups,key={"income-"+it.id}) { group ->
                Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),shape=RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text(group.name,fontWeight=FontWeight.SemiBold)
                        Text(group.subcategories.joinToString("، "){it.name},color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
                    }
                }
            }
        }
        item {
            Text("دسته‌بندی‌های شخصی",fontSize=17.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=12.dp))
            OutlinedTextField(newCategory,{newCategory=it},label={Text("نام دسته‌بندی جدید")},singleLine=true,modifier=Modifier.fillMaxWidth())
            Button(onClick={if(newCategory.isNotBlank()) {onAdd(newCategory.trim());newCategory=""}},
                enabled=newCategory.isNotBlank(),modifier=Modifier.fillMaxWidth()){Text("افزودن دسته‌بندی")}
        }
        if(categories.isEmpty()) item { Text("هنوز دسته‌بندی شخصی وجود ندارد.",color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(12.dp)) }
        items(categories.distinct(),key={it}) { category ->
            Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=RoundedCornerShape(12.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    Text(category,fontWeight=FontWeight.Medium)
                    TextButton(onClick={pendingCategoryDelete=category}){Text("حذف",color=MaterialTheme.colorScheme.error)}
                }
            }
        }
    }
    pendingCategoryDelete?.let { category ->
        ConfirmActionDialog(
            title = "حذف دسته‌بندی شخصی؟",
            message = "دسته‌بندی «" + category + "» از گزینه‌های جدید حذف می‌شود؛ تراکنش‌های قبلی بدون تغییر باقی می‌مانند.",
            onDismiss = { pendingCategoryDelete = null },
            onConfirm = { pendingCategoryDelete = null; onDelete(category) }
        )
    }
}
@Composable
fun SettingsScreen(
    settings:UserSettings,
    remindersEnabled:Boolean,
    pinEnabled:Boolean,
    onCurrency:(String)->Unit,
    onCalendar:(Boolean)->Unit,
    onHideAmounts:(Boolean)->Unit,
    onThemeMode:(String)->Unit,
    onReminders:()->Unit,
    onSetPin:()->Unit,
    onRemovePin:()->Unit,
    onLockNow:()->Unit,
    fingerprintEnabled:Boolean=false,
    fingerprintAvailable:Boolean=false,
    onFingerprintChanged:(Boolean)->Unit={},
    onFamilyNameChanged:(String)->Unit={}
) {
    val uriHandler=LocalUriHandler.current
    var familyName by rememberSaveable(settings.familyName) { mutableStateOf(settings.familyName) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=HesabKhaneSpacing.md),verticalArrangement=Arrangement.spacedBy(HesabKhaneSpacing.sm)) {
        item {
            Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Text("تنظیمات",style=MaterialTheme.typography.titleLarge,modifier=Modifier.padding(top=HesabKhaneSpacing.sm))
                Text("حساب‌خانه · نسخهٔ ۱٫۶٫۰",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(HesabKhaneSpacing.md),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("فضای خانوادگی",fontWeight=FontWeight.Bold)
                    Text("نام این دفتر مشترک فقط روی همین دستگاه ذخیره می‌شود؛ حساب‌های جداگانه یا همگام‌سازی ابری ایجاد نمی‌کند.",
                        fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value=familyName,
                        onValueChange={familyName=it.take(48)},
                        label={Text("نام خانواده یا خانه")},
                        singleLine=true,
                        modifier=Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick={onFamilyNameChanged(familyName.trim().ifBlank { "خانوادهٔ ما" })},
                        enabled=familyName.isNotBlank(),
                        modifier=Modifier.fillMaxWidth()
                    ){Text("ذخیرهٔ نام فضای خانوادگی")}
                }
            }
        }
        item {
            Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(HesabKhaneSpacing.md),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                    Text("ظاهر برنامه",fontWeight=FontWeight.Bold)
                    Text("حالت نمایش حساب‌خانه را مستقل از تنظیمات ظاهری گوشی انتخاب کن.",
                        fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        listOf("system" to "سیستم","light" to "روشن","dark" to "تاریک").forEach { (mode,label) ->
                            if(settings.themeMode==mode) {
                                Button(onClick={onThemeMode(mode)},modifier=Modifier.weight(1f)){Text(label,fontSize=11.sp)}
                            } else {
                                OutlinedButton(onClick={onThemeMode(mode)},modifier=Modifier.weight(1f)){Text(label,fontSize=11.sp)}
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(HesabKhaneSpacing.md),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                    Text("واحد پول",fontWeight=FontWeight.Bold)
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        if(settings.currencyUnit=="toman") Button(onClick={onCurrency("toman")},modifier=Modifier.weight(1f)){Text("${MoneyFormat.currencyLabel()}")}
                        else OutlinedButton(onClick={onCurrency("toman")},modifier=Modifier.weight(1f)){Text("تومان")}
                        if(settings.currencyUnit=="rial") Button(onClick={onCurrency("rial")},modifier=Modifier.weight(1f)){Text("ریال")}
                        else OutlinedButton(onClick={onCurrency("rial")},modifier=Modifier.weight(1f)){Text("ریال")}
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)){Text("نمایش تقویم شمسی",fontWeight=FontWeight.Medium);Text("خاموش: تقویم میلادی",fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                        Switch(checked=settings.usePersianCalendar,onCheckedChange=onCalendar)
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)){Text("پنهان‌کردن مبلغ‌ها",fontWeight=FontWeight.Medium);Text("مبالغ به‌صورت نقطه نمایش داده می‌شوند",fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                        Switch(checked=settings.hideAmounts,onCheckedChange=onHideAmounts)
                    }
                }
            }
        }
        item {
            Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(HesabKhaneSpacing.md),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("اعلان‌ها",fontWeight=FontWeight.Bold)
                    Text(if(remindersEnabled)"اعلان‌های سررسید فعال‌اند." else "برای یادآور اقساط و قبض اجازهٔ اعلان لازم است.",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick=onReminders,modifier=Modifier.fillMaxWidth()){Text(if(remindersEnabled)"به‌روزرسانی وضعیت اعلان‌ها" else "فعال‌سازی اعلان‌ها")}
                }
            }
        }
        item {
            Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(HesabKhaneSpacing.md),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("حریم خصوصی",fontWeight=FontWeight.Bold)
                    Text("اطلاعات مالی روی همین دستگاه ذخیره می‌شوند. همگام‌سازی ابری فعال نیست؛ فایل CSV رمزگذاری نمی‌شود.",
                        fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick={uriHandler.openUri("https://github.com/dariushnahvi/hesabkhane/blob/main/PRIVACY_POLICY.md")},
                        modifier=Modifier.fillMaxWidth()
                    ){Text("مشاهدهٔ سیاست حریم خصوصی")}
                }
            }
        }
        item {
            Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(HesabKhaneSpacing.md),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("قفل برنامه",fontWeight=FontWeight.Bold)
                    Text(if(pinEnabled)"قفل PIN فعال است." else "برای بازکردن برنامه می‌توان PIN تعیین کرد.",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick=onSetPin,modifier=Modifier.fillMaxWidth()){Text(if(pinEnabled)"تغییر PIN" else "تنظیم PIN")}
                    if(pinEnabled) OutlinedButton(onClick=onRemovePin,modifier=Modifier.fillMaxWidth()){Text("غیرفعال‌کردن PIN")}
                    if(pinEnabled) OutlinedButton(onClick=onLockNow,modifier=Modifier.fillMaxWidth()){Text("قفل‌کردن همین حالا")}
                    if(pinEnabled) {
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("ورود با اثر انگشت",fontWeight=FontWeight.Medium)
                                Text(
                                    if(fingerprintAvailable) "برای ورود سریع؛ PIN همیشه جایگزین آن است."
                                    else "نیازمند Android 9 به بالا و اثر انگشت ثبت‌شده است.",
                                    fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked=fingerprintEnabled,
                                onCheckedChange=onFingerprintChanged,
                                enabled=fingerprintAvailable
                            )
                        }
                    }
                    Text("PIN فراموش‌شده از داخل برنامه قابل بازیابی نیست. فایل پشتیبان رمزگذاری‌شده را نگه دار؛ برای بازیابی پس از پاک‌کردن داده‌های برنامه، رمز پشتیبان لازم است.",
                        fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun PinSetupDialog(pinEnabled:Boolean,error:String?=null,onDismiss:()->Unit,onSave:(String,String?)->Unit) {
    var current by rememberSaveable{mutableStateOf("")}
    var pin by rememberSaveable{mutableStateOf("")}
    var repeat by rememberSaveable{mutableStateOf("")}
    val normalized=MoneyFormat.normalizeDigits(pin)
    val currentNormalized=MoneyFormat.normalizeDigits(current)
    AlertDialog(onDismissRequest=onDismiss,title={Text(if(pinEnabled)"تغییر PIN" else "تنظیم PIN")},
        text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            if(error!=null) Text(error,color=MaterialTheme.colorScheme.error,fontSize=11.sp)
            if(pinEnabled) OutlinedTextField(current,{current=it},label={Text("PIN فعلی")},singleLine=true,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(pin,{pin=it},label={Text("PIN جدید (۶ تا ۱۲ رقم)")},singleLine=true,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(repeat,{repeat=it},label={Text("تکرار PIN جدید")},singleLine=true,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        }},
        confirmButton={TextButton(onClick={onSave(normalized,if(pinEnabled)currentNormalized else null)},
            enabled=normalized.length in 6..12&&normalized.all(Char::isDigit)&&normalized==MoneyFormat.normalizeDigits(repeat)&&
                (!pinEnabled||(currentNormalized.length in 6..12))) {Text("ذخیره")}},
        dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}})
}

@Composable
fun PinUnlockDialog(error:String?=null,onUnlock:(String)->Unit) {
    var pin by rememberSaveable{mutableStateOf("")}
    AlertDialog(onDismissRequest={},title={Text("قفل حساب‌خانه")},
        text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("برای مشاهدهٔ اطلاعات مالی، PIN را وارد کن.")
            if(error!=null) Text(error,color=MaterialTheme.colorScheme.error,fontSize=11.sp)
            OutlinedTextField(pin,{pin=it},label={Text("PIN")},singleLine=true,
                visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        }},
        confirmButton={TextButton(onClick={onUnlock(MoneyFormat.normalizeDigits(pin))},enabled=pin.isNotBlank()){Text("بازکردن قفل")}},
        dismissButton={}
    )
}

private fun toUtcDay(millis:Long):Long {
    val local=Calendar.getInstance().apply{timeInMillis=millis}
    return Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
        clear();set(local.get(Calendar.YEAR),local.get(Calendar.MONTH),local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}
private fun toLocalDay(millis:Long):Long {
    val utc=Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply{timeInMillis=millis}
    return Calendar.getInstance().apply {
        clear();set(utc.get(Calendar.YEAR),utc.get(Calendar.MONTH),utc.get(Calendar.DAY_OF_MONTH),12,0,0)
    }.timeInMillis
}


@Composable
fun PinVerifyDialog(error:String?=null,onDismiss:()->Unit,onVerify:(String)->Unit) {
    var pin by rememberSaveable{mutableStateOf("")}
    AlertDialog(onDismissRequest=onDismiss,title={Text("تأیید PIN فعلی")},
        text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            if(error!=null) Text(error,color=MaterialTheme.colorScheme.error,fontSize=11.sp)
            OutlinedTextField(pin,{pin=it},label={Text("PIN فعلی")},singleLine=true,
                visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        }},
        confirmButton={TextButton(onClick={onVerify(MoneyFormat.normalizeDigits(pin))},enabled=pin.isNotBlank()){Text("تأیید")}},
        dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}})
}


@Composable
fun WelcomeLoginScreen(
    pinEnabled:Boolean,
    error:String?,
    onUnlock:(String)->Unit,
    onSetupPin:()->Unit,
    familyName:String="خانوادهٔ ما",
    biometricEnabled:Boolean=false,
    onBiometricUnlock:()->Unit={},
    themeMode:String=HesabKhaneThemeMode.SYSTEM
) {
    var pin by rememberSaveable { mutableStateOf("") }
    var showPinEntry by rememberSaveable { mutableStateOf(!biometricEnabled) }
    // Load the packaged welcome image through Compose's resource painter.
    // This keeps Android resource resolution in the same rendering path as the Image composable.
    val loginPortrait = painterResource(id = R.drawable.login_portrait)
    HesabKhaneTheme(themeMode) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier=Modifier.fillMaxSize().background(androidx.compose.material3.MaterialTheme.colorScheme.background),
                horizontalAlignment=Alignment.CenterHorizontally
            ) {
                LazyColumn(
                    modifier=Modifier.fillMaxSize(),
                    contentPadding=PaddingValues(start=18.dp,top=18.dp,end=18.dp,bottom=28.dp),
                    verticalArrangement=Arrangement.spacedBy(14.dp),
                    horizontalAlignment=Alignment.CenterHorizontally
                ) {
                    item {
                        androidx.compose.foundation.layout.Box(
                            modifier=Modifier.fillMaxWidth().height(198.dp).clip(RoundedCornerShape(26.dp))
                        ) {
                            Image(
                                painter = loginPortrait,
                                contentDescription = "عکس خانوادگی صفحهٔ ورود حساب‌خانه",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            androidx.compose.foundation.layout.Box(
                                modifier=Modifier.fillMaxSize().background(
                                    Brush.verticalGradient(
                                        colors=listOf(Color.Transparent,Color(0xB0102B23)),
                                        startY=100f
                                    )
                                )
                            )
                            Column(
                                modifier=Modifier.align(Alignment.BottomStart).padding(18.dp),
                                verticalArrangement=Arrangement.spacedBy(2.dp)
                            ) {
                                Text("حساب‌خانه",color=Color.White,fontSize=27.sp,fontWeight=FontWeight.Bold)
                                Text("مدیریت مالی خانواده، با خیال آسوده",color=Color.White.copy(alpha=.94f),fontSize=12.sp)
                            }
                        }
                    }
                    item {
                        Card(
                            modifier=Modifier.fillMaxWidth(),
                            colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),
                            shape=MaterialTheme.shapes.extraLarge,
                            elevation=CardDefaults.cardElevation(defaultElevation=2.dp)
                        ) {
                            Column(
                                modifier=Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=22.dp),
                                horizontalAlignment=Alignment.CenterHorizontally,
                                verticalArrangement=Arrangement.spacedBy(11.dp)
                            ) {
                                Text("خوش آمدید",fontSize=21.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
                                Text("فضای خانوادگی: " + familyName,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("اطلاعات مالی شما روی همین دستگاه نگه‌داری می‌شود.",
                                    fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,textAlign=TextAlign.Center)
                                androidx.compose.material3.HorizontalDivider(
                                    modifier=Modifier.fillMaxWidth(.32f),
                                    color=Color(0xFFB7CFBE),
                                    thickness=2.dp
                                )
                                if (pinEnabled) {
                                    if (biometricEnabled) {
                                        Button(
                                            onClick=onBiometricUnlock,
                                            modifier=Modifier.fillMaxWidth()
                                        ) {
                                            Text("ورود با اثر انگشت",fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                                        }
                                        TextButton(onClick={showPinEntry=!showPinEntry}) {
                                            Text(if(showPinEntry) "بستن ورود با PIN" else "ورود با PIN")
                                        }
                                    } else {
                                        Text("برای ورود امن، PIN خود را وارد کنید.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (showPinEntry || !biometricEnabled) {
                                        OutlinedTextField(
                                            value=pin,
                                            onValueChange={pin=it.filter { ch ->
                                                ch.isDigit() || ch in '۰'..'۹' || ch in '٠'..'٩'
                                            }.take(12)},
                                            label={Text("PIN ورود")},
                                            singleLine=true,
                                            modifier=Modifier.fillMaxWidth(),
                                            visualTransformation=PasswordVisualTransformation(),
                                            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.NumberPassword)
                                        )
                                        Button(
                                            onClick={onUnlock(MoneyFormat.normalizeDigits(pin))},
                                            enabled=pin.isNotBlank(),
                                            modifier=Modifier.fillMaxWidth()
                                        ) { Text("ورود امن به حساب‌خانه") }
                                    }
                                    if(error!=null) Text(error,color=MaterialTheme.colorScheme.error,fontSize=11.sp,textAlign=TextAlign.Center)
                                } else {
                                    Text(
                                        "برای فعال‌شدن ورود با اثر انگشت، ابتدا یک PIN پشتیبان بسازید.",
                                        fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,textAlign=TextAlign.Center
                                    )
                                    Button(onClick=onSetupPin,modifier=Modifier.fillMaxWidth()) {
                                        Text("راه‌اندازی قفل امن")
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            "اثر انگشت توسط اندروید بررسی می‌شود؛ حساب‌خانه تصویر یا دادهٔ اثر انگشت شما را دریافت نمی‌کند.",
                            color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp,textAlign=TextAlign.Center,
                            modifier=Modifier.fillMaxWidth().padding(horizontal=8.dp)
                        )
                    }
                }
            }
        }
    }
}
