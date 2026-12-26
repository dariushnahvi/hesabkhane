package ir.hesabkhane.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import ir.hesabkhane.app.data.TransactionReconciliationEngine

@Composable
fun BankSmsAssistantScreen(
    records:List<BankSmsRecord>, banks:List<BankProfile>, bankLinks:List<BankAccountLink>,
    cards:List<BankCard>, balanceHistory:List<BankBalanceHistory>,
    financeAccounts:List<FinanceAccount>, ledgerBalances:Map<String,Long>,
    readPermission:Boolean, receivePermission:Boolean, liveReceiveEnabled:Boolean,
    onScanInbox:()->Unit, onSmartCleanup:()->Unit, onRequestSmsPermissions:()->Unit,
    onAddBank:(String,String,String)->Unit, onAddBankLink:(String,String,String,String)->Unit,
    onAddCard:(String,String,String)->Unit, onEditCard:(BankCard,String,String,String)->Unit,
    onToggleCard:(BankCard)->Unit, onAssignAccount:(BankSmsRecord,String)->Unit,
    onIgnore:(BankSmsRecord)->Unit, onDelete:(BankSmsRecord)->Unit,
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
    val visibleRecords=statusRecords.filter { record ->
        val term = searchQuery.trim()
        val matchesQuery = term.isBlank() || record.bankName.contains(term, ignoreCase=true) ||
            record.sender.contains(term, ignoreCase=true) || record.rawText.contains(term, ignoreCase=true) ||
            record.reference.orEmpty().contains(term, ignoreCase=true) || record.lastFourDigits.orEmpty().contains(term)
        val matchesKind = kindFilter == "ALL" ||
            (kindFilter == "PURCHASE" && record.kind==BankSmsKind.PURCHASE) ||
            (kindFilter == "DEPOSIT" && record.kind in setOf(BankSmsKind.DEPOSIT,BankSmsKind.TRANSFER_IN)) ||
            (kindFilter == "WITHDRAWAL" && record.kind in setOf(BankSmsKind.WITHDRAWAL,BankSmsKind.ATM_WITHDRAWAL)) ||
            (kindFilter == "TRANSFER" && record.kind in setOf(BankSmsKind.TRANSFER_IN,BankSmsKind.TRANSFER_OUT)) ||
            (kindFilter == "FAILED" && record.kind==BankSmsKind.FAILED)
        val amountToman = record.amount?.let { BankSmsParser.toToman(it, record.amountUnit) }
        val minimum = MoneyFormat.normalizeDigits(minAmountText).filter(Char::isDigit).toLongOrNull()
        val maximum = MoneyFormat.normalizeDigits(maxAmountText).filter(Char::isDigit).toLongOrNull()
        val matchesBank = bankFilter == "ALL" || record.bankName == bankFilter
        val matchesMinimum = minimum == null || (amountToman != null && amountToman >= minimum)
        val matchesMaximum = maximum == null || (amountToman != null && amountToman <= maximum)
        matchesQuery && matchesKind && matchesBank && matchesMinimum && matchesMaximum
    }
    val pending=records.count { it.status==BankSmsStatus.PENDING }
    val registered=records.count { it.status==BankSmsStatus.REGISTERED }
    val suspicious=records.count { it.status==BankSmsStatus.SUSPICIOUS }
    val financialDetected=records.count { it.kind !in setOf(BankSmsKind.UNKNOWN,BankSmsKind.NON_FINANCIAL,BankSmsKind.SECURITY_CODE) }
    val needsReview=pending+suspicious
    val hasActiveFilters=searchQuery.isNotBlank() || bankFilter!="ALL" || kindFilter!="ALL" ||
        statusFilter!="ALL" || minAmountText.isNotBlank() || maxAmountText.isNotBlank()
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
                        Text("مرکز پیامک‌های بانکی",fontWeight=FontWeight.Bold,
                            style=MaterialTheme.typography.titleLarge,
                            color=MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("مدیریت و بررسی پیامک‌های مالی در یک نگاه",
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
                            Button(onClick=onScanInbox,enabled=readPermission,modifier=Modifier.fillMaxWidth()) {
                                Text(if(readPermission)"بررسی ۵۰۰ پیامک اخیر صندوق ورودی" else "خواندن صندوق ورودی فعال نیست")
                            }
                            Text("فقط پیامک‌های دارای ساختار بانکی به فهرست دستیار اضافه می‌شوند؛ پیام‌های شخصی، تبلیغاتی و رمزهای یک‌بارمصرف کنار گذاشته می‌شوند.",
                                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
                            OutlinedButton(onClick=onSmartCleanup,modifier=Modifier.fillMaxWidth()) {
                                Text("بازبینی هوشمند پیامک‌های مشکوک قبلی")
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
                                OutlinedButton(onClick={showLinkDialog=true},modifier=Modifier.weight(1f)){Text("اتصال حساب")}
                            }
                            OutlinedButton(onClick={ editingCard=null;showCardDialog=true },modifier=Modifier.fillMaxWidth(),
                                enabled=bankLinks.isNotEmpty()){Text("افزودن کارت به حساب بانکی")}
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
                    searchQuery="";bankFilter="ALL";kindFilter="ALL";statusFilter="ALL";minAmountText="";maxAmountText=""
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
                    modifier=Modifier.weight(1f),singleLine=true,label={Text("از مبلغ")},
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number)
                )
                OutlinedTextField(
                    value=maxAmountText,
                    onValueChange={maxAmountText=MoneyFormat.normalizeDigits(it).filter(Char::isDigit)},
                    modifier=Modifier.weight(1f),singleLine=true,label={Text("تا مبلغ")},
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number)
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "همه انواع","PURCHASE" to "خرید","DEPOSIT" to "واریز",
                    "WITHDRAWAL" to "برداشت","TRANSFER" to "انتقال","FAILED" to "ناموفق"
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
            record=record,links=bankLinks,financeAccounts=financeAccounts,
            onDismiss={selectedRecord=null},
            onAssignAccount={linkId->onAssignAccount(record,linkId);selectedRecord=null},
            onRegister={unit,linkId,atmToWallet,destination->onRegister(record,unit,linkId,atmToWallet,destination);selectedRecord=null},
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
                maxLines=1,overflow=TextOverflow.Ellipsis)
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
private fun BankSmsRecordCard(record:BankSmsRecord,onReview:()->Unit,onIgnore:()->Unit,onDelete:()->Unit) {
    var expanded by rememberSaveable(record.id) { mutableStateOf(false) }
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
                TextButton(onClick=onDelete){Text("حذف",color=MaterialTheme.colorScheme.error,fontSize=10.sp)}
                if(record.status==BankSmsStatus.PENDING||record.status==BankSmsStatus.SUSPICIOUS) {
                    TextButton(onClick=onIgnore){Text("نادیده‌گرفتن",fontSize=10.sp)}
                    Button(onClick=onReview){Text("بررسی و ثبت")}
                }
            }
        }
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
    AlertDialog(onDismissRequest=onDismiss,title={Text("اتصال حساب بانکی")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick={bankMenu=true},modifier=Modifier.fillMaxWidth()){Text(bank?.bankName ?: "انتخاب بانک")}
            DropdownMenu(expanded=bankMenu,onDismissRequest={bankMenu=false}) {
                banks.forEach { DropdownMenuItem(text={Text(it.bankName)},onClick={bankId=it.id;bankMenu=false}) }
            }
            OutlinedButton(onClick={accountMenu=true},modifier=Modifier.fillMaxWidth()){Text(finance?.name ?: "انتخاب حساب دفتر")}
            DropdownMenu(expanded=accountMenu,onDismissRequest={accountMenu=false}) {
                accounts.forEach { DropdownMenuItem(text={Text(it.name)},onClick={financeId=it.id;accountMenu=false}) }
            }
            OutlinedTextField(title,{title=it},label={Text("عنوان حساب بانکی")},singleLine=true)
            OutlinedTextField(masked,{masked=it},label={Text("شماره حساب ماسک‌شده (اختیاری)")},singleLine=true)
            Text("هر حساب دفتر فقط یک بار به یک حساب بانکی واقعی متصل می‌شود؛ کارت‌های دیگر به همین پیوند وصل خواهند شد.",
                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
        }
    },confirmButton={TextButton(onClick={onSave(bankId,financeId,title.ifBlank{finance?.name.orEmpty()},masked)},
        enabled=bankId.isNotBlank()&&financeId.isNotBlank()&&title.isNotBlank()&&existing.none{it.financeAccountId==financeId}){Text("اتصال")}},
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
private fun BankSmsReviewDialog(
    record:BankSmsRecord,links:List<BankAccountLink>,financeAccounts:List<FinanceAccount>,
    onDismiss:()->Unit,onAssignAccount:(String)->Unit,
    onRegister:(BankSmsUnit,String,Boolean,String?)->Unit,
    onUpdateBalance:(BankSmsUnit,String)->Unit,onIgnore:()->Unit
) {
    var unit by rememberSaveable(record.id) { mutableStateOf(record.amountUnit) }
    var linkId by rememberSaveable(record.id) { mutableStateOf(record.matchedBankAccountId ?: links.firstOrNull{it.bankId==record.bankId}?.id.orEmpty()) }
    var linkMenu by remember { mutableStateOf(false) }
    var atmToWallet by rememberSaveable(record.id) { mutableStateOf(financeAccounts.any{it.type=="cash"||it.type=="wallet"}) }
    var externalTransfer by rememberSaveable(record.id) { mutableStateOf(false) }
    var destinationId by rememberSaveable(record.id) { mutableStateOf(financeAccounts.firstOrNull{it.type=="cash"||it.type=="wallet"}?.id.orEmpty()) }
    var destinationMenu by remember { mutableStateOf(false) }
    val selectedLink=links.firstOrNull{it.id==linkId}
    val amountInToman=record.amount?.let{ir.hesabkhane.app.data.BankSmsParser.toToman(it,unit)}
    val wallets=financeAccounts.filter{it.type=="cash"||it.type=="wallet"}
    val blocked=record.kind in setOf(BankSmsKind.FAILED,BankSmsKind.UNKNOWN,BankSmsKind.NON_FINANCIAL,BankSmsKind.SECURITY_CODE)
    val needsExternalConfirmation=record.kind in setOf(BankSmsKind.TRANSFER_OUT,BankSmsKind.TRANSFER_IN)
    val canRegister=record.status!=BankSmsStatus.REGISTERED && !blocked &&
        amountInToman!=null && amountInToman>0L && selectedLink!=null &&
        (!needsExternalConfirmation||externalTransfer)
    AlertDialog(onDismissRequest=onDismiss,title={Text("بررسی پیامک بانکی")},text={
        Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
            Text(record.bankName + " · " + record.kind.label(),fontWeight=FontWeight.Bold)
            Text(record.rawText.ifBlank{record.note},fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Text("سطح اطمینان: " + record.confidence.label(),fontSize=10.sp,
                color=if(record.confidence==BankSmsConfidence.HIGH)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary)
            val hasBalance=record.reportedBalance!=null||record.availableBalance!=null||record.blockedBalance!=null
            if(record.amount!=null) {
                Text("مبلغ استخراج‌شده: " + MoneyFormat.formatTomanWithWords(amountInToman ?: record.amount),fontWeight=FontWeight.Bold)
            }
            if(record.amount!=null||hasBalance) {
                Text("واحد پول را تأیید کن:",fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(selected=unit==BankSmsUnit.TOMAN,onClick={unit=BankSmsUnit.TOMAN});Text("تومان")
                    RadioButton(selected=unit==BankSmsUnit.RIAL,onClick={unit=BankSmsUnit.RIAL});Text("ریال")
                }
                if(record.amount!=null&&amountInToman==null) Text("برای تبدیل ریال به تومان، مبلغ باید مضرب ۱۰ باشد.",color=MaterialTheme.colorScheme.error,fontSize=10.sp)
            }
            if(hasBalance) {
                Text("موجودی بانک از مبلغ تراکنش جداست.",fontWeight=FontWeight.SemiBold,fontSize=11.sp)
                record.reportedBalance?.let{Text("موجودی: " + MoneyFormat.formatTomanWithWords(ir.hesabkhane.app.data.BankSmsParser.toToman(it,unit)?:it),fontSize=10.sp)}
                record.availableBalance?.let{Text("قابل برداشت: " + MoneyFormat.formatTomanWithWords(ir.hesabkhane.app.data.BankSmsParser.toToman(it,unit)?:it),fontSize=10.sp)}
                record.blockedBalance?.let{Text("مسدود: " + MoneyFormat.formatTomanWithWords(ir.hesabkhane.app.data.BankSmsParser.toToman(it,unit)?:it),fontSize=10.sp)}
            }
            OutlinedButton(onClick={linkMenu=true},modifier=Modifier.fillMaxWidth()){Text(selectedLink?.accountTitle ?: "انتخاب حساب بانکی")}
            DropdownMenu(expanded=linkMenu,onDismissRequest={linkMenu=false}) {
                links.forEach { DropdownMenuItem(text={Text(it.accountTitle)},onClick={linkId=it.id;linkMenu=false}) }
            }
            if(needsExternalConfirmation) {
                Text("این انتقال به حساب شخص دیگری انجام شده/از او دریافت شده است؟",fontSize=11.sp,fontWeight=FontWeight.SemiBold)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(selected=externalTransfer,onClick={externalTransfer=true})
                    Text("بله، انتقال بیرونی است")
                    RadioButton(selected=!externalTransfer,onClick={externalTransfer=false})
                    Text("خیر / هنوز مطمئن نیستم")
                }
                if(!externalTransfer) Text("برای انتقال بین حساب‌های خودت، دو پیامک مبدأ و مقصد را به دو حساب متصل کن؛ پیشنهاد انتقال داخلی در صفحه ظاهر می‌شود.",
                    color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
            }
            if(record.kind==BankSmsKind.ATM_WITHDRAWAL) {
                Text("برداشت خودپرداز را چگونه ثبت می‌کنی؟",fontSize=10.sp)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(selected=!atmToWallet,onClick={atmToWallet=false});Text("هزینهٔ نقدی")
                    RadioButton(selected=atmToWallet,onClick={atmToWallet=true});Text("انتقال به کیف پول")
                }
                if(atmToWallet) {
                    OutlinedButton(onClick={destinationMenu=true},modifier=Modifier.fillMaxWidth()){
                        Text(wallets.firstOrNull{it.id==destinationId}?.name ?: "انتخاب کیف پول")
                    }
                    DropdownMenu(expanded=destinationMenu,onDismissRequest={destinationMenu=false}) {
                        wallets.forEach { DropdownMenuItem(text={Text(it.name)},onClick={destinationId=it.id;destinationMenu=false}) }
                    }
                }
            }
            if(record.note.isNotBlank()) Text(record.note,color=MaterialTheme.colorScheme.tertiary,fontSize=10.sp)
            if(record.transactionAt==null) Text("تاریخ واقعی تراکنش در متن نبود؛ زمان دریافت پیامک برای ثبت استفاده می‌شود.",
                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
        }
    },confirmButton={
        Column(horizontalAlignment=Alignment.End) {
            if(selectedLink!=null && record.status!=BankSmsStatus.REGISTERED) {
                TextButton(onClick={onAssignAccount(linkId)}){Text("فقط اتصال به این حساب")}
            }
            if(record.reportedBalance!=null||record.availableBalance!=null||record.blockedBalance!=null) {
                TextButton(onClick={if(selectedLink!=null)onUpdateBalance(unit,linkId)},enabled=selectedLink!=null){Text("فقط به‌روزرسانی موجودی بانک")}
            }
            TextButton(onClick={onRegister(unit,linkId,atmToWallet,destinationId)},
                enabled=canRegister&&(!atmToWallet||destinationId.isNotBlank())){Text("تأیید و ثبت در دفتر")}
        }
    },dismissButton={
        Row {
            TextButton(onClick=onIgnore){Text("نادیده‌گرفتن")}
            TextButton(onClick=onDismiss){Text("بستن")}
        }
    })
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
