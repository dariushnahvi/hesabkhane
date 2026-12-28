package ir.hesabkhane.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.hesabkhane.app.data.BankAccountLink
import ir.hesabkhane.app.data.BankBalanceHistory
import ir.hesabkhane.app.data.BankCard
import ir.hesabkhane.app.data.BankProfile
import ir.hesabkhane.app.data.BankSmsConfidence
import ir.hesabkhane.app.data.BankSmsDirection
import ir.hesabkhane.app.data.BankSmsUnitSource
import ir.hesabkhane.app.data.BankPatternRegistry
import ir.hesabkhane.app.data.BankSmsParser
import ir.hesabkhane.app.data.BankSmsKind
import ir.hesabkhane.app.data.BankSmsRecord
import ir.hesabkhane.app.data.BankSmsStatus
import ir.hesabkhane.app.data.BankSmsTransferPair
import ir.hesabkhane.app.data.BankSmsUnit
import ir.hesabkhane.app.data.DateDisplay
import ir.hesabkhane.app.data.FinanceAccount
import ir.hesabkhane.app.data.MoneyFormat
import ir.hesabkhane.app.data.IranianCategoryCatalog
import ir.hesabkhane.app.data.TransactionReconciliationEngine

@Composable
fun BankSmsAssistantScreen(
    records:List<BankSmsRecord>, banks:List<BankProfile>, bankLinks:List<BankAccountLink>,
    cards:List<BankCard>, balanceHistory:List<BankBalanceHistory>,
    financeAccounts:List<FinanceAccount>, ledgerBalances:Map<String,Long>,
    readPermission:Boolean, receivePermission:Boolean, liveReceiveEnabled:Boolean, scanInProgress:Boolean,
    onScanInbox:()->Unit, onSmartCleanup:()->Unit, onRequestSmsPermissions:()->Unit,
    onAddBank:(String,String,String)->Unit, onAddBankLink:(String,String,String,String)->Unit,
    onAddCard:(String,String,String)->Unit, onEditCard:(BankCard,String,String,String)->Unit,
    onToggleCard:(BankCard)->Unit, onAssignAccount:(BankSmsRecord,String)->Unit,
    onIgnore:(BankSmsRecord)->Unit, onRestoreIgnored:(BankSmsRecord)->Unit, onDelete:(BankSmsRecord)->Unit,
    onRegister:(BankSmsRecord,BankSmsUnit,String,Boolean,String?)->Unit,
    onUpdateBalance:(BankSmsRecord,BankSmsUnit,String)->Unit,
    onConfirmPair:(BankSmsTransferPair)->Unit, onAdjust:(BankAccountLink,Long)->Unit
) {
    var selectedRecord by remember { mutableStateOf<BankSmsRecord?>(null) }
    var showBankDialog by rememberSaveable { mutableStateOf(false) }
    var showLinkDialog by rememberSaveable { mutableStateOf(false) }
    var showCardDialog by rememberSaveable { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<BankCard?>(null) }
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    var timeFilter by rememberSaveable { mutableStateOf("ALL") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var kindFilter by rememberSaveable { mutableStateOf("ALL") }
    var bankFilter by rememberSaveable { mutableStateOf("ALL") }
    var minAmountText by rememberSaveable { mutableStateOf("") }
    var maxAmountText by rememberSaveable { mutableStateOf("") }
    var importExpanded by rememberSaveable { mutableStateOf(false) }
    var bankManagementExpanded by rememberSaveable { mutableStateOf(false) }
    var reconciliationExpanded by rememberSaveable { mutableStateOf(false) }
    var balanceHistoryExpanded by rememberSaveable { mutableStateOf(false) }
    var transferPairsExpanded by rememberSaveable { mutableStateOf(false) }
    val bankOptions = records.map { it.bankName }.distinct().sorted()
    val statusRecords=when(statusFilter) {
        "PENDING" -> records.filter{it.status==BankSmsStatus.PENDING}
        "REGISTERED" -> records.filter{it.status==BankSmsStatus.REGISTERED}
        "IGNORED" -> records.filter{it.status==BankSmsStatus.IGNORED}
        "SUSPICIOUS" -> records.filter{it.status==BankSmsStatus.SUSPICIOUS}
        else -> records
    }
    val minimumAmountToman = MoneyFormat.normalizeDigits(minAmountText).filter(Char::isDigit).toLongOrNull()
    val maximumAmountToman = MoneyFormat.normalizeDigits(maxAmountText).filter(Char::isDigit).toLongOrNull()
    val invalidAmountRange = minimumAmountToman != null && maximumAmountToman != null &&
        minimumAmountToman > maximumAmountToman
    val currentTime = System.currentTimeMillis()
    val localDayStart = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val timeThreshold = when (timeFilter) {
        "TODAY" -> localDayStart
        "LAST_6H" -> currentTime - 6L * 60L * 60L * 1000L
        "LAST_7D" -> currentTime - 7L * 24L * 60L * 60L * 1000L
        else -> null
    }
    val visibleRecords=statusRecords.filter { record ->
        val term = searchQuery.trim()
        val normalizedSearchDigits = MoneyFormat.normalizeDigits(term).filter(Char::isDigit)
        val matchesAmountSearch = normalizedSearchDigits.isNotBlank() && (
            record.amount?.toString()?.contains(normalizedSearchDigits) == true ||
                MoneyFormat.normalizeDigits(record.rawText).contains(normalizedSearchDigits)
            )
        val matchesQuery = term.isBlank() || record.bankName.contains(term, ignoreCase=true) ||
            record.sender.contains(term, ignoreCase=true) || record.rawText.contains(term, ignoreCase=true) ||
            record.reference.orEmpty().contains(term, ignoreCase=true) ||
            record.lastFourDigits.orEmpty().contains(term) || matchesAmountSearch
        val matchesKind = kindFilter == "ALL" ||
            (kindFilter == "PURCHASE" && record.kind==BankSmsKind.PURCHASE) ||
            (kindFilter == "DEPOSIT" && record.kind in setOf(BankSmsKind.DEPOSIT,BankSmsKind.TRANSFER_IN)) ||
            (kindFilter == "WITHDRAWAL" && record.kind in setOf(BankSmsKind.WITHDRAWAL,BankSmsKind.ATM_WITHDRAWAL)) ||
            (kindFilter == "TRANSFER" && record.kind in setOf(BankSmsKind.TRANSFER_IN,BankSmsKind.TRANSFER_OUT)) ||
            (kindFilter == "FAILED" && record.kind==BankSmsKind.FAILED) ||
            (kindFilter == "FEE" && record.kind==BankSmsKind.BANK_FEE) ||
            (kindFilter == "REFUND" && record.kind in setOf(BankSmsKind.REFUND,BankSmsKind.REVERSAL)) ||
            (kindFilter == "BALANCE" && record.kind==BankSmsKind.BALANCE) ||
            (kindFilter == "OTHER" && record.kind in setOf(BankSmsKind.UNKNOWN,BankSmsKind.NON_FINANCIAL,BankSmsKind.SECURITY_CODE))
        val amountToman = record.amount?.let { BankSmsParser.toToman(it, record.amountUnit) }
        val matchesBank = bankFilter == "ALL" || record.bankName == bankFilter
        val matchesMinimum = minimumAmountToman == null || (amountToman != null && amountToman >= minimumAmountToman)
        val matchesMaximum = maximumAmountToman == null || (amountToman != null && amountToman <= maximumAmountToman)
        val smsTime = record.transactionAt ?: record.receivedAt
        val matchesTime = timeThreshold == null || smsTime >= timeThreshold
        !invalidAmountRange && matchesQuery && matchesKind && matchesBank && matchesMinimum && matchesMaximum && matchesTime
    }
    val pending=records.count { it.status==BankSmsStatus.PENDING }
    val suspicious=records.count { it.status==BankSmsStatus.SUSPICIOUS }
    val financialDetected=records.count { it.kind !in setOf(BankSmsKind.UNKNOWN,BankSmsKind.NON_FINANCIAL,BankSmsKind.SECURITY_CODE) }
    val needsReview=pending+suspicious
    val hasActiveFilters=searchQuery.isNotBlank() || bankFilter!="ALL" || kindFilter!="ALL" ||
        statusFilter!="ALL" || timeFilter!="ALL" || minAmountText.isNotBlank() || maxAmountText.isNotBlank()
    val pairs=remember(records,bankLinks,cards) {
        TransactionReconciliationEngine.findInternalTransferPairs(records,bankLinks,cards)
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal=16.dp),
        contentPadding=PaddingValues(top=8.dp,bottom=22.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer),
                shape=RoundedCornerShape(24.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement=Arrangement.spacedBy(12.dp),
                    verticalAlignment=Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        Text("پیامک‌های مالی",fontWeight=FontWeight.Bold,
                            style=MaterialTheme.typography.titleLarge,
                            color=MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("بررسی، تکمیل و تأیید پیامک‌های مالی در یک‌جا",
                            color=MaterialTheme.colorScheme.onPrimaryContainer,
                            style=MaterialTheme.typography.bodySmall)
                        Text("پردازش روی همین گوشی انجام می‌شود؛ ثبت مالی فقط با تأیید تو.",
                            color=MaterialTheme.colorScheme.primary,fontSize=10.sp,fontWeight=FontWeight.Medium)
                    }
                    Surface(
                        color=MaterialTheme.colorScheme.surface.copy(alpha=0.72f),
                        shape=RoundedCornerShape(18.dp)
                    ) {
                        Text("SMS",modifier=Modifier.padding(horizontal=12.dp,vertical=15.dp),
                            color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.ExtraBold,fontSize=16.sp)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {
                SmsStat("کل پیامک‌ها",records.size,"▤",Modifier.weight(1f))
                SmsStat("مالی شناسایی‌شده",financialDetected,"↙",Modifier.weight(1f))
                SmsStat("نیازمند بررسی",needsReview,"!",Modifier.weight(1f))
            }
        }
        item {
            Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),shape=RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().animateContentSize().padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { importExpanded=!importExpanded },
                        verticalAlignment=Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                            Text("ورود و دریافت پیامک",fontWeight=FontWeight.Bold)
                            Text(
                                if(liveReceiveEnabled && receivePermission) "دریافت مستقیم فعال است"
                                else "اشتراک‌گذاری پیامک بدون مجوز صندوق ورودی",
                                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp
                            )
                        }
                        Text(if(importExpanded)"⌃" else "⌄",color=MaterialTheme.colorScheme.primary,fontSize=22.sp)
                    }
                    if(importExpanded) {
                        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text("روش پیشنهادی: پیامک بانک را در برنامهٔ پیامک گوشی انتخاب و از گزینهٔ اشتراک‌گذاری برای حساب‌خانه ارسال کن. این روش به مجوز خواندن پیامک نیاز ندارد.",
                                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp)
                            Button(
                                onClick=onScanInbox,
                                enabled=readPermission && !scanInProgress,
                                modifier=Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    when {
                                        scanInProgress -> "در حال بررسی پیامک‌ها..."
                                        readPermission -> "بررسی تا ۲۰٬۰۰۰ پیامک اخیر صندوق ورودی"
                                        else -> "خواندن صندوق ورودی فعال نیست"
                                    }
                                )
                            }
                            Text("فقط پیامک‌های دارای ساختار بانکی به فهرست دستیار اضافه می‌شوند؛ پیام‌های شخصی، تبلیغاتی و رمزهای یک‌بارمصرف کنار گذاشته می‌شوند.",
                                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
                            OutlinedButton(
                                onClick=onSmartCleanup,
                                enabled=records.any { it.status == BankSmsStatus.SUSPICIOUS },
                                modifier=Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if(records.any { it.status == BankSmsStatus.SUSPICIOUS })
                                        "بازبینی هوشمند پیامک‌های مشکوک قبلی"
                                    else "پیامک مشکوکی برای بازبینی وجود ندارد"
                                )
                            }
                            Text(
                                if(liveReceiveEnabled && receivePermission) "دریافت پیامک جدید فعال است."
                                else "دریافت مستقیم SMS اختیاری و وابسته به مجوزهای محدودشده و تأیید سیاست فروشگاه است.",
                                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp
                            )
                            OutlinedButton(onClick=onRequestSmsPermissions,modifier=Modifier.fillMaxWidth()) {
                                Text(if(readPermission||receivePermission)"مدیریت دسترسی پیامک" else "فعال‌سازی اختیاری دریافت مستقیم")
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),shape=RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().animateContentSize().padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { bankManagementExpanded=!bankManagementExpanded },
                        verticalAlignment=Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                            Text("مدیریت بانک، حساب و کارت",fontWeight=FontWeight.Bold)
                            Text("${banks.size} بانک · ${bankLinks.size} حساب متصل · ${cards.size} کارت",
                                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
                        }
                        Text(if(bankManagementExpanded)"⌃" else "⌄",color=MaterialTheme.colorScheme.primary,fontSize=22.sp)
                    }
                    if(bankManagementExpanded) {
                        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text("هر کارت به یک حساب واقعی متصل می‌شود. چند کارت برای یک حساب، موجودی مستقل و تکراری ایجاد نمی‌کنند.",
                                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
                            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                Button(onClick={showBankDialog=true},modifier=Modifier.weight(1f)){Text("افزودن بانک")}
                                OutlinedButton(
                                    onClick={showLinkDialog=true},
                                    modifier=Modifier.weight(1f),
                                    enabled=banks.isNotEmpty() && financeAccounts.isNotEmpty()
                                ){Text("اتصال حساب")}
                            }
                            if (banks.isEmpty() || financeAccounts.isEmpty()) {
                                Text(
                                    if (banks.isEmpty()) "برای اتصال، ابتدا یک بانک تعریف کن."
                                    else "برای اتصال بانکی، ابتدا یک حساب مالی بساز.",
                                    color=MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize=10.sp
                                )
                            }
                            OutlinedButton(onClick={ editingCard=null;showCardDialog=true },modifier=Modifier.fillMaxWidth(),
                                enabled=bankLinks.isNotEmpty()){Text("افزودن کارت به حساب بانکی")}
                            if(bankLinks.isEmpty()) Text(
                                "برای افزودن کارت، ابتدا یک حساب بانکی را به حساب دفتر متصل کن.",
                                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp
                            )
                            cards.forEach { card ->
                                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                                    horizontalArrangement=Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                                        Text(card.cardTitle + " · " + card.maskedCardNumber,fontSize=11.sp,fontWeight=FontWeight.Medium)
                                        Text((bankLinks.firstOrNull{it.id==card.bankAccountId}?.accountTitle ?: "حساب نامشخص") +
                                            if(card.active) " · فعال" else " · غیرفعال",
                                            fontSize=9.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(onClick={editingCard=card;showCardDialog=true}){Text("ویرایش",fontSize=10.sp)}
                                    TextButton(onClick={onToggleCard(card)}){Text(if(card.active)"غیرفعال" else "فعال",fontSize=10.sp)}
                                }
                            }
                        }
                    }
                }
            }
        }
        if(bankLinks.isNotEmpty()) {
            item {
                SmsSectionToggle("تطبیق موجودی بانکی","مقایسهٔ ماندهٔ دفتر با آخرین موجودی بانک",bankLinks.size,
                    reconciliationExpanded,{reconciliationExpanded=!reconciliationExpanded})
            }
            if(reconciliationExpanded) items(bankLinks,key={ "reconcile-" + it.id }) { link ->
                val ledger=ledgerBalances[link.financeAccountId] ?: 0L
                val difference=TransactionReconciliationEngine.balanceDifference(ledger,link.reportedBankBalance)
                BankReconciliationCard(
                    link=link,ledgerBalance=ledger,difference=difference,
                    financeAccountName=financeAccounts.firstOrNull{it.id==link.financeAccountId}?.name ?: "حساب نامشخص",
                    onAdjust={ difference?.let { delta->onAdjust(link,delta) } }
                )
            }
        }
        if(balanceHistory.isNotEmpty()) {
            item {
                SmsSectionToggle("تاریخچهٔ تطبیق موجودی","نمایش snapshotهای ثبت‌شدهٔ بانکی",balanceHistory.size,
                    balanceHistoryExpanded,{balanceHistoryExpanded=!balanceHistoryExpanded})
            }
            if(balanceHistoryExpanded) items(balanceHistory.take(30),key={"balance-history-" + it.id}) { row ->
                val bankLink=bankLinks.firstOrNull{it.id==row.bankAccountId}
                Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=RoundedCornerShape(13.dp)) {
                    Column(Modifier.fillMaxWidth().padding(11.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        Text(bankLink?.accountTitle ?: "حساب بانکی حذف‌شده",fontWeight=FontWeight.SemiBold,fontSize=12.sp)
                        row.reportedBalance?.let { Text("موجودی: " + MoneyFormat.formatTomanWithWords(it),fontSize=10.sp) }
                        row.availableBalance?.let { Text("قابل برداشت: " + MoneyFormat.formatTomanWithWords(it),fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant) }
                        row.blockedBalance?.let { Text("مسدود: " + MoneyFormat.formatTomanWithWords(it),fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant) }
                        Text(DateDisplay.format(row.observedAt) + " · " + row.note,fontSize=9.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if(pairs.isNotEmpty()) {
            item {
                SmsSectionToggle("پیشنهاد انتقال داخلی","تأیید انتقال‌های تطبیق‌شده پیش از ثبت",pairs.size,
                    transferPairsExpanded,{transferPairsExpanded=!transferPairsExpanded})
            }
            if(transferPairsExpanded) items(pairs,key={ "pair-" + it.outgoing.id + "-" + it.incoming.id }) { pair ->
                Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer),shape=MaterialTheme.shapes.medium) {
                    Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        Text(MoneyFormat.formatTomanWithWords(pair.amountToman),
                            fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                        val source=bankLinks.firstOrNull{it.id==pair.sourceBankAccountId}?.accountTitle ?: "مبدأ"
                        val destination=bankLinks.firstOrNull{it.id==pair.destinationBankAccountId}?.accountTitle ?: "مقصد"
                        Text("از " + source + " به " + destination,fontSize=11.sp,color=MaterialTheme.colorScheme.onSurface)
                        Button(onClick={onConfirmPair(pair)},modifier=Modifier.fillMaxWidth()){Text("تأیید و ثبت یک انتقال داخلی")}
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                    Text("فهرست پیامک‌ها",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                    Text("${visibleRecords.size} پیامک از ${records.size} مورد",fontSize=10.sp,
                        color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if(hasActiveFilters) TextButton(onClick={
                    searchQuery="";bankFilter="ALL";kindFilter="ALL";statusFilter="ALL";timeFilter="ALL";minAmountText="";maxAmountText=""
                }) { Text("پاک‌کردن فیلترها",fontSize=11.sp) }
            }
        }
        item {
            OutlinedTextField(
                value=searchQuery, onValueChange={searchQuery=it}, modifier=Modifier.fillMaxWidth(),
                singleLine=true, leadingIcon={Text("⌕",fontSize=22.sp,color=MaterialTheme.colorScheme.primary)},
                placeholder={Text("نام بانک، مبلغ، فرستنده یا شماره پیگیری")},
                label={Text("جست‌وجوی پیامک")}
            )
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf(
                    "ALL" to "همه زمان‌ها",
                    "TODAY" to "امروز",
                    "LAST_6H" to "۶ ساعت اخیر",
                    "LAST_7D" to "۷ روز اخیر"
                ).forEach { (key, label) ->
                    FilterChip(selected=timeFilter==key,onClick={timeFilter=key},label={Text(label,fontSize=10.sp)})
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                FilterChip(selected=bankFilter=="ALL",onClick={bankFilter="ALL"},label={Text("همه بانک‌ها",fontSize=9.sp)})
                bankOptions.forEach { bank ->
                    FilterChip(selected=bankFilter==bank,onClick={bankFilter=bank},label={Text(bank,fontSize=9.sp)})
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value=minAmountText,
                    onValueChange={minAmountText=MoneyFormat.normalizeDigits(it).filter(Char::isDigit)},
                    modifier=Modifier.weight(1f),singleLine=true,label={Text("از مبلغ (تومان)")},
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number)
                )
                OutlinedTextField(
                    value=maxAmountText,
                    onValueChange={maxAmountText=MoneyFormat.normalizeDigits(it).filter(Char::isDigit)},
                    modifier=Modifier.weight(1f),singleLine=true,label={Text("تا مبلغ (تومان)")},
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number)
                )
            }
            if (invalidAmountRange) {
                Text(
                    "حداقل مبلغ نمی‌تواند بیشتر از حداکثر مبلغ باشد.",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 10.sp
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf(
                    "ALL" to "همه انواع","PURCHASE" to "خرید","DEPOSIT" to "واریز",
                    "WITHDRAWAL" to "برداشت","TRANSFER" to "انتقال","FAILED" to "ناموفق",
                    "FEE" to "کارمزد","REFUND" to "برگشت وجه","BALANCE" to "موجودی","OTHER" to "سایر"
                ).forEach { (key,label) ->
                    FilterChip(selected=kindFilter==key,onClick={kindFilter=key},label={Text(label,fontSize=10.sp)})
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf(
                    "ALL" to "همه وضعیت‌ها",
                    "PENDING" to "در انتظار",
                    "REGISTERED" to "ثبت‌شده",
                    "IGNORED" to "نادیده",
                    "SUSPICIOUS" to "مشکوک"
                ).forEach { (key,label) ->
                    FilterChip(
                        selected=statusFilter==key,
                        onClick={statusFilter=key},
                        label={Text(label,fontSize=10.sp)}
                    )
                }
            }
        }
        if(visibleRecords.isEmpty()) item {
            Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant),
                shape=RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,
                    verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("▤",fontSize=34.sp,color=MaterialTheme.colorScheme.primary)
                    Text(if(records.isEmpty())"صندوق پیامک‌ها هنوز خالی است" else "پیامکی با این فیلتر پیدا نشد",
                        fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
                    Text(if(records.isEmpty())
                        "یک پیامک بانکی را از برنامهٔ پیامک گوشی با حساب‌خانه به اشتراک بگذار."
                        else "فیلترها را تغییر بده یا پاک کن تا پیامک‌های بیشتری نمایش داده شوند.",
                        fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
        items(visibleRecords,key={it.id}) { record ->
            BankSmsRecordCard(record,
                onReview={selectedRecord=record},
                onIgnore={onIgnore(record)},
                onRestore={onRestoreIgnored(record)},
                onDelete={onDelete(record)}
            )
        }
    }

    if(showBankDialog) BankProfileDialog(banks,onDismiss={showBankDialog=false},
        onSave={name,code,patterns->onAddBank(name,code,patterns);showBankDialog=false})
    if(showLinkDialog) BankAccountLinkDialog(banks,financeAccounts,bankLinks,onDismiss={showLinkDialog=false},
        onSave={bankId,financeId,title,masked->onAddBankLink(bankId,financeId,title,masked);showLinkDialog=false})
    if(showCardDialog) BankCardDialog(links=bankLinks,initial=editingCard,onDismiss={showCardDialog=false;editingCard=null},
        onSave={linkId,last4,title->
            if(editingCard==null) onAddCard(linkId,last4,title)
            else onEditCard(editingCard!!,linkId,last4,title)
            showCardDialog=false
            editingCard=null
        })
    selectedRecord?.let { record ->
        BankSmsReviewDialog(
            record=record,links=bankLinks,banks=banks,financeAccounts=financeAccounts,
            onAddBank=onAddBank,onAddBankLink=onAddBankLink,
            onDismiss={selectedRecord=null},
            onAssignAccount={linkId->onAssignAccount(record,linkId);selectedRecord=null},
            onRegister={reviewedRecord,unit,linkId,atmToWallet,destination->onRegister(reviewedRecord,unit,linkId,atmToWallet,destination);selectedRecord=null},
            onUpdateBalance={unit,linkId->onUpdateBalance(record,unit,linkId);selectedRecord=null},
            onIgnore={onIgnore(record);selectedRecord=null}
        )
    }
}

@Composable
private fun SmsStat(label:String,value:Int,mark:String,modifier:Modifier=Modifier) {
    Card(modifier,colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),
        shape=RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal=9.dp,vertical=10.dp),
            verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Surface(color=MaterialTheme.colorScheme.primaryContainer,shape=RoundedCornerShape(10.dp)) {
                Text(mark,modifier=Modifier.padding(horizontal=8.dp,vertical=4.dp),
                    color=MaterialTheme.colorScheme.onPrimaryContainer,fontWeight=FontWeight.Bold,fontSize=14.sp)
            }
            Text(value.toString(),fontSize=19.sp,fontWeight=FontWeight.Bold,
                color=MaterialTheme.colorScheme.onSurface)
            Text(label,fontSize=9.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines=2,overflow=TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SmsSectionToggle(
    title:String,subtitle:String,count:Int,expanded:Boolean,onClick:()->Unit
) {
    Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),
        shape=RoundedCornerShape(16.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick=onClick).padding(horizontal=14.dp,vertical=13.dp),
            verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(10.dp)
        ) {
            Surface(color=MaterialTheme.colorScheme.secondaryContainer,shape=RoundedCornerShape(11.dp)) {
                Text("▤",modifier=Modifier.padding(horizontal=10.dp,vertical=8.dp),
                    color=MaterialTheme.colorScheme.onSecondaryContainer,fontWeight=FontWeight.Bold)
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                Text(title,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                Text(subtitle,color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
            }
            Text(count.toString(),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary,fontSize=13.sp)
            Text(if(expanded)"⌃" else "⌄",color=MaterialTheme.colorScheme.primary,fontSize=20.sp)
        }
    }
}

@Composable
private fun BankSmsRecordCard(
    record:BankSmsRecord,onReview:()->Unit,onIgnore:()->Unit,onRestore:()->Unit,onDelete:()->Unit
) {
    var expanded by rememberSaveable(record.id) { mutableStateOf(false) }
    var showDeleteConfirmation by rememberSaveable(record.id) { mutableStateOf(false) }
    val statusColor=when(record.status) {
        BankSmsStatus.REGISTERED->MaterialTheme.colorScheme.primary
        BankSmsStatus.SUSPICIOUS->MaterialTheme.colorScheme.error
        BankSmsStatus.IGNORED->MaterialTheme.colorScheme.onSurfaceVariant
        BankSmsStatus.PENDING->MaterialTheme.colorScheme.tertiary
    }
    val statusContainer=when(record.status) {
        BankSmsStatus.REGISTERED->MaterialTheme.colorScheme.primaryContainer
        BankSmsStatus.SUSPICIOUS->MaterialTheme.colorScheme.errorContainer
        BankSmsStatus.IGNORED->MaterialTheme.colorScheme.surfaceVariant
        BankSmsStatus.PENDING->MaterialTheme.colorScheme.tertiaryContainer
    }
    val incoming=record.kind in setOf(BankSmsKind.DEPOSIT,BankSmsKind.TRANSFER_IN,BankSmsKind.REFUND)
    val outgoing=record.kind in setOf(BankSmsKind.PURCHASE,BankSmsKind.WITHDRAWAL,
        BankSmsKind.TRANSFER_OUT,BankSmsKind.ATM_WITHDRAWAL,BankSmsKind.BANK_FEE)
    val amountColor=when {
        incoming->MaterialTheme.colorScheme.primary
        outgoing->MaterialTheme.colorScheme.error
        else->MaterialTheme.colorScheme.onSurface
    }
    val kindMark=when {
        incoming->"＋"
        outgoing->"−"
        record.kind==BankSmsKind.BALANCE->"="
        else->"▤"
    }
    Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),
        shape=RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Surface(color=MaterialTheme.colorScheme.primaryContainer,shape=RoundedCornerShape(13.dp)) {
                    Text(kindMark,modifier=Modifier.padding(horizontal=11.dp,vertical=9.dp),
                        color=MaterialTheme.colorScheme.onPrimaryContainer,fontWeight=FontWeight.Bold,fontSize=18.sp)
                }
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                    Text(record.bankName,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface,
                        maxLines=1,overflow=TextOverflow.Ellipsis)
                    Text(record.sender + " · " + DateDisplay.format(record.transactionAt ?: record.receivedAt),
                        fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines=1,overflow=TextOverflow.Ellipsis)
                }
                Surface(color=statusContainer,shape=RoundedCornerShape(50)) {
                    Text(record.status.label(),modifier=Modifier.padding(horizontal=9.dp,vertical=5.dp),
                        fontSize=9.sp,color=statusColor,fontWeight=FontWeight.SemiBold)
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
                verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Text(record.kind.label(),fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    record.lastFourDigits?.takeIf{it.isNotBlank()}?.let {
                        Text("کارت ···· $it",fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                record.amount?.let { rawAmount ->
                    Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        Text((if(incoming)"+" else if(outgoing)"−" else "") +
                            MoneyFormat.formatRawAmountWithWords(rawAmount,record.amountUnit.label()),
                            fontWeight=FontWeight.Bold,color=amountColor,fontSize=15.sp,
                            maxLines=2,overflow=TextOverflow.Ellipsis)
                        Text("مبلغ پیامک",fontSize=9.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if(record.reference?.isNotBlank()==true) {
                Text("شناسهٔ پیگیری: ${record.reference}",fontSize=9.sp,
                    color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            Surface(color=MaterialTheme.colorScheme.surfaceVariant,shape=RoundedCornerShape(12.dp)) {
                Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text("متن پیامک",fontSize=9.sp,fontWeight=FontWeight.SemiBold,
                        color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(record.rawText.ifBlank { record.note },fontSize=11.sp,
                        color=MaterialTheme.colorScheme.onSurface,
                        maxLines=if(expanded) 30 else 2,overflow=TextOverflow.Ellipsis)
                    if(record.rawText.isNotBlank()) {
                        TextButton(onClick={expanded=!expanded},contentPadding=PaddingValues(0.dp)) {
                            Text(if(expanded)"بستن متن کامل" else "نمایش متن کامل",fontSize=10.sp)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End,
                verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick={showDeleteConfirmation=true}){Text("حذف",color=MaterialTheme.colorScheme.error,fontSize=10.sp)}
                if(record.status==BankSmsStatus.PENDING||record.status==BankSmsStatus.SUSPICIOUS) {
                    TextButton(onClick=onIgnore){Text("نادیده‌گرفتن",fontSize=10.sp)}
                    Button(onClick=onReview){Text("بررسی و ثبت")}
                } else if(record.status==BankSmsStatus.IGNORED) {
                    TextButton(onClick=onRestore){Text("بازگرداندن به بررسی",fontSize=10.sp)}
                }
            }
        }
    }
    if (showDeleteConfirmation) {
        ConfirmActionDialog(
            title = "حذف رکورد پیامک؟",
            message = "این پیامک از مرکز پیامک‌ها حذف می‌شود. اگر قبلاً برای آن تراکنشی در دفتر ثبت شده باشد، آن تراکنش و اطلاعات مالی مرتبط حذف نخواهند شد.",
            onDismiss = { showDeleteConfirmation = false },
            onConfirm = { showDeleteConfirmation = false; onDelete() }
        )
    }
}

@Composable
private fun BankReconciliationCard(
    link:BankAccountLink,financeAccountName:String,ledgerBalance:Long,difference:Long?,onAdjust:()->Unit
) {
    Card(colors=CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),shape=MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Text(link.accountTitle,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
            Text(link.maskedAccountNumber + " · " + financeAccountName,fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                Text("ماندهٔ دفتر",fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text(MoneyFormat.formatTomanWithWords(ledgerBalance),fontWeight=FontWeight.SemiBold,fontSize=11.sp)
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                Text("آخرین موجودی بانک",fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text(link.reportedBankBalance?.let { MoneyFormat.formatTomanWithWords(it) } ?: "هنوز ثبت نشده",
                    fontWeight=FontWeight.SemiBold,fontSize=11.sp)
            }
            if(difference!=null) {
                Text("اختلاف: " + MoneyFormat.formatTomanWithWords(difference),
                    color=if(difference==0L)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,fontWeight=FontWeight.Bold,fontSize=12.sp)
                Text("آخرین به‌روزرسانی: " + (link.lastReconciledAt?.let(DateDisplay::format) ?: "نامشخص"),
                    color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
                if(difference!=0L) OutlinedButton(onClick=onAdjust,modifier=Modifier.fillMaxWidth()) {
                    Text("ثبت اصلاح مغایرت به‌عنوان رویداد مالی")
                }
            }
            link.availableBalance?.let{Text("قابل برداشت: " + MoneyFormat.formatTomanWithWords(it),fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
            link.blockedBalance?.let{Text("مسدود: " + MoneyFormat.formatTomanWithWords(it),fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
        }
    }
}

@Composable
private fun BankProfileDialog(banks:List<BankProfile>,onDismiss:()->Unit,onSave:(String,String,String)->Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var patterns by rememberSaveable { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest=onDismiss,title={Text("افزودن بانک")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name,{name=it},label={Text("نام بانک")},singleLine=true)
            Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                TextButton(onClick={expanded=true}){Text("انتخاب بانک‌های رایج")}
                DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
                    BankPatternRegistry.knownBankNames().filterNot{known->banks.any{it.bankName==known}}.forEach { known ->
                        DropdownMenuItem(text={Text(known)},onClick={name=known;expanded=false})
                    }
                }
            }
            OutlinedTextField(code,{code=it},label={Text("کد بانک (اختیاری)")},singleLine=true)
            OutlinedTextField(patterns,{patterns=it},label={Text("شناسه‌های فرستندهٔ دقیق، جداشده با |")},singleLine=true)
            Text("الگوهای بانکی خاص تا زمان دریافت نمونهٔ معتبر فعال نمی‌شوند؛ این فهرست فقط برای شناسایی فرستنده است.",
                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
        }
    },confirmButton={TextButton(onClick={onSave(name.trim(),code.trim(),patterns.trim())},enabled=name.isNotBlank()){Text("ذخیره")}},
        dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}})
}

@Composable
private fun BankAccountLinkDialog(
    banks:List<BankProfile>,accounts:List<FinanceAccount>,existing:List<BankAccountLink>,
    onDismiss:()->Unit,onSave:(String,String,String,String)->Unit
) {
    var bankId by rememberSaveable { mutableStateOf(banks.firstOrNull()?.id.orEmpty()) }
    var financeId by rememberSaveable { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    var title by rememberSaveable { mutableStateOf("") }
    var masked by rememberSaveable { mutableStateOf("") }
    var bankMenu by remember { mutableStateOf(false) }
    var accountMenu by remember { mutableStateOf(false) }
    val bank=banks.firstOrNull{it.id==bankId}
    val finance=accounts.firstOrNull{it.id==financeId}
    val availableAccounts=accounts.filterNot{account->existing.any{it.financeAccountId==account.id}}
    AlertDialog(onDismissRequest=onDismiss,title={Text("اتصال حساب بانکی")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick={bankMenu=true},modifier=Modifier.fillMaxWidth()){Text(bank?.bankName ?: "انتخاب بانک")}
            DropdownMenu(expanded=bankMenu,onDismissRequest={bankMenu=false}) {
                banks.forEach { DropdownMenuItem(text={Text(it.bankName)},onClick={bankId=it.id;bankMenu=false}) }
            }
            OutlinedButton(
                onClick={accountMenu=true},modifier=Modifier.fillMaxWidth(),enabled=availableAccounts.isNotEmpty()
            ){Text(availableAccounts.firstOrNull{it.id==financeId}?.name ?: "انتخاب حساب دفتر")}
            DropdownMenu(expanded=accountMenu,onDismissRequest={accountMenu=false}) {
                availableAccounts.forEach { DropdownMenuItem(text={Text(it.name)},onClick={financeId=it.id;accountMenu=false}) }
            }
            if(availableAccounts.isEmpty()) Text(
                "همهٔ حساب‌های دفتر قبلاً به حساب بانکی دیگری متصل شده‌اند. برای چند کارت، اتصال موجود را از بخش مدیریت کارت انتخاب کن.",
                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp
            )
            OutlinedTextField(title,{title=it},label={Text("عنوان حساب بانکی (اختیاری)")},singleLine=true)
            OutlinedTextField(masked,{masked=it},label={Text("شماره حساب ماسک‌شده (اختیاری)")},singleLine=true)
            Text("هر حساب دفتر فقط یک بار به یک حساب بانکی واقعی متصل می‌شود؛ کارت‌های دیگر به همین پیوند وصل خواهند شد.",
                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
        }
    },confirmButton={TextButton(onClick={onSave(bankId,financeId,title.trim().ifBlank{finance?.name.orEmpty()},masked)},
        enabled=bankId.isNotBlank()&&financeId.isNotBlank()&&finance!=null&&availableAccounts.any{it.id==financeId}){Text("اتصال")}},
        dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}})
}

@Composable
private fun BankCardDialog(
    links:List<BankAccountLink>,
    initial:BankCard?,
    onDismiss:()->Unit,
    onSave:(String,String,String)->Unit
) {
    var linkId by rememberSaveable(initial?.id) { mutableStateOf(initial?.bankAccountId ?: links.firstOrNull()?.id.orEmpty()) }
    var last4 by rememberSaveable(initial?.id) { mutableStateOf(initial?.lastFourDigits.orEmpty()) }
    var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.cardTitle.orEmpty()) }
    var expanded by remember { mutableStateOf(false) }
    val link=links.firstOrNull{it.id==linkId}
    AlertDialog(onDismissRequest=onDismiss,title={Text(if(initial==null)"افزودن کارت" else "ویرایش کارت")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick={expanded=true},modifier=Modifier.fillMaxWidth()){Text(link?.accountTitle ?: "انتخاب حساب بانکی")}
            DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
                links.forEach { DropdownMenuItem(text={Text(it.accountTitle)},onClick={linkId=it.id;expanded=false}) }
            }
            OutlinedTextField(last4,{last4=ir.hesabkhane.app.data.BankSmsParser.normalize(it).filter(Char::isDigit).take(4)},
                label={Text("چهار رقم آخر کارت")},singleLine=true,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(title,{title=it},label={Text("عنوان کارت")},singleLine=true)
            Text("شمارهٔ کامل کارت ذخیره نمی‌شود.",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
        }
    },confirmButton={TextButton(onClick={onSave(linkId,last4,title)},enabled=linkId.isNotBlank()&&last4.length==4&&title.isNotBlank()){Text("ذخیره")}},
        dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}})
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun BankSmsReviewDialog(
    record:BankSmsRecord,
    links:List<BankAccountLink>,
    banks:List<BankProfile>,
    financeAccounts:List<FinanceAccount>,
    onAddBank:(String,String,String)->Unit,
    onAddBankLink:(String,String,String,String)->Unit,
    onDismiss:()->Unit,
    onAssignAccount:(String)->Unit,
    onRegister:(BankSmsRecord,BankSmsUnit,String,Boolean,String?)->Unit,
    onUpdateBalance:(BankSmsUnit,String)->Unit,
    onIgnore:()->Unit
) {
    var unit by rememberSaveable(record.id) { mutableStateOf(record.amountUnit) }
    var selectedDirection by rememberSaveable(record.id) { mutableStateOf(record.direction) }
    var categoryText by rememberSaveable(record.id) { mutableStateOf(record.category.ifBlank { record.kind.label() }) }
    var descriptionText by rememberSaveable(record.id) { mutableStateOf(record.description) }
    val categorySuggestion = remember(record.id, descriptionText, record.kind) {
        if (record.kind == BankSmsKind.PURCHASE) IranianCategoryCatalog.suggest(descriptionText, false) else null
    }
    val inferredBankId = banks.firstOrNull { it.id == record.bankId }?.id
        ?: banks.firstOrNull { it.bankName.equals(record.bankName, ignoreCase = true) }?.id.orEmpty()
    val previousLink = record.matchedBankAccountId?.let { id -> links.firstOrNull { it.id == id } }
    var selectedBankId by rememberSaveable(record.id) { mutableStateOf(previousLink?.bankId ?: inferredBankId) }
    var linkId by rememberSaveable(record.id) {
        mutableStateOf(previousLink?.id ?: links.firstOrNull { it.bankId == inferredBankId }?.id.orEmpty())
    }
    var showLinkOptions by rememberSaveable(record.id) { mutableStateOf(false) }
    var showCreateLink by rememberSaveable(record.id) { mutableStateOf(links.none { it.bankId == inferredBankId }) }
    var showBankOptions by rememberSaveable(record.id) { mutableStateOf(false) }
    var showFinanceOptions by rememberSaveable(record.id) { mutableStateOf(false) }
    var showInlineBankForm by rememberSaveable(record.id) { mutableStateOf(banks.isEmpty()) }
    var newBankName by rememberSaveable(record.id) {
        mutableStateOf(record.bankName.takeUnless { it == "بانک شناسایی‌نشده" }.orEmpty())
    }
    var newBankCode by rememberSaveable(record.id) { mutableStateOf("") }
    var newBankPatterns by rememberSaveable(record.id) { mutableStateOf("") }
    var connectionFinanceId by rememberSaveable(record.id) {
        mutableStateOf(financeAccounts.firstOrNull { a -> links.none { it.financeAccountId == a.id } }?.id.orEmpty())
    }
    var connectionTitle by rememberSaveable(record.id) {
        mutableStateOf(financeAccounts.firstOrNull { it.id == connectionFinanceId }?.name.orEmpty())
    }
    var maskedAccount by rememberSaveable(record.id) { mutableStateOf("") }
    var showRawMessage by rememberSaveable(record.id) { mutableStateOf(false) }
    var atmToWallet by rememberSaveable(record.id) { mutableStateOf(false) }
    var externalTransfer by rememberSaveable(record.id) { mutableStateOf(false) }
    var destinationId by rememberSaveable(record.id) {
        mutableStateOf(financeAccounts.firstOrNull { it.type == "cash" || it.type == "wallet" }?.id.orEmpty())
    }

    val selectedLink = links.firstOrNull { it.id == linkId }
    val selectedBank = selectedLink?.let { selected -> banks.firstOrNull { it.id == selected.bankId } }
        ?: banks.firstOrNull { it.id == selectedBankId }
    val selectedFinance = selectedLink?.let { selected -> financeAccounts.firstOrNull { it.id == selected.financeAccountId } }
    val matchingLinks = if (selectedBankId.isBlank()) emptyList() else links.filter { it.bankId == selectedBankId }
    val wallets = financeAccounts.filter { it.type == "cash" || it.type == "wallet" }
    val balanceValues = listOfNotNull(record.reportedBalance, record.availableBalance, record.blockedBalance)
    val convertedBalanceValues = balanceValues.map { BankSmsParser.toToman(it, unit) }
    val hasConvertibleBalance = convertedBalanceValues.any { it != null }
    val hasUnconvertibleBalance = convertedBalanceValues.any { it == null }
    val hasBalance = balanceValues.isNotEmpty()
    val amountInToman = record.amount?.let { BankSmsParser.toToman(it, unit) }
    val effectiveKind = when {
        record.kind in setOf(BankSmsKind.TRANSFER_IN, BankSmsKind.TRANSFER_OUT) ->
            if (selectedDirection == BankSmsDirection.INFLOW) BankSmsKind.TRANSFER_IN
            else if (selectedDirection == BankSmsDirection.OUTFLOW) BankSmsKind.TRANSFER_OUT
            else record.kind
        record.kind == BankSmsKind.UNKNOWN && selectedDirection == BankSmsDirection.INFLOW -> BankSmsKind.DEPOSIT
        record.kind == BankSmsKind.UNKNOWN && selectedDirection == BankSmsDirection.OUTFLOW -> BankSmsKind.WITHDRAWAL
        else -> record.kind
    }
    val blockedKinds = effectiveKind in setOf(
        BankSmsKind.FAILED, BankSmsKind.UNKNOWN, BankSmsKind.NON_FINANCIAL,
        BankSmsKind.SECURITY_CODE, BankSmsKind.BALANCE
    )
    val isRefundOrReversal = effectiveKind == BankSmsKind.REFUND || effectiveKind == BankSmsKind.REVERSAL
    val needsExternalConfirmation = effectiveKind == BankSmsKind.TRANSFER_OUT || effectiveKind == BankSmsKind.TRANSFER_IN
    val isRegistered = record.status == BankSmsStatus.REGISTERED
    val hasValidAmount = amountInToman != null && amountInToman > 0L
    val canUpdateBalance = hasBalance && hasConvertibleBalance && selectedLink != null &&
        unit != BankSmsUnit.UNKNOWN && !isRegistered
    val canRegister = !isRegistered && !blockedKinds && !isRefundOrReversal && hasValidAmount &&
        selectedLink != null &&
        (!needsExternalConfirmation || (selectedDirection != BankSmsDirection.UNKNOWN && externalTransfer)) &&
        (effectiveKind != BankSmsKind.ATM_WITHDRAWAL || !atmToWallet || wallets.any { it.id == destinationId })
    val canQueueRefundReview = !isRegistered && isRefundOrReversal && hasValidAmount && selectedLink != null
    val availableFinanceAccounts = financeAccounts.filter { account ->
        links.none { it.financeAccountId == account.id }
    }

    androidx.compose.runtime.LaunchedEffect(banks.map { it.id }) {
        if (selectedBankId.isBlank() || banks.none { it.id == selectedBankId }) {
            selectedBankId = banks.firstOrNull { it.bankName.equals(record.bankName, ignoreCase = true) }?.id.orEmpty()
        }
    }
    androidx.compose.runtime.LaunchedEffect(links.map { it.id }) {
        if (linkId.isBlank() || links.none { it.id == linkId }) {
            linkId = links.firstOrNull { it.bankId == selectedBankId }?.id.orEmpty()
        }
    }

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.94f)) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            when (effectiveKind) {
                                BankSmsKind.DEPOSIT, BankSmsKind.TRANSFER_IN -> "↓"
                                BankSmsKind.PURCHASE, BankSmsKind.WITHDRAWAL, BankSmsKind.ATM_WITHDRAWAL,
                                BankSmsKind.TRANSFER_OUT, BankSmsKind.BANK_FEE -> "↑"
                                BankSmsKind.BALANCE -> "≋"
                                else -> "!"
                            },
                            Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 23.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("بررسی تراکنش بانکی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(record.bankName + " · " + effectiveKind.label(),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(
                        color = when (record.status) {
                            BankSmsStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer
                            BankSmsStatus.SUSPICIOUS -> MaterialTheme.colorScheme.errorContainer
                            BankSmsStatus.REGISTERED -> MaterialTheme.colorScheme.primaryContainer
                            BankSmsStatus.IGNORED -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(record.status.label(), Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Card(
                    Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("مبلغ شناسایی‌شده", color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.labelMedium)
                        if (record.amount != null) {
                            Text(
                                if (amountInToman != null) MoneyFormat.formatTomanWithWords(amountInToman)
                                else MoneyFormat.formatRawAmountWithWords(record.amount, unit.label()),
                                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            Text("مبلغی در پیامک شناسایی نشد", style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(DateDisplay.format(record.transactionAt ?: record.receivedAt),
                                color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 11.sp)
                            Text(
                                java.text.SimpleDateFormat("HH:mm", java.util.Locale("fa"))
                                    .format(java.util.Date(record.transactionAt ?: record.receivedAt)),
                                color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 11.sp
                            )
                        }
                        if (!record.reference.isNullOrBlank()) {
                            Text("شناسهٔ پیگیری: " + record.reference,
                                color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (record.amount != null || hasBalance) {
                    ReviewSectionTitle("۱. تأیید واحد پول")
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("واحد ثبت‌شده در پیامک را بررسی کن. مبلغ نهایی در دفتر مالی به تومان ذخیره می‌شود.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.material3.FilterChip(
                                selected = unit == BankSmsUnit.TOMAN, onClick = { unit = BankSmsUnit.TOMAN },
                                label = { Text("تومان") }, modifier = Modifier.weight(1f)
                            )
                            androidx.compose.material3.FilterChip(
                                selected = unit == BankSmsUnit.RIAL, onClick = { unit = BankSmsUnit.RIAL },
                                label = { Text("ریال") }, modifier = Modifier.weight(1f)
                            )
                        }
                        if (unit == BankSmsUnit.UNKNOWN) {
                            ReviewInlineNotice("واحد پول هنوز تأیید نشده است؛ برای فعال‌شدن ثبت، تومان یا ریال را انتخاب کن.", true)
                        } else if (record.amount != null && amountInToman == null) {
                            ReviewInlineNotice("مبلغ ریالی باید مضرب ۱۰ باشد تا تبدیل آن به تومان دقیق و بدون گرد کردن باشد.", true)
                        } else if (amountInToman != null) {
                            ReviewInlineNotice("مبلغ تأییدشده برای دفتر مالی: " + MoneyFormat.formatTomanWithWords(amountInToman), false)
                        }
                    }
                }

                if (hasBalance) {
                    ReviewSectionTitle("۲. موجودی اعلام‌شدهٔ بانک")
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("این ارقام از مبلغ خود تراکنش جدا هستند و فقط با انتخاب عملیات موجودی ذخیره می‌شوند.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            record.reportedBalance?.let { ReviewAmountRow("موجودی کل", it, unit) }
                            record.availableBalance?.let { ReviewAmountRow("موجودی قابل برداشت", it, unit) }
                            record.blockedBalance?.let { ReviewAmountRow("موجودی مسدود", it, unit) }
                            if (unit != BankSmsUnit.UNKNOWN && hasUnconvertibleBalance) {
                                ReviewInlineNotice(
                                    "بعضی ارقام موجودی با واحد انتخاب‌شده قابل تبدیل دقیق نیستند؛ فقط مقادیر قابل تبدیل ذخیره می‌شوند.",
                                    true
                                )
                            }
                        }
                    }
                }

                if (record.kind in setOf(BankSmsKind.TRANSFER_IN, BankSmsKind.TRANSFER_OUT, BankSmsKind.UNKNOWN)) {
                    ReviewSectionTitle("تعیین جهت تراکنش")
                    Text("علامت مبلغ یا عبارت‌های قطعی بانک مبنای تشخیص‌اند؛ در موارد مبهم جهت را خودت انتخاب کن.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedDirection == BankSmsDirection.INFLOW,
                            onClick = { selectedDirection = BankSmsDirection.INFLOW },
                            label = { Text("واریز به حساب") }, modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = selectedDirection == BankSmsDirection.OUTFLOW,
                            onClick = { selectedDirection = BankSmsDirection.OUTFLOW },
                            label = { Text("برداشت از حساب") }, modifier = Modifier.weight(1f)
                        )
                    }
                    if (selectedDirection == BankSmsDirection.UNKNOWN) {
                        ReviewInlineNotice("جهت هنوز مشخص نشده است؛ برای ثبت، یکی از دو گزینه را انتخاب کن.", true)
                    }
                }

                ReviewSectionTitle(if (hasBalance) "۳. حساب بانکی مرتبط" else "۲. انتخاب حساب بانکی")
                Card(
                    Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        if (selectedLink != null) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
                                    Text("بانک", Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 10.sp)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(selectedLink.accountTitle, fontWeight = FontWeight.Bold)
                                    val detail = listOfNotNull(
                                        selectedBank?.bankName ?: record.bankName,
                                        selectedFinance?.name,
                                        selectedLink.maskedAccountNumber.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall)
                                }
                                Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                            }
                        } else {
                            Text("هنوز حسابی برای این بانک متصل نشده است.", fontWeight = FontWeight.SemiBold)
                            Text("یک حساب دفتر را به بانک وصل کن؛ این کار به‌تنهایی هیچ تراکنشی ثبت نمی‌کند.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }

                        OutlinedButton(
                            onClick = { showLinkOptions = !showLinkOptions },
                            Modifier.fillMaxWidth(), enabled = matchingLinks.isNotEmpty()
                        ) {
                            Text(if (showLinkOptions) "بستن فهرست حساب‌ها"
                                else if (selectedLink == null) "فهرست حساب‌های متصل" else "تغییر حساب بانکی")
                        }
                        androidx.compose.animation.AnimatedVisibility(showLinkOptions && matchingLinks.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                matchingLinks.forEach { option ->
                                    val accountName = financeAccounts.firstOrNull { it.id == option.financeAccountId }?.name
                                        ?: "حساب دفتر پیدا نشد"
                                    Surface(
                                        Modifier.fillMaxWidth().clickable { linkId = option.id; showLinkOptions = false },
                                        color = if (option.id == linkId) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(13.dp),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp, if (option.id == linkId) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Row(Modifier.fillMaxWidth().padding(11.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(option.accountTitle, fontWeight = FontWeight.SemiBold)
                                                Text(accountName + " · " + option.maskedAccountNumber.ifBlank { "شماره حساب ثبت نشده" },
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                            }
                                            if (option.id == linkId) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedButton(onClick = { showCreateLink = !showCreateLink }, Modifier.fillMaxWidth()) {
                            Text(if (showCreateLink) "بستن فرم اتصال حساب" else "＋ اتصال حساب جدید")
                        }
                        androidx.compose.animation.AnimatedVisibility(showCreateLink) {
                            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Text("اتصال جدید", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (banks.isNotEmpty()) {
                                    Text("بانک", style = MaterialTheme.typography.labelMedium)
                                    OutlinedButton(onClick = { showBankOptions = !showBankOptions }, Modifier.fillMaxWidth()) {
                                        Text(banks.firstOrNull { it.id == selectedBankId }?.bankName ?: "انتخاب بانک")
                                    }
                                    androidx.compose.animation.AnimatedVisibility(showBankOptions) {
                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            banks.forEach { bank ->
                                                Surface(
                                                    Modifier.fillMaxWidth().clickable {
                                                        selectedBankId = bank.id
                                                        linkId = links.firstOrNull { it.bankId == bank.id }?.id.orEmpty()
                                                        showBankOptions = false
                                                    },
                                                    color = if (bank.id == selectedBankId) MaterialTheme.colorScheme.primaryContainer
                                                        else MaterialTheme.colorScheme.surface,
                                                    shape = RoundedCornerShape(12.dp)
                                                ) {
                                                    Text(bank.bankName, Modifier.padding(11.dp),
                                                        fontWeight = if (bank.id == selectedBankId) FontWeight.Bold else FontWeight.Normal)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    ReviewInlineNotice("برای این پیامک هنوز پروفایل بانکی نداریم. ابتدا نام بانک را ثبت کن.", true)
                                }

                                OutlinedButton(onClick = { showInlineBankForm = !showInlineBankForm }, Modifier.fillMaxWidth()) {
                                    Text(if (showInlineBankForm) "بستن فرم افزودن بانک" else "＋ افزودن پروفایل بانک")
                                }
                                androidx.compose.animation.AnimatedVisibility(showInlineBankForm) {
                                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                        OutlinedTextField(newBankName, { newBankName = it }, Modifier.fillMaxWidth(),
                                            singleLine = true, label = { Text("نام بانک") })
                                        OutlinedTextField(newBankCode, { newBankCode = it }, Modifier.fillMaxWidth(),
                                            singleLine = true, label = { Text("کد بانک (اختیاری)") })
                                        OutlinedTextField(newBankPatterns, { newBankPatterns = it }, Modifier.fillMaxWidth(),
                                            singleLine = true, label = { Text("شناسهٔ فرستنده (اختیاری)") })
                                        Button(
                                            onClick = {
                                                val cleanName = newBankName.trim()
                                                onAddBank(cleanName, newBankCode.trim(), newBankPatterns.trim())
                                                selectedBankId = banks.firstOrNull { it.bankName.equals(cleanName, ignoreCase = true) }?.id
                                                    ?: banks.lastOrNull()?.id.orEmpty()
                                                showInlineBankForm = false
                                            },
                                            enabled = newBankName.isNotBlank(), modifier = Modifier.fillMaxWidth()
                                        ) { Text("ذخیره بانک") }
                                    }
                                }

                                Text("حساب دفتر مالی", style = MaterialTheme.typography.labelMedium)
                                OutlinedButton(
                                    onClick = { showFinanceOptions = !showFinanceOptions },
                                    Modifier.fillMaxWidth(), enabled = availableFinanceAccounts.isNotEmpty()
                                ) {
                                    Text(availableFinanceAccounts.firstOrNull { it.id == connectionFinanceId }?.name
                                        ?: "انتخاب حساب دفتر")
                                }
                                androidx.compose.animation.AnimatedVisibility(showFinanceOptions) {
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        availableFinanceAccounts.forEach { account ->
                                            Surface(
                                                Modifier.fillMaxWidth().clickable {
                                                    connectionFinanceId = account.id
                                                    connectionTitle = account.name
                                                    showFinanceOptions = false
                                                },
                                                color = if (account.id == connectionFinanceId) MaterialTheme.colorScheme.primaryContainer
                                                    else MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text(account.name, Modifier.padding(11.dp),
                                                    fontWeight = if (account.id == connectionFinanceId) FontWeight.Bold else FontWeight.Normal)
                                            }
                                        }
                                    }
                                }
                                if (financeAccounts.isEmpty()) {
                                    ReviewInlineNotice("هنوز حساب مالی در دفتر ساخته نشده است؛ ابتدا از بخش «حساب‌ها» یک حساب بساز.", true)
                                } else if (availableFinanceAccounts.isEmpty()) {
                                    ReviewInlineNotice("همهٔ حساب‌های دفتر به یک حساب بانکی متصل‌اند. از فهرست حساب‌های متصل، حساب موجود را انتخاب کن.", true)
                                }
                                OutlinedTextField(connectionTitle, { connectionTitle = it }, Modifier.fillMaxWidth(),
                                    singleLine = true, label = { Text("عنوان حساب بانکی") })
                                OutlinedTextField(maskedAccount, { maskedAccount = BankSmsParser.normalize(it).take(24) },
                                    Modifier.fillMaxWidth(), singleLine = true,
                                    label = { Text("شماره حساب ماسک‌شده (اختیاری)") })
                                Text("هر حساب دفتر فقط یک بار به یک حساب بانکی وصل می‌شود؛ چند کارت می‌توانند به همان اتصال متصل باشند.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                Button(
                                    onClick = {
                                        val cleanTitle = connectionTitle.trim().ifBlank {
                                            financeAccounts.firstOrNull { it.id == connectionFinanceId }?.name.orEmpty()
                                        }
                                        onAddBankLink(selectedBankId, connectionFinanceId, cleanTitle, maskedAccount.trim())
                                        val created = links.firstOrNull {
                                            it.bankId == selectedBankId && it.financeAccountId == connectionFinanceId
                                        }
                                        if (created != null) {
                                            linkId = created.id
                                            showCreateLink = false
                                            showLinkOptions = false
                                        }
                                    },
                                    enabled = selectedBankId.isNotBlank() && connectionFinanceId.isNotBlank() &&
                                        connectionTitle.isNotBlank() &&
                                        availableFinanceAccounts.any { it.id == connectionFinanceId },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("ساخت اتصال و انتخاب همین حساب") }
                            }
                        }
                    }
                }

                if (needsExternalConfirmation) {
                    ReviewSectionTitle("۴. نوع انتقال")
                    Text("مشخص کن انتقال به شخص دیگری بوده یا بین حساب‌های خودت انجام شده است.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.FilterChip(
                            selected = externalTransfer, onClick = { externalTransfer = true },
                            label = { Text("انتقال بیرونی") }, modifier = Modifier.weight(1f)
                        )
                        androidx.compose.material3.FilterChip(
                            selected = !externalTransfer, onClick = { externalTransfer = false },
                            label = { Text("بین حساب‌های خودم") }, modifier = Modifier.weight(1f)
                        )
                    }
                    if (!externalTransfer) {
                        ReviewInlineNotice("ثبت به‌عنوان انتقال بیرونی متوقف است. دو پیامک مبدأ و مقصد را به حساب‌های خود متصل کن تا پیشنهاد انتقال داخلی بررسی شود.", false)
                    }
                }

                if (record.kind == BankSmsKind.ATM_WITHDRAWAL) {
                    ReviewSectionTitle("۵. نحوهٔ ثبت برداشت خودپرداز")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.FilterChip(
                            selected = !atmToWallet, onClick = { atmToWallet = false },
                            label = { Text("هزینهٔ نقدی") }, modifier = Modifier.weight(1f)
                        )
                        androidx.compose.material3.FilterChip(
                            selected = atmToWallet, onClick = { atmToWallet = true },
                            label = { Text("انتقال به کیف پول") }, modifier = Modifier.weight(1f)
                        )
                    }
                    if (atmToWallet) {
                        Text("کیف پول یا حساب نقدی مقصد را انتخاب کن.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (wallets.isEmpty()) {
                            ReviewInlineNotice("هیچ حساب نقدی یا کیف پولی برای مقصد وجود ندارد؛ برداشت را به‌عنوان هزینهٔ نقدی ثبت کن یا ابتدا کیف پول بساز.", true)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                wallets.forEach { wallet ->
                                    Surface(
                                        Modifier.fillMaxWidth().clickable { destinationId = wallet.id },
                                        color = if (wallet.id == destinationId) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(wallet.name, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                            if (wallet.id == destinationId) Text("✓", color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ReviewSectionTitle("دسته‌بندی و توضیحات")
                OutlinedTextField(
                    value = categoryText,
                    onValueChange = { categoryText = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("دسته‌بندی تراکنش") },
                    placeholder = { Text("مثلاً خوراک، خرید یا حمل‌ونقل") }
                )
                if (categoryText == record.kind.label() && categorySuggestion != null) {
                    TextButton(onClick = { categoryText = categorySuggestion.category }) {
                        Text("پیشنهاد دسته: " + categorySuggestion.category, fontSize = 11.sp)
                    }
                }
                OutlinedTextField(
                    value = descriptionText,
                    onValueChange = { descriptionText = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    label = { Text("توضیحات دلخواه") },
                    placeholder = { Text("شرح کوتاه این تراکنش") }
                )

                if (record.confidence != BankSmsConfidence.HIGH || record.status == BankSmsStatus.SUSPICIOUS) {
                    ReviewInlineNotice(
                        "اطمینان تشخیص: " + record.confidence.label() +
                            if (record.status == BankSmsStatus.SUSPICIOUS) " · این پیامک مشکوک علامت‌گذاری شده است."
                            else " · پیش از ثبت، متن و مبلغ را با پیام بانک تطبیق بده.",
                        true
                    )
                } else {
                    ReviewInlineNotice("اطمینان تشخیص بالا؛ ثبت مالی همچنان فقط با اقدام صریح شما انجام می‌شود.", false)
                }
                if (record.note.isNotBlank()) {
                    Text(record.note, color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodySmall)
                }
                if (record.transactionAt == null) {
                    ReviewInlineNotice("تاریخ واقعی تراکنش در متن نبود؛ زمان دریافت پیامک برای ثبت استفاده می‌شود.", true)
                }
                if (record.rawText.isNotBlank()) {
                    androidx.compose.material3.TextButton(
                        onClick = { showRawMessage = !showRawMessage }, modifier = Modifier.fillMaxWidth()
                    ) { Text(if (showRawMessage) "بستن متن کامل پیامک" else "مشاهدهٔ متن کامل پیامک") }
                    androidx.compose.animation.AnimatedVisibility(showRawMessage) {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp)) {
                            Text(record.rawText, Modifier.fillMaxWidth().padding(13.dp),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            androidx.compose.material3.Surface(
                Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp, shadowElevation = 4.dp
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val actionHint = when {
                        isRegistered -> "این پیامک قبلاً در دفتر مالی ثبت شده است."
                        blockedKinds && effectiveKind != BankSmsKind.BALANCE -> "این نوع پیامک تراکنش مالی قابل ثبت ندارد."
                        effectiveKind == BankSmsKind.BALANCE && !hasBalance -> "موجودی قابل استفاده‌ای در پیامک پیدا نشد."
                        (record.amount != null || hasBalance) && unit == BankSmsUnit.UNKNOWN -> "برای ادامه، واحد پول را مشخص کن."
                        hasBalance && unit != BankSmsUnit.UNKNOWN && !hasConvertibleBalance ->
                            "هیچ‌یک از ارقام موجودی با واحد انتخاب‌شده قابل تبدیل دقیق نیست."
                        record.amount != null && amountInToman == null -> "مبلغ با واحد انتخاب‌شده قابل تبدیل دقیق نیست."
                        record.amount == null && !hasBalance && !blockedKinds && !isRefundOrReversal ->
                            "مبلغ تراکنش در پیامک پیدا نشد؛ این پیامک را ثبت نکن و متن اصلی را بررسی کن."
                        selectedLink == null -> "یک حساب بانکی متصل را انتخاب کن یا اتصال جدید بساز."
                        needsExternalConfirmation && selectedDirection == BankSmsDirection.UNKNOWN -> "جهت انتقال را مشخص کن؛ بدون تعیین واریز یا برداشت ثبت ممکن نیست."
                        needsExternalConfirmation && !externalTransfer -> "نوع انتقال را مشخص کن؛ انتقال داخلی در بخش تطبیق ثبت می‌شود."
                        effectiveKind == BankSmsKind.ATM_WITHDRAWAL && atmToWallet && wallets.none { it.id == destinationId } ->
                            "کیف پول مقصد را انتخاب کن."
                        else -> null
                    }
                    if (actionHint != null) {
                        Text(actionHint, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                    }

                    if (canRegister) {
                        Button(onClick = {
                            val resolvedDirection = when (effectiveKind) {
                                BankSmsKind.DEPOSIT, BankSmsKind.TRANSFER_IN -> BankSmsDirection.INFLOW
                                BankSmsKind.PURCHASE, BankSmsKind.WITHDRAWAL, BankSmsKind.TRANSFER_OUT,
                                BankSmsKind.ATM_WITHDRAWAL, BankSmsKind.BANK_FEE -> BankSmsDirection.OUTFLOW
                                else -> selectedDirection
                            }
                            val reviewedRecord = record.copy(
                                kind = effectiveKind,
                                direction = resolvedDirection,
                                amountUnit = unit,
                                amountUnitSource = if (unit != record.amountUnit) BankSmsUnitSource.MANUAL else record.amountUnitSource,
                                category = categoryText.trim(),
                                description = descriptionText.trim()
                            )
                            onRegister(reviewedRecord, unit, linkId, atmToWallet, destinationId.takeIf { atmToWallet })
                        }, modifier = Modifier.fillMaxWidth()) { Text("تأیید و ثبت در دفتر") }
                    } else if (canQueueRefundReview) {
                        Button(onClick = {
                            val reviewedRecord = record.copy(
                                amountUnit = unit,
                                amountUnitSource = if (unit != record.amountUnit) BankSmsUnitSource.MANUAL else record.amountUnitSource,
                                category = categoryText.trim(),
                                description = descriptionText.trim()
                            )
                            onRegister(reviewedRecord, unit, linkId, false, null)
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text("ارسال برگشت وجه برای بررسی دستی")
                        }
                    } else if (hasBalance && !isRegistered) {
                        Button(onClick = { onUpdateBalance(unit, linkId) }, enabled = canUpdateBalance,
                            modifier = Modifier.fillMaxWidth()) { Text("ذخیرهٔ موجودی بانک") }
                    }
                    if (canUpdateBalance && (canRegister || canQueueRefundReview)) {
                        OutlinedButton(onClick = { onUpdateBalance(unit, linkId) }, modifier = Modifier.fillMaxWidth()) {
                            Text("فقط به‌روزرسانی موجودی بانک")
                        }
                    }

                    if (selectedLink != null && !isRegistered) {
                        OutlinedButton(onClick = { onAssignAccount(linkId) }, modifier = Modifier.fillMaxWidth()) {
                            Text("فقط اتصال پیامک به این حساب")
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        if (!isRegistered && record.status != BankSmsStatus.IGNORED) {
                            androidx.compose.material3.TextButton(onClick = onIgnore) {
                                Text("نادیده‌گرفتن", color = MaterialTheme.colorScheme.error)
                            }
                        } else Spacer(Modifier)
                        androidx.compose.material3.TextButton(onClick = onDismiss) { Text("بستن") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewSectionTitle(value:String) {
    Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun ReviewInlineNotice(value:String,isWarning:Boolean) {
    Surface(
        Modifier.fillMaxWidth(),
        color = if (isWarning) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(13.dp)
    ) {
        Text(value, Modifier.padding(11.dp),
            color = if (isWarning) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ReviewAmountRow(label:String,rawAmount:Long,unit:BankSmsUnit) {
    val valueInToman = BankSmsParser.toToman(rawAmount, unit)
    val displayValue = valueInToman?.let { MoneyFormat.formatTomanWithWords(it) }
        ?: if (unit == BankSmsUnit.UNKNOWN) "واحد پول را تأیید کن" else "با واحد انتخابی قابل تبدیل دقیق نیست"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text(displayValue, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodySmall)
    }
}

private fun BankSmsKind.label():String=when(this) {
    BankSmsKind.PURCHASE->"خرید/پرداخت"
    BankSmsKind.WITHDRAWAL->"برداشت"
    BankSmsKind.TRANSFER_OUT->"انتقال خروجی"
    BankSmsKind.DEPOSIT->"واریز"
    BankSmsKind.TRANSFER_IN->"انتقال ورودی"
    BankSmsKind.ATM_WITHDRAWAL->"برداشت خودپرداز"
    BankSmsKind.BANK_FEE->"کارمزد بانکی"
    BankSmsKind.REFUND->"برگشت وجه"
    BankSmsKind.REVERSAL->"لغو/برگشت تراکنش"
    BankSmsKind.FAILED->"تراکنش ناموفق"
    BankSmsKind.BALANCE->"اعلام موجودی"
    BankSmsKind.NON_FINANCIAL->"اطلاع‌رسانی غیرمالی"
    BankSmsKind.SECURITY_CODE->"رمز/کد امنیتی"
    BankSmsKind.UNKNOWN->"ناشناخته"
}
private fun BankSmsStatus.label():String=when(this) {
    BankSmsStatus.PENDING->"در انتظار بررسی"
    BankSmsStatus.REGISTERED->"ثبت‌شده"
    BankSmsStatus.IGNORED->"نادیده‌گرفته‌شده"
    BankSmsStatus.SUSPICIOUS->"مشکوک"
}
private fun BankSmsConfidence.label():String=when(this) {
    BankSmsConfidence.HIGH->"بالا"
    BankSmsConfidence.MEDIUM->"متوسط"
    BankSmsConfidence.LOW->"پایین"
}
private fun BankSmsUnit.label():String=when(this) {
    BankSmsUnit.TOMAN->"تومان"
    BankSmsUnit.RIAL->"ریال"
    BankSmsUnit.UNKNOWN->"واحد نامشخص"
}
