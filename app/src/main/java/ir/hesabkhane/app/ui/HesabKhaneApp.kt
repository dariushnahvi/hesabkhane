package ir.hesabkhane.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import android.app.Activity
import android.content.Context

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.hesabkhane.app.data.AccountTransfer
import ir.hesabkhane.app.data.BankProfile
import ir.hesabkhane.app.data.BankAccountLink
import ir.hesabkhane.app.data.BankCard
import ir.hesabkhane.app.data.BankSmsRecord
import ir.hesabkhane.app.data.BankSmsSettings
import ir.hesabkhane.app.data.BankSmsKind
import ir.hesabkhane.app.data.BankSmsStatus
import ir.hesabkhane.app.data.BankSmsUnit
import ir.hesabkhane.app.data.BankSmsUnitSource
import ir.hesabkhane.app.data.BankSmsDirection
import ir.hesabkhane.app.data.BankSmsTransferPair
import ir.hesabkhane.app.data.BankSmsProcessor
import ir.hesabkhane.app.data.SmsInboxRepository
import ir.hesabkhane.app.data.BankPatternRegistry
import ir.hesabkhane.app.data.BankSmsParser
import ir.hesabkhane.app.data.TransactionReconciliationEngine
import ir.hesabkhane.app.data.CategoryBudget
import ir.hesabkhane.app.data.BillReminder
import ir.hesabkhane.app.data.RecurringTransaction
import ir.hesabkhane.app.data.UserSettings
import ir.hesabkhane.app.data.MoneyFormat
import ir.hesabkhane.app.data.DateDisplay
import ir.hesabkhane.app.data.PinSecurity
import ir.hesabkhane.app.data.FingerprintAuthenticator
import ir.hesabkhane.app.data.BackupPreview
import ir.hesabkhane.app.data.AssetItem
import ir.hesabkhane.app.data.BackupCrypto
import ir.hesabkhane.app.data.FinanceAccount
import ir.hesabkhane.app.data.FinanceEntry
import ir.hesabkhane.app.data.InstallmentPlan
import ir.hesabkhane.app.data.LocalFinanceStore
import ir.hesabkhane.app.data.MarketRate
import ir.hesabkhane.app.data.MarketRatesRepository
import ir.hesabkhane.app.data.SavingGoal
import ir.hesabkhane.app.reminders.InstallmentReminder
import ir.hesabkhane.app.reminders.BillReminderScheduler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.UUID

private enum class Screen(val title: String, val mark: String) {
    HOME("خانه", "⌂"),
    TRANSACTIONS("تراکنش‌ها", "⇄"),
    ACCOUNTS("حساب‌ها", "▤"),
    MORE("بیشتر", "⋯"),
    SAVINGS("پس‌انداز", "◎"),
    REPORTS("گزارش‌ها", "▥"),
    INSTALLMENTS("اقساط", "▣"),
    ASSETS("دارایی‌ها", "◇"),
    MARKET("نرخ بازار", "↗"),
    BUDGETS("بودجه‌بندی", "▤"),
    CASHFLOW("جریان نقدی", "⌁"),
    RECURRING("تکرارشونده", "↻"),
    BILLS("قبض‌ها", "▣"),
    CATEGORIES("دسته‌بندی‌ها", "☷"),
    SETTINGS("تنظیمات", "⚙"),
    BANK_SMS("پیامک‌ها", "✉"),
    CAPITAL("سرمایه", "◈"),
    INSIGHTS("تحلیل هوشمند", "✦"),
    BACKUP("پشتیبان‌گیری", "↻")
}

@Composable
fun HesabKhaneApp(
    sharedSmsSender: String? = null,
    sharedSmsText: String? = null,
    onSharedSmsConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    val entries = remember { mutableStateListOf<FinanceEntry>().apply { addAll(LocalFinanceStore.loadEntries(context)) } }
    val goals = remember { mutableStateListOf<SavingGoal>().apply { addAll(LocalFinanceStore.loadGoals(context)) } }
    val accounts = remember { mutableStateListOf<FinanceAccount>().apply { addAll(LocalFinanceStore.loadAccounts(context)) } }
    val transfers = remember { mutableStateListOf<AccountTransfer>().apply { addAll(LocalFinanceStore.loadTransfers(context)) } }
    val installments = remember { mutableStateListOf<InstallmentPlan>().apply { addAll(LocalFinanceStore.loadInstallments(context)) } }
    val assets = remember { mutableStateListOf<AssetItem>().apply { addAll(LocalFinanceStore.loadAssets(context)) } }
    val budgets = remember { mutableStateListOf<CategoryBudget>().apply { addAll(LocalFinanceStore.loadBudgets(context)) } }
    val recurringRules = remember { mutableStateListOf<RecurringTransaction>().apply { addAll(LocalFinanceStore.loadRecurringTransactions(context)) } }
    val bills = remember { mutableStateListOf<BillReminder>().apply { addAll(LocalFinanceStore.loadBillReminders(context)) } }
    val customCategories = remember { mutableStateListOf<String>().apply { addAll(LocalFinanceStore.loadCustomCategories(context)) } }
    val bankProfiles = remember { mutableStateListOf<BankProfile>().apply { addAll(LocalFinanceStore.loadBankProfiles(context)) } }
    val bankAccountLinks = remember { mutableStateListOf<BankAccountLink>().apply { addAll(LocalFinanceStore.loadBankAccountLinks(context)) } }
    val bankCards = remember { mutableStateListOf<BankCard>().apply { addAll(LocalFinanceStore.loadBankCards(context)) } }
    val bankSmsRecords = remember { mutableStateListOf<BankSmsRecord>().apply { addAll(LocalFinanceStore.loadBankSmsRecords(context)) } }
    val bankBalanceHistory = remember { mutableStateListOf<ir.hesabkhane.app.data.BankBalanceHistory>().apply { addAll(LocalFinanceStore.loadBankBalanceHistory(context)) } }
    var bankSmsSettings by remember { mutableStateOf(LocalFinanceStore.loadBankSmsSettings(context)) }
    var userSettings by remember { mutableStateOf(LocalFinanceStore.loadUserSettings(context)) }
    val marketRates = remember { mutableStateListOf<MarketRate>() }
    MoneyFormat.configure(userSettings.currencyUnit, userSettings.hideAmounts)
    DateDisplay.usePersianCalendar = userSettings.usePersianCalendar

    var currentScreen by rememberSaveable { mutableStateOf(Screen.HOME.name) }
    var editingEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingAccountId by rememberSaveable { mutableStateOf<String?>(null) }
    var showEntryDialog by rememberSaveable { mutableStateOf(false) }
    var showAccountDialog by rememberSaveable { mutableStateOf(false) }
    var showTransferDialog by rememberSaveable { mutableStateOf(false) }
    var showGoalDialog by rememberSaveable { mutableStateOf(false) }
    var editingGoalId by rememberSaveable { mutableStateOf<String?>(null) }
    var contributionGoalId by rememberSaveable { mutableStateOf<String?>(null) }
    var withdrawalGoalId by rememberSaveable { mutableStateOf<String?>(null) }
    var showInstallmentDialog by rememberSaveable { mutableStateOf(false) }
    var editingInstallmentId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAssetDialog by rememberSaveable { mutableStateOf(false) }
    var editingAssetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showRecurringDialog by rememberSaveable { mutableStateOf(false) }
    var editingRecurringId by rememberSaveable { mutableStateOf<String?>(null) }
    var showBillDialog by rememberSaveable { mutableStateOf(false) }
    var editingBillId by rememberSaveable { mutableStateOf<String?>(null) }
    var showPinSetupDialog by rememberSaveable { mutableStateOf(false) }
    var showPinRemoveDialog by rememberSaveable { mutableStateOf(false) }
    var showSmsPermissionDisclosure by rememberSaveable { mutableStateOf(false) }
    var smsInboxScanInProgress by remember { mutableStateOf(false) }
    var pendingBankAdjustment by remember { mutableStateOf<Pair<BankAccountLink,Long>?>(null) }
    var pinConfigured by remember { mutableStateOf(PinSecurity.isConfigured(context)) }
    var biometricEnabled by remember {
        mutableStateOf(
            PinSecurity.isBiometricEnabled(context) ||
                (PinSecurity.isConfigured(context) && FingerprintAuthenticator.isAvailable(context) &&
                    !PinSecurity.hasBiometricPreference(context))
        )
    }
    var biometricPromptAttempted by rememberSaveable { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(PinSecurity.isConfigured(context)) }
    var hasEntered by rememberSaveable { mutableStateOf(false) }
    var pinError by rememberSaveable { mutableStateOf<String?>(null) }
    var pinSetupError by rememberSaveable { mutableStateOf<String?>(null) }
    var pinRemoveError by rememberSaveable { mutableStateOf<String?>(null) }
    var showBudgetDialog by rememberSaveable { mutableStateOf(false) }
    var editingBudgetId by rememberSaveable { mutableStateOf<String?>(null) }
    var csvExportType by rememberSaveable { mutableStateOf("entries") }
    var pendingBackupJson by remember { mutableStateOf<String?>(null) }
    var pendingBackupPreview by remember { mutableStateOf<BackupPreview?>(null) }
    var showRestoreConfirmation by rememberSaveable { mutableStateOf(false) }
    var showBackupPasswordDialog by rememberSaveable { mutableStateOf(false) }
    var backupAction by rememberSaveable { mutableStateOf("export") }
    var backupPassword by remember { mutableStateOf("") }
    var lastBackupAt by rememberSaveable {
        mutableStateOf(
            context.getSharedPreferences("hesabkhane_local", Context.MODE_PRIVATE)
                .getLong("backup_last_export_at", 0L).takeIf { it > 0L }
        )
    }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var marketLoading by remember { mutableStateOf(false) }
    var marketError by remember { mutableStateOf<String?>(null) }
    var remindersEnabled by rememberSaveable {
        mutableStateOf(
            context.getSharedPreferences("hesabkhane_local", android.content.Context.MODE_PRIVATE)
                .getBoolean("remindersEnabled", false)
        )
    }

    val income = entries.filter { it.isIncome }.sumOf { it.amount }
    val expense = entries.filterNot { it.isIncome }.sumOf { it.amount }
    val accountsById = accounts.associateBy { it.id }
    val accountBalances = accounts.associate { account ->
        account.id to calculateAccountBalance(account, entries, transfers)
    }
    val savingsWithdrawableAmounts = goals.associate { goal ->
        goal.id to minOf(goal.savedAmount, calculateSavingsAccountBalance(goal.id, transfers))
    }
    // Include opening balances and transfers in the headline total.
    val balance = accountBalances.values.sum()
    val pendingSmsReviewCount = bankSmsRecords.count {
        it.status == BankSmsStatus.PENDING || it.status == BankSmsStatus.SUSPICIOUS
    }

    fun reloadAllData() {
        entries.clear()
        entries.addAll(LocalFinanceStore.loadEntries(context))
        goals.clear()
        goals.addAll(LocalFinanceStore.loadGoals(context))
        accounts.clear()
        accounts.addAll(LocalFinanceStore.loadAccounts(context))
        transfers.clear()
        transfers.addAll(LocalFinanceStore.loadTransfers(context))
        installments.clear()
        installments.addAll(LocalFinanceStore.loadInstallments(context))
        assets.clear()
        assets.addAll(LocalFinanceStore.loadAssets(context))
        budgets.clear()
        budgets.addAll(LocalFinanceStore.loadBudgets(context))
        recurringRules.clear()
        recurringRules.addAll(LocalFinanceStore.loadRecurringTransactions(context))
        bills.clear()
        bills.addAll(LocalFinanceStore.loadBillReminders(context))
        customCategories.clear()
        customCategories.addAll(LocalFinanceStore.loadCustomCategories(context))
        bankProfiles.clear()
        bankProfiles.addAll(LocalFinanceStore.loadBankProfiles(context))
        bankAccountLinks.clear()
        bankAccountLinks.addAll(LocalFinanceStore.loadBankAccountLinks(context))
        bankCards.clear()
        bankCards.addAll(LocalFinanceStore.loadBankCards(context))
        bankSmsRecords.clear()
        bankSmsRecords.addAll(LocalFinanceStore.loadBankSmsRecords(context))
        bankBalanceHistory.clear()
        bankBalanceHistory.addAll(LocalFinanceStore.loadBankBalanceHistory(context))
        bankSmsSettings = LocalFinanceStore.loadBankSmsSettings(context)
        userSettings = LocalFinanceStore.loadUserSettings(context)
        MoneyFormat.configure(userSettings.currencyUnit,userSettings.hideAmounts)
        DateDisplay.usePersianCalendar = userSettings.usePersianCalendar
        pinConfigured = PinSecurity.isConfigured(context)
    }

    fun saveEntry(entry: FinanceEntry) {
        val previous = entries.firstOrNull { it.id == entry.id }
        val nextEntries = entries.toMutableList()
        val entryIndex = nextEntries.indexOfFirst { it.id == entry.id }
        if (entryIndex >= 0) nextEntries[entryIndex] = entry else nextEntries.add(0, entry)

        val linkedPlanId = previous?.installmentPlanId
        val nextInstallments = installments.toMutableList()
        if (linkedPlanId != null) {
            val linkedPrevious = previous ?: run {
                message = "تراکنش پرداخت قسط پیدا نشد."
                return
            }
            if (entry.isIncome || entry.installmentPlanId != linkedPlanId) {
                message = "تراکنش پرداخت قسط باید به‌صورت هزینه باقی بماند."
                return
            }
            val planIndex = nextInstallments.indexOfFirst { it.id == linkedPlanId }
            if (planIndex < 0) {
                message = "برنامهٔ قسط مربوط به این تراکنش پیدا نشد."
                return
            }
            val plan = nextInstallments[planIndex]
            val adjustedPaidAmount = plan.paidAmount - linkedPrevious.amount + entry.amount
            if (adjustedPaidAmount !in 0L..plan.totalAmount) {
                message = "مبلغ پرداخت‌های ثبت‌شده نمی‌تواند از مبلغ کل قسط بیشتر شود."
                return
            }
            val targetAccount = accounts.firstOrNull { it.id == entry.accountId }
            if (targetAccount == null) {
                message = "حساب انتخاب‌شده معتبر نیست."
                return
            }
            val currentAvailable = calculateAccountBalance(targetAccount, entries, transfers)
            val availableWithOldPayment = if (linkedPrevious.accountId == entry.accountId) currentAvailable + linkedPrevious.amount else currentAvailable
            if (entry.amount > availableWithOldPayment) {
                message = "موجودی حساب برای اصلاح این پرداخت کافی نیست."
                return
            }
            nextInstallments[planIndex] = plan.copy(paidAmount = adjustedPaidAmount)
        }

        try {
            if (linkedPlanId != null) {
                LocalFinanceStore.saveEntriesAndInstallments(context, nextEntries, nextInstallments)
            } else {
                LocalFinanceStore.saveEntries(context, nextEntries)
            }
        } catch (_: Exception) {
            message = "ذخیرهٔ تراکنش کامل نشد؛ اطلاعات قبلی دست‌نخورده باقی ماند."
            return
        }
        entries.clear()
        entries.addAll(nextEntries)
        if (linkedPlanId != null) {
            installments.clear()
            installments.addAll(nextInstallments)
        }
        editingEntryId = null
        showEntryDialog = false
        message = "تراکنش ذخیره شد."
    }

    fun deleteEntry(entry: FinanceEntry) {
        val nextEntries = entries.filterNot { it.id == entry.id }
        val nextInstallments = installments.toMutableList()
        var changedPlan: InstallmentPlan? = null
        if (entry.installmentPlanId != null) {
            val planIndex = nextInstallments.indexOfFirst { it.id == entry.installmentPlanId }
            if (planIndex >= 0) {
                val plan = nextInstallments[planIndex]
                changedPlan = plan.copy(
                    paidPeriods = (plan.paidPeriods - 1).coerceAtLeast(0),
                    paidAmount = (plan.paidAmount - entry.amount).coerceAtLeast(0L),
                    nextDueAt = Calendar.getInstance().apply {
                        timeInMillis = plan.nextDueAt
                        add(Calendar.MONTH, -1)
                    }.timeInMillis
                )
                nextInstallments[planIndex] = changedPlan!!
            }
        }
        try {
            if (changedPlan != null) {
                LocalFinanceStore.saveEntriesAndInstallments(context, nextEntries, nextInstallments)
            } else {
                LocalFinanceStore.saveEntries(context, nextEntries)
            }
        } catch (_: Exception) {
            message = "حذف تراکنش ذخیره نشد؛ اطلاعات قبلی حفظ شد."
            return
        }
        entries.clear()
        entries.addAll(nextEntries)
        if (changedPlan != null) {
            installments.clear()
            installments.addAll(nextInstallments)
            InstallmentReminder.cancel(context, changedPlan!!.id)
            if (remindersEnabled && changedPlan!!.paidPeriods < changedPlan!!.totalPeriods) {
                InstallmentReminder.schedule(context, changedPlan!!)
            }
        }
        message = "تراکنش حذف شد."
    }

    fun saveAccount(name: String, type: String, openingBalance: Long) {
        val editingId = editingAccountId
        val index = editingId?.let { id -> accounts.indexOfFirst { it.id == id } } ?: -1
        if (editingId != null) {
            if (index < 0) {
                message = "حساب موردنظر پیدا نشد؛ تغییرات ذخیره نشد."
                editingAccountId = null
                showAccountDialog = false
                return
            }
            accounts[index] = accounts[index].copy(
                name = name,
                type = type,
                openingBalance = openingBalance
            )
            message = "مشخصات حساب به‌روزرسانی شد."
        } else {
            accounts.add(FinanceAccount(UUID.randomUUID().toString(), name, type, openingBalance))
            message = "حساب جدید اضافه شد."
        }
        LocalFinanceStore.saveAccounts(context, accounts)
        editingAccountId = null
        showAccountDialog = false
    }

    fun addTransfer(fromId: String, toId: String, amount: Long, note: String) {
        val from = accounts.firstOrNull { it.id == fromId }
        if (from == null || fromId == toId) {
            message = "حساب مبدأ و مقصد معتبر نیستند."
            return
        }
        val available = calculateAccountBalance(from, entries, transfers)
        if (amount > available) {
            message = "موجودی حساب مبدأ برای این انتقال کافی نیست."
            return
        }
        transfers.add(
            0,
            AccountTransfer(UUID.randomUUID().toString(), fromId, toId, amount, note, System.currentTimeMillis())
        )
        LocalFinanceStore.saveTransfers(context, transfers)
        showTransferDialog = false
        message = "انتقال وجه ثبت شد."
    }

    fun saveGoal(initial:SavingGoal?,title:String,targetAmount:Long) {
        if(initial!=null) {
            val index=goals.indexOfFirst{it.id==initial.id}
            if(index<0) { message="هدف پس‌انداز پیدا نشد."; return }
            if(targetAmount<goals[index].savedAmount) { message="مبلغ هدف نمی‌تواند از پس‌انداز فعلی کمتر باشد."; return }
            goals[index]=goals[index].copy(title=title,targetAmount=targetAmount)
            message="هدف پس‌انداز ویرایش شد."
        } else {
            goals.add(0,SavingGoal(UUID.randomUUID().toString(),title,targetAmount,0L,accounts.firstOrNull()?.id?:"cash-default"))
            message="هدف پس‌انداز ساخته شد."
        }
        LocalFinanceStore.saveGoals(context,goals)
        editingGoalId=null
        showGoalDialog=false
    }

    fun contributeToGoal(goalId: String, amount: Long, sourceAccountId: String) {
        val index = goals.indexOfFirst { it.id == goalId }
        if (index < 0) return
        val goal = goals[index]
        val remaining = (goal.targetAmount - goal.savedAmount).coerceAtLeast(0L)
        val source = accounts.firstOrNull { it.id == sourceAccountId }
        if (source == null || amount <= 0L || amount > remaining) {
            message = "مبلغ یا حساب انتخاب‌شده برای پس‌انداز معتبر نیست."
            return
        }
        val available = calculateAccountBalance(source, entries, transfers)
        if (amount > available) {
            message = "موجودی حساب «${source.name}» برای این پس‌انداز کافی نیست."
            return
        }
        val nextTransfers = listOf(AccountTransfer(
            UUID.randomUUID().toString(),
            sourceAccountId,
            savingsAccountId(goalId),
            amount,
            "واریز به هدف پس‌انداز: ${goal.title}",
            System.currentTimeMillis()
        )) + transfers
        val nextGoals = goals.toMutableList().apply {
            this[index] = goal.copy(savedAmount = goal.savedAmount + amount, accountId = sourceAccountId)
        }
        try {
            LocalFinanceStore.saveGoalsAndTransfers(context, nextGoals, nextTransfers)
        } catch (_: Exception) {
            message = "واریز به هدف پس‌انداز ذخیره نشد؛ ماندهٔ حساب‌ها تغییر نکرد."
            return
        }
        transfers.clear()
        transfers.addAll(nextTransfers)
        goals.clear()
        goals.addAll(nextGoals)
        contributionGoalId = null
        message = "مبلغ از حساب انتخاب‌شده به پس‌انداز منتقل شد."
    }

    fun withdrawFromGoal(goalId: String, amount: Long, destinationAccountId: String) {
        val index = goals.indexOfFirst { it.id == goalId }
        if (index < 0) return
        val goal = goals[index]
        val destination = accounts.firstOrNull { it.id == destinationAccountId }
        val available = minOf(goal.savedAmount, calculateSavingsAccountBalance(goalId, transfers))
        if (destination == null || amount <= 0L || amount > available) {
            message = "مبلغ برداشت یا حساب مقصد معتبر نیست."
            return
        }
        val nextTransfers = listOf(AccountTransfer(
            UUID.randomUUID().toString(),
            savingsAccountId(goalId),
            destinationAccountId,
            amount,
            "برداشت از هدف پس‌انداز: ${goal.title}",
            System.currentTimeMillis()
        )) + transfers
        val nextGoals = goals.toMutableList().apply {
            this[index] = goal.copy(savedAmount = (goal.savedAmount - amount).coerceAtLeast(0L))
        }
        try {
            LocalFinanceStore.saveGoalsAndTransfers(context, nextGoals, nextTransfers)
        } catch (_: Exception) {
            message = "برداشت از پس‌انداز ذخیره نشد؛ ماندهٔ هدف و حساب مقصد تغییر نکرد."
            return
        }
        transfers.clear()
        transfers.addAll(nextTransfers)
        goals.clear()
        goals.addAll(nextGoals)
        withdrawalGoalId = null
        message = "برداشت از پس‌انداز به حساب مقصد منتقل شد."
    }

    fun deleteGoalAndReturnFunds(goal: SavingGoal) {
        val virtualAccountId = savingsAccountId(goal.id)
        val remainingBySource = remainingSavingsBySource(goal.id, transfers)
        val refunds = remainingBySource.mapNotNull { (sourceAccountId, amount) ->
            if (amount <= 0L) null else AccountTransfer(
                UUID.randomUUID().toString(),
                virtualAccountId,
                sourceAccountId,
                amount,
                "بازگشت ماندهٔ پس‌انداز هدف: ${goal.title}",
                System.currentTimeMillis()
            )
        }
        val nextTransfers = refunds + transfers
        val nextGoals = goals.filterNot { it.id == goal.id }
        try {
            LocalFinanceStore.saveGoalsAndTransfers(context, nextGoals, nextTransfers)
        } catch (_: Exception) {
            message = "حذف هدف و بازگرداندن مانده ذخیره نشد؛ اطلاعات قبلی حفظ شد."
            return
        }
        transfers.clear()
        transfers.addAll(nextTransfers)
        goals.clear()
        goals.addAll(nextGoals)
        message = if (refunds.isEmpty()) "هدف پس‌انداز حذف شد؛ موجودی واقعی برای بازگشت نداشت."
            else "هدف حذف شد و فقط ماندهٔ برداشت‌نشده به حساب‌های مبدأ برگشت."
    }

    fun saveInstallment(
        initial: InstallmentPlan?,
        title: String,
        totalAmount: Long,
        periods: Int,
        note: String,
        accountId: String,
        nextDueAt: Long
    ) {
        if (initial != null) {
            val index = installments.indexOfFirst { it.id == initial.id }
            if (index < 0) {
                message = "برنامهٔ قسط برای ویرایش پیدا نشد."
                editingInstallmentId = null
                showInstallmentDialog = false
                return
            }
            if (totalAmount < initial.paidAmount || periods < initial.paidPeriods) {
                message = "مبلغ کل و تعداد اقساط نمی‌توانند از مقادیر پرداخت‌شده کمتر باشند."
                return
            }
            val perPayment = totalAmount / periods + if (totalAmount % periods == 0L) 0L else 1L
            val updated = initial.copy(
                title = title,
                totalAmount = totalAmount,
                installmentAmount = perPayment,
                totalPeriods = periods,
                nextDueAt = nextDueAt,
                note = note,
                accountId = accountId
            )
            installments[index] = updated
            InstallmentReminder.cancel(context, initial.id)
            if (remindersEnabled && updated.paidPeriods < updated.totalPeriods) {
                InstallmentReminder.schedule(context, updated)
            }
            message = "برنامهٔ قسط به‌روزرسانی شد."
        } else {
            val perPayment = totalAmount / periods + if (totalAmount % periods == 0L) 0L else 1L
            val plan = InstallmentPlan(
                id = UUID.randomUUID().toString(),
                title = title,
                totalAmount = totalAmount,
                installmentAmount = perPayment,
                totalPeriods = periods,
                paidPeriods = 0,
                nextDueAt = nextDueAt,
                note = note,
                accountId = accountId,
                paidAmount = 0L
            )
            installments.add(0, plan)
            if (remindersEnabled) InstallmentReminder.schedule(context, plan)
            message = "برنامهٔ اقساط ثبت شد."
        }
        LocalFinanceStore.saveInstallments(context, installments)
        editingInstallmentId = null
        showInstallmentDialog = false
    }

    fun markInstallmentPaid(plan: InstallmentPlan) {
        val index = installments.indexOfFirst { it.id == plan.id }
        if (index < 0) return
        val currentPlan = installments[index]
        if (currentPlan.paidPeriods != plan.paidPeriods ||
            currentPlan.paidAmount != plan.paidAmount ||
            currentPlan.nextDueAt != plan.nextDueAt ||
            currentPlan.paidPeriods >= currentPlan.totalPeriods) {
            message = "وضعیت این قسط قبلاً تغییر کرده است؛ فهرست را دوباره بررسی کن."
            return
        }
        val planToPay = currentPlan
        val paymentAmount = (planToPay.totalAmount - planToPay.paidAmount)
            .coerceAtLeast(0L)
            .coerceAtMost(planToPay.installmentAmount)
        val paymentAccount = accounts.firstOrNull { it.id == planToPay.accountId }
        if (paymentAmount <= 0L || paymentAccount == null) {
            message = "اطلاعات مبلغ یا حساب پرداخت این قسط معتبر نیست."
            return
        }
        val availableBalance = calculateAccountBalance(paymentAccount, entries, transfers)
        if (paymentAmount > availableBalance) {
            message = "موجودی حساب «${paymentAccount.name}» برای پرداخت این قسط کافی نیست."
            return
        }
        val paymentEntry = FinanceEntry(
            id = UUID.randomUUID().toString(),
            title = "پرداخت قسط: ${planToPay.title}",
            amount = paymentAmount,
            isIncome = false,
            category = "قسط و بدهی",
            createdAt = System.currentTimeMillis(),
            accountId = paymentAccount.id,
            installmentPlanId = planToPay.id
        )
        val nextEntries = listOf(paymentEntry) + entries
        val updated = planToPay.copy(
            paidPeriods = (planToPay.paidPeriods + 1).coerceAtMost(planToPay.totalPeriods),
            paidAmount = planToPay.paidAmount + paymentAmount,
            nextDueAt = Calendar.getInstance().apply {
                timeInMillis = planToPay.nextDueAt
                add(Calendar.MONTH, 1)
            }.timeInMillis
        )
        val nextInstallments = installments.toMutableList().apply { this[index] = updated }
        try {
            LocalFinanceStore.saveEntriesAndInstallments(context, nextEntries, nextInstallments)
        } catch (_: Exception) {
            message = "پرداخت قسط ذخیره نشد؛ موجودی و وضعیت قسط تغییر نکرد."
            return
        }
        entries.clear()
        entries.addAll(nextEntries)
        installments.clear()
        installments.addAll(nextInstallments)
        InstallmentReminder.cancel(context, planToPay.id)
        if (remindersEnabled && updated.paidPeriods < updated.totalPeriods) {
            InstallmentReminder.schedule(context, updated)
        }
        message = if (updated.paidPeriods >= updated.totalPeriods) "قسط آخر ثبت شد؛ بدهی تسویه شد." else "پرداخت قسط ثبت شد."
    }

    fun saveAsset(initial:AssetItem?,title:String,kind:String,quantity:String,value:Long,note:String) {
        if(initial!=null) {
            val index=assets.indexOfFirst{it.id==initial.id}
            if(index<0) { message="دارایی پیدا نشد."; return }
            assets[index]=assets[index].copy(title=title,kind=kind,quantity=quantity,estimatedValue=value,note=note)
            message="دارایی ویرایش شد."
        } else {
            assets.add(0,AssetItem(UUID.randomUUID().toString(),title,kind,quantity,value,note))
            message="دارایی ثبت شد."
        }
        LocalFinanceStore.saveAssets(context,assets)
        editingAssetId=null
        showAssetDialog=false
    }

    fun saveBudget(category:String,limit:Long) {
        if(budgets.any{it.category.equals(category,true)&&it.id!=editingBudgetId}) {
            message="برای این دسته‌بندی بودجه ثبت شده است."
            return
        }
        val index=budgets.indexOfFirst{it.id==editingBudgetId}
        if(index>=0) budgets[index]=budgets[index].copy(category=category,monthlyLimit=limit)
        else budgets.add(0,CategoryBudget(UUID.randomUUID().toString(),category,limit))
        LocalFinanceStore.saveBudgets(context,budgets)
        editingBudgetId=null
        showBudgetDialog=false
        message="بودجهٔ ماهانه ذخیره شد."
    }

    fun saveRecurring(initial:RecurringTransaction?,title:String,amount:Long,isIncome:Boolean,
        category:String,accountId:String,intervalDays:Int,nextDueAt:Long) {
        if(accounts.none{it.id==accountId}) { message="حساب انتخاب‌شده وجود ندارد."; return }
        val value=if(initial==null) RecurringTransaction(UUID.randomUUID().toString(),title,amount,isIncome,
            category,accountId,intervalDays,nextDueAt,true)
        else initial.copy(title=title,amount=amount,isIncome=isIncome,category=category,
            accountId=accountId,intervalDays=intervalDays,nextDueAt=nextDueAt)
        val index=recurringRules.indexOfFirst{it.id==value.id}
        if(index>=0) recurringRules[index]=value else recurringRules.add(0,value)
        LocalFinanceStore.saveRecurringTransactions(context,recurringRules)
        editingRecurringId=null
        showRecurringDialog=false
        message=if(initial==null)"تراکنش تکرارشونده ذخیره شد؛ ثبت هر نوبت با تأیید تو انجام می‌شود." else "قاعدهٔ تکرارشونده ویرایش شد."
    }

    fun registerRecurring(rule:RecurringTransaction) {
        val ruleIndex=recurringRules.indexOfFirst{it.id==rule.id}
        val currentRule=recurringRules.getOrNull(ruleIndex)
        if(currentRule==null || !currentRule.active ||
            currentRule.nextDueAt!=rule.nextDueAt ||
            currentRule.nextDueAt>System.currentTimeMillis()) {
            message="این نوبت قبلاً ثبت شده یا هنوز سررسید نشده است."
            return
        }
        val safeRule=currentRule
        val account=accounts.firstOrNull{it.id==safeRule.accountId}
        if(account==null) { message="حساب این قاعده پیدا نشد."; return }
        if(!safeRule.isIncome) {
            val available=calculateAccountBalance(account,entries,transfers)
            if(safeRule.amount>available) { message="موجودی حساب برای ثبت این هزینه کافی نیست."; return }
        }
        val nextEntries = listOf(FinanceEntry(
            id=UUID.randomUUID().toString(),title=safeRule.title,amount=safeRule.amount,isIncome=safeRule.isIncome,
            category=safeRule.category,createdAt=safeRule.nextDueAt,accountId=safeRule.accountId
        )) + entries
        val next=Calendar.getInstance().apply { timeInMillis=safeRule.nextDueAt; add(Calendar.DAY_OF_MONTH,safeRule.intervalDays) }.timeInMillis
        val nextRules=recurringRules.toMutableList()
        nextRules[ruleIndex]=safeRule.copy(nextDueAt=next)
        try {
            LocalFinanceStore.saveEntriesAndRecurring(context,nextEntries,nextRules)
        } catch (_: Exception) {
            message="ثبت این نوبت کامل نشد؛ سررسید قبلی حفظ شد."
            return
        }
        entries.clear()
        entries.addAll(nextEntries)
        recurringRules.clear()
        recurringRules.addAll(nextRules)
        message="این نوبت با تاریخ سررسید در دفتر ثبت شد."
    }

    fun saveBill(initial:BillReminder?,title:String,amount:Long,dueAt:Long,accountId:String,category:String,monthly:Boolean) {
        if(accounts.none{it.id==accountId}) { message="حساب انتخاب‌شده وجود ندارد."; return }
        val value=if(initial==null) BillReminder(UUID.randomUUID().toString(),title,amount,dueAt,accountId,category,monthly)
            else initial.copy(title=title,amount=amount,dueAt=dueAt,accountId=accountId,category=category,
                repeatMonthly=monthly,paid=false,snoozedUntil=0L)
        val index=bills.indexOfFirst{it.id==value.id}
        if(index>=0) bills[index]=value else bills.add(0,value)
        LocalFinanceStore.saveBillReminders(context,bills)
        BillReminderScheduler.cancel(context,value.id)
        if(remindersEnabled) BillReminderScheduler.schedule(context,value)
        editingBillId=null
        showBillDialog=false
        message=if(initial==null)"یادآور قبض ذخیره شد." else "یادآور قبض ویرایش شد."
    }

    fun payBill(bill:BillReminder) {
        val index=bills.indexOfFirst{it.id==bill.id}
        val currentBill=bills.getOrNull(index)
        if(currentBill==null || currentBill.paid ||
            currentBill.dueAt!=bill.dueAt || currentBill.snoozedUntil!=bill.snoozedUntil) {
            message="این قبض قبلاً پرداخت یا به‌روزرسانی شده است؛ فهرست را دوباره بررسی کن."
            return
        }
        val billToPay=currentBill
        val account=accounts.firstOrNull{it.id==billToPay.accountId}
        if(account==null) { message="حساب پرداخت این قبض پیدا نشد."; return }
        val available=calculateAccountBalance(account,entries,transfers)
        if(billToPay.amount>available) { message="موجودی حساب برای پرداخت این قبض کافی نیست."; return }
        val nextEntries = if (billToPay.amount > 0L) {
            listOf(FinanceEntry(UUID.randomUUID().toString(),billToPay.title,billToPay.amount,false,
                billToPay.category,System.currentTimeMillis(),billToPay.accountId)) + entries
        } else entries.toList()
        val nextBill=if(billToPay.repeatMonthly) {
            var next=Calendar.getInstance().apply { timeInMillis=billToPay.dueAt; add(Calendar.MONTH,1) }.timeInMillis
            while(next<=System.currentTimeMillis()) {
                next=Calendar.getInstance().apply { timeInMillis=next; add(Calendar.MONTH,1) }.timeInMillis
            }
            billToPay.copy(dueAt=next,paid=false,snoozedUntil=0L)
        } else billToPay.copy(paid=true,snoozedUntil=0L)
        val nextBills=bills.toMutableList()
        if(index>=0) nextBills[index]=nextBill else {
            message="یادآور قبض پیدا نشد؛ پرداخت ثبت نشد."
            return
        }
        try {
            LocalFinanceStore.saveEntriesAndBills(context,nextEntries,nextBills)
        } catch (_: Exception) {
            message="پرداخت قبض ذخیره نشد؛ وضعیت قبلی حفظ شد."
            return
        }
        entries.clear()
        entries.addAll(nextEntries)
        bills.clear()
        bills.addAll(nextBills)
        BillReminderScheduler.cancel(context,billToPay.id)
        if(remindersEnabled&&!nextBill.paid) BillReminderScheduler.schedule(context,nextBill)
        message=if(billToPay.amount==0L)"قبض بدون مبلغ به‌عنوان پرداخت‌شده ثبت شد." else "پرداخت قبض در دفتر هزینه‌ها ثبت شد."
    }

    fun snoozeBill(bill:BillReminder) {
        val updated=bill.copy(snoozedUntil=System.currentTimeMillis()+86_400_000L)
        val index=bills.indexOfFirst{it.id==bill.id}
        if(index>=0) bills[index]=updated
        LocalFinanceStore.saveBillReminders(context,bills)
        BillReminderScheduler.cancel(context,bill.id)
        if(remindersEnabled) BillReminderScheduler.schedule(context,updated)
        message="یادآور برای ۲۴ ساعت دیگر به تعویق افتاد."
    }

    fun updateSettings(next:UserSettings) {
        userSettings=next
        LocalFinanceStore.saveUserSettings(context,next)
        MoneyFormat.configure(next.currencyUnit,next.hideAmounts)
        DateDisplay.usePersianCalendar=next.usePersianCalendar
        message="تنظیمات ذخیره شد."
    }

    fun addCustomCategory(value:String) {
        val normalized=value.trim()
        if(normalized.isBlank()||customCategories.any{it.equals(normalized,true)}) return
        customCategories.add(normalized)
        LocalFinanceStore.saveCustomCategories(context,customCategories)
        message="دسته‌بندی اضافه شد."
    }

    fun removeCustomCategory(value:String) {
        customCategories.removeAll{it==value}
        LocalFinanceStore.saveCustomCategories(context,customCategories)
        message="دسته‌بندی حذف شد؛ تراکنش‌های قبلی بدون تغییر باقی می‌مانند."
    }

    fun addBankProfile(name:String,code:String,patterns:String) {
        if(bankProfiles.any{it.bankName.equals(name,true)}) {
            message="این بانک قبلاً تعریف شده است."
            return
        }
        val profile=BankProfile(UUID.randomUUID().toString(),name,code,patterns,true)
        bankProfiles.add(profile)
        LocalFinanceStore.saveBankProfiles(context,bankProfiles)
        message="بانک اضافه شد."
    }

    fun addBankAccountLink(bankId:String,financeId:String,title:String,masked:String) {
        if(bankProfiles.none{it.id==bankId} || accounts.none{it.id==financeId}) {
            message="بانک یا حساب دفتر معتبر نیست."
            return
        }
        if(bankAccountLinks.any{it.financeAccountId==financeId}) {
            message="این حساب دفتر قبلاً به یک حساب بانکی متصل شده است. برای چند کارت، کارت جدید اضافه کن."
            return
        }
        if(title.isBlank()) { message="عنوان حساب بانکی را وارد کن."; return }
        bankAccountLinks.add(BankAccountLink(UUID.randomUUID().toString(),bankId,financeId,title,masked))
        LocalFinanceStore.saveBankAccountLinks(context,bankAccountLinks)
        message="حساب بانکی به حساب دفتر متصل شد."
    }

    fun editBankCard(card:BankCard,linkId:String,last4:String,title:String) {
        if(bankAccountLinks.none{it.id==linkId} || !last4.matches(Regex("[0-9]{4}")) || title.isBlank()) {
            message="اطلاعات کارت معتبر نیست؛ فقط چهار رقم آخر لازم است."
            return
        }
        if(bankCards.any{it.id!=card.id&&it.bankAccountId==linkId&&it.lastFourDigits==last4&&it.active}) {
            message="کارت دیگری با همین چهار رقم به این حساب متصل است."
            return
        }
        val index=bankCards.indexOfFirst{it.id==card.id}
        if(index<0) { message="کارت پیدا نشد."; return }
        bankCards[index]=card.copy(
            bankAccountId=linkId,lastFourDigits=last4,
            maskedCardNumber="•••• •••• •••• $last4",cardTitle=title
        )
        LocalFinanceStore.saveBankCards(context,bankCards)
        message="مشخصات کارت ویرایش شد."
    }

    fun toggleBankCard(card:BankCard) {
        val index=bankCards.indexOfFirst{it.id==card.id}
        if(index<0) { message="کارت پیدا نشد."; return }
        bankCards[index]=card.copy(active=!card.active)
        LocalFinanceStore.saveBankCards(context,bankCards)
        message=if(bankCards[index].active) "کارت دوباره فعال شد." else "کارت غیرفعال شد."
    }

    fun addBankCard(linkId:String,last4:String,title:String) {
        if(bankAccountLinks.none{it.id==linkId} || !last4.matches(Regex("[0-9]{4}")) || title.isBlank()) {
            message="اطلاعات کارت معتبر نیست؛ فقط چهار رقم آخر لازم است."
            return
        }
        if(bankCards.any{it.bankAccountId==linkId && it.lastFourDigits==last4 && it.active}) {
            message="این کارت قبلاً به همین حساب متصل شده است."
            return
        }
        bankCards.add(BankCard(UUID.randomUUID().toString(),linkId,last4,"•••• •••• •••• $last4",title,true))
        LocalFinanceStore.saveBankCards(context,bankCards)
        message="کارت به حساب بانکی متصل شد."
    }

    fun refreshBankSmsData() {
        bankSmsRecords.clear()
        bankSmsRecords.addAll(LocalFinanceStore.loadBankSmsRecords(context))
        bankAccountLinks.clear()
        bankAccountLinks.addAll(LocalFinanceStore.loadBankAccountLinks(context))
        bankBalanceHistory.clear()
        bankBalanceHistory.addAll(LocalFinanceStore.loadBankBalanceHistory(context))
    }

    fun cleanupBankSmsHistory() {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                BankSmsProcessor.reclassifySuspiciousRecords(context)
            }
            refreshBankSmsData()
            message = "بازبینی انجام شد: ${result.reclassified} پیامک بانکی دوباره دسته‌بندی شد و ${result.ignored} پیامک غیرمالی از صف مشکوک کنار رفت."
        }
    }

    fun assignBankSmsAccount(record:BankSmsRecord,linkId:String) {
        if(bankAccountLinks.none{it.id==linkId}) { message="حساب بانکی متصل معتبر نیست."; return }
        BankSmsProcessor.updateRecord(context,record.copy(matchedBankAccountId=linkId,
            note="حساب بانکی توسط کاربر به‌صورت دستی متصل شد."))
        refreshBankSmsData()
        message="پیامک به حساب بانکی انتخاب‌شده متصل شد؛ هنوز تراکنشی ثبت نشده است."
    }

    fun ignoreBankSms(record:BankSmsRecord) {
        BankSmsProcessor.updateRecord(context,record.copy(status=BankSmsStatus.IGNORED,note="به درخواست کاربر نادیده گرفته شد."))
        refreshBankSmsData()
        message="پیامک نادیده گرفته شد."
    }

    fun restoreIgnoredBankSms(record:BankSmsRecord) {
        val storedRecord=LocalFinanceStore.loadBankSmsRecords(context).firstOrNull{it.id==record.id}
        if(storedRecord==null || storedRecord.fingerprint!=record.fingerprint) {
            message="رکورد پیامک تغییر کرده یا حذف شده است؛ فهرست را تازه‌سازی کن."
            return
        }
        if(storedRecord.status!=BankSmsStatus.IGNORED) {
            message="فقط پیامک‌های نادیده‌گرفته‌شده را می‌توان به صف بررسی برگرداند."
            return
        }
        BankSmsProcessor.updateRecord(context,storedRecord.copy(
            status=BankSmsStatus.PENDING,
            note="به درخواست کاربر دوباره به صف بررسی بازگردانده شد."
        ))
        refreshBankSmsData()
        message="پیامک به صف بررسی بازگشت؛ هنوز هیچ تراکنشی ثبت نشده است."
    }

    fun deleteBankSms(record:BankSmsRecord) {
        BankSmsProcessor.deleteRecord(context,record.id)
        refreshBankSmsData()
        message="رکورد پیامک حذف شد."
    }

    fun updateReportedBankBalance(record:BankSmsRecord,unit:BankSmsUnit,linkId:String) {
        val link=bankAccountLinks.firstOrNull{it.id==linkId}
        if(link==null) { message="حساب بانکی متصل پیدا نشد."; return }
        val error=BankSmsProcessor.recordBankBalance(context,record,link,unit)
        if(error!=null) message=error else message="موجودی اعلام‌شدهٔ بانک ذخیره شد؛ ماندهٔ دفتر تغییر نکرد."
        refreshBankSmsData()
    }

    fun registerBankSms(record:BankSmsRecord,unit:BankSmsUnit,linkId:String,atmToWallet:Boolean,destinationAccountId:String?) {
        val storedRecord=LocalFinanceStore.loadBankSmsRecords(context).firstOrNull{it.id==record.id}
        if(storedRecord==null || storedRecord.fingerprint!=record.fingerprint) {
            message="رکورد پیامک تغییر کرده یا حذف شده است؛ فهرست را تازه‌سازی کن."
            return
        }
        if(storedRecord.status==BankSmsStatus.REGISTERED) {
            message="این پیامک قبلاً ثبت شده است."
            return
        }
        if(storedRecord.status!=record.status) {
            message="وضعیت این پیامک تغییر کرده است؛ فهرست را دوباره بررسی کن."
            refreshBankSmsData()
            return
        }
        val link=bankAccountLinks.firstOrNull{it.id==linkId}
        val financeAccount=link?.let{bankLink->accounts.firstOrNull{it.id==bankLink.financeAccountId}}
        if(link==null||financeAccount==null) { message="حساب بانکی به حساب دفتر متصل نشده است."; return }
        if(record.status==BankSmsStatus.REGISTERED) { message="این پیامک قبلاً ثبت شده است."; return }
        if(record.kind in setOf(BankSmsKind.FAILED,BankSmsKind.UNKNOWN,BankSmsKind.NON_FINANCIAL,
                BankSmsKind.SECURITY_CODE,BankSmsKind.BALANCE)) {
            message="این پیامک تراکنش قابل ثبت ندارد؛ موجودی بانک مسیر جداگانه دارد."
            return
        }
        val rawAmount=record.amount ?: run { message="مبلغ تراکنش در پیامک پیدا نشد."; return }
        val amount=BankSmsParser.toToman(rawAmount,unit)
        if(amount==null||amount<=0L) { message="مبلغ یا واحد پول پیامک معتبر نیست."; return }
        val transactionAt=record.transactionAt ?: record.receivedAt
        val normalizedRecord=record.copy(
            matchedBankAccountId=link.id,
            amountUnit=unit,
            amountUnitSource=if(unit!=record.amountUnit) BankSmsUnitSource.MANUAL else record.amountUnitSource
        )
        if(record.kind in setOf(BankSmsKind.REFUND,BankSmsKind.REVERSAL)) {
            // Amount and date alone are not a safe link to an original expense.
            // Keep the bank message pending manual review instead of editing an unrelated expense.
            BankSmsProcessor.updateRecord(context,normalizedRecord.copy(
                status=BankSmsStatus.SUSPICIOUS,
                note="برگشت وجه شناسایی شد؛ اتصال خودکار فقط با مرجع یکتای قابل‌تطبیق ایمن است. هزینهٔ اصلی تغییر نکرد."
            ))
            refreshBankSmsData()
            message="برگشت وجه برای بررسی دستی نگه داشته شد؛ هیچ هزینه یا درآمدی خودکار تغییر نکرد."
            return
        }
        if(record.kind==BankSmsKind.ATM_WITHDRAWAL && atmToWallet) {
            val destination=accounts.firstOrNull{it.id==destinationAccountId && (it.type=="cash"||it.type=="wallet")}
            if(destination==null) { message="یک کیف پول یا حساب نقدی برای مقصد انتخاب کن."; return }
            val ledgerBefore=calculateAccountBalance(financeAccount,entries,transfers)
            val transfer=AccountTransfer(UUID.randomUUID().toString(),financeAccount.id,destination.id,amount,
                "برداشت خودپرداز و انتقال به کیف پول",transactionAt)
            val nextTransfers=listOf(transfer)+transfers
            val nextRecords=LocalFinanceStore.loadBankSmsRecords(context).map { row ->
                if(row.id==record.id) normalizedRecord.copy(
                    status=BankSmsStatus.REGISTERED,linkedTransferId=transfer.id,
                    note="برداشت نقدی به کیف پول منتقل شد."
                ) else row
            }
            try {
                LocalFinanceStore.saveTransfersAndBankSmsRecords(context,nextTransfers,nextRecords)
            } catch (_: Exception) {
                message="انتقال خودپرداز ذخیره نشد؛ حساب‌ها و وضعیت پیامک تغییر نکرد."
                return
            }
            transfers.clear()
            transfers.addAll(nextTransfers)
            refreshBankSmsData()
            message=if(amount>ledgerBefore)
                "انتقال واقعی به کیف پول ثبت شد؛ دفتر پیش از آن موجودی کافی نداشت و مغایرت قابل تطبیق است."
                else "انتقال از حساب بانکی به کیف پول ثبت شد."
            return
        }
        if(record.kind !in setOf(BankSmsKind.PURCHASE,BankSmsKind.WITHDRAWAL,BankSmsKind.TRANSFER_OUT,
                BankSmsKind.DEPOSIT,BankSmsKind.TRANSFER_IN,BankSmsKind.ATM_WITHDRAWAL,BankSmsKind.BANK_FEE)) {
            message="نوع پیامک هنوز برای ثبت مالی پشتیبانی نمی‌شود."; return
        }
        val isIncome=when(record.direction) {
            BankSmsDirection.INFLOW -> true
            BankSmsDirection.OUTFLOW -> false
            BankSmsDirection.UNKNOWN -> record.kind in setOf(BankSmsKind.DEPOSIT,BankSmsKind.TRANSFER_IN)
        }
        val ledgerBefore=calculateAccountBalance(financeAccount,entries,transfers)
        val ledgerWasInsufficient=!isIncome && amount>ledgerBefore
        val defaultCategory=when(record.kind) {
            BankSmsKind.PURCHASE -> "خرید و پرداخت"
            BankSmsKind.WITHDRAWAL -> "برداشت"
            BankSmsKind.TRANSFER_OUT -> "انتقال پرداختی"
            BankSmsKind.DEPOSIT -> "واریز"
            BankSmsKind.TRANSFER_IN -> "دریافت انتقال"
            BankSmsKind.ATM_WITHDRAWAL -> "برداشت نقدی"
            BankSmsKind.BANK_FEE -> "کارمزد بانکی"
            else -> "تراکنش بانکی"
        }
        val category=record.category.trim().ifBlank { defaultCategory }
        val entry=FinanceEntry(
            UUID.randomUUID().toString(),"پیامک بانکی: $category",amount,isIncome,category,
            transactionAt,financeAccount.id,note=record.description.trim()
        )
        val nextEntries=listOf(entry)+entries
        val nextRecords=LocalFinanceStore.loadBankSmsRecords(context).map { row ->
            if(row.id==record.id) normalizedRecord.copy(
                status=BankSmsStatus.REGISTERED,
                linkedFinanceEntryId=entry.id,
                note="پس از تأیید کاربر در دفتر مالی ثبت شد."
            ) else row
        }
        try {
            LocalFinanceStore.saveEntriesAndBankSmsRecords(context,nextEntries,nextRecords)
        } catch (_: Exception) {
            message="ثبت تراکنش بانکی ذخیره نشد؛ وضعیت قبلی حفظ شد."
            return
        }
        entries.clear()
        entries.addAll(nextEntries)
        refreshBankSmsData()
        message=if(ledgerWasInsufficient)
            "تراکنش واقعی پس از تأیید ثبت شد؛ دفتر پیش از آن موجودی کافی نداشت و مغایرت قابل تطبیق است."
            else "تراکنش پیامک بانکی در دفتر مالی ثبت شد."
    }

    fun confirmInternalBankTransfer(pair:BankSmsTransferPair) {
        val storedRows=LocalFinanceStore.loadBankSmsRecords(context)
        val currentOutgoing=storedRows.firstOrNull{it.id==pair.outgoing.id}
        val currentIncoming=storedRows.firstOrNull{it.id==pair.incoming.id}
        if(currentOutgoing==null || currentIncoming==null ||
            currentOutgoing.status!=BankSmsStatus.PENDING ||
            currentIncoming.status!=BankSmsStatus.PENDING ||
            currentOutgoing.fingerprint!=pair.outgoing.fingerprint ||
            currentIncoming.fingerprint!=pair.incoming.fingerprint) {
            message="پیامک‌های این انتقال قبلاً تغییر کرده‌اند یا ثبت شده‌اند؛ فهرست را دوباره بررسی کن."
            refreshBankSmsData()
            return
        }
        val sourceLink=bankAccountLinks.firstOrNull{it.id==pair.sourceBankAccountId}
        val destinationLink=bankAccountLinks.firstOrNull{it.id==pair.destinationBankAccountId}
        if(sourceLink==null||destinationLink==null||sourceLink.financeAccountId==destinationLink.financeAccountId) {
            message="حساب مبدأ یا مقصد انتقال داخلی معتبر نیست."; return
        }
        val source=accounts.firstOrNull{it.id==sourceLink.financeAccountId}
        if(source==null) { message="حساب دفتر مبدأ پیدا نشد."; return }
        val ledgerBefore=calculateAccountBalance(source,entries,transfers)
        val transfer=AccountTransfer(UUID.randomUUID().toString(),sourceLink.financeAccountId,
            destinationLink.financeAccountId,pair.amountToman,"انتقال داخلی تطبیق‌شده از پیامک‌های بانکی",
            maxOf(pair.outgoing.transactionAt?:pair.outgoing.receivedAt,pair.incoming.transactionAt?:pair.incoming.receivedAt))
        val nextTransfers=listOf(transfer)+transfers
        val rows=LocalFinanceStore.loadBankSmsRecords(context).map { record ->
            if(record.id==pair.outgoing.id||record.id==pair.incoming.id) record.copy(
                status=BankSmsStatus.REGISTERED,linkedTransferId=transfer.id,
                matchedBankAccountId=if(record.id==pair.outgoing.id) sourceLink.id else destinationLink.id,
                note="در قالب یک انتقال داخلی واحد ثبت شد."
            ) else record
        }
        try {
            LocalFinanceStore.saveTransfersAndBankSmsRecords(context,nextTransfers,rows)
        } catch (_: Exception) {
            message="انتقال داخلی ذخیره نشد؛ پیامک‌ها و ماندهٔ حساب‌ها تغییر نکردند."
            return
        }
        transfers.clear()
        transfers.addAll(nextTransfers)
        refreshBankSmsData()
        message=if(pair.amountToman>ledgerBefore)
            "انتقال داخلی واقعی ثبت شد؛ ماندهٔ دفتر مبدأ پیش از آن کافی نبود و مغایرت قابل تطبیق است."
            else "دو پیامک در قالب یک انتقال داخلی ثبت شدند؛ درآمد و هزینهٔ جدا ساخته نشد."
    }

    fun applyBankBalanceAdjustment(link:BankAccountLink,difference:Long) {
        val account=accounts.firstOrNull{it.id==link.financeAccountId}
        if(account==null||difference==0L) { message="حساب برای اصلاح مغایرت پیدا نشد."; return }
        if(difference==Long.MIN_VALUE) {
            message="مقدار مغایرت خارج از محدودهٔ قابل ثبت است."
            return
        }
        val entry=FinanceEntry(UUID.randomUUID().toString(),
            "اصلاح مغایرت موجودی بانکی: " + link.accountTitle,kotlin.math.abs(difference),
            difference>0L,"اصلاح موجودی بانکی",System.currentTimeMillis(),account.id)
        val nextEntries=listOf(entry)+entries
        val nextLinks=bankAccountLinks.toMutableList()
        val index=nextLinks.indexOfFirst{it.id==link.id}
        if(index<0) { message="اتصال حساب بانکی پیدا نشد؛ اصلاح ذخیره نشد."; return }
        nextLinks[index]=nextLinks[index].copy(lastReconciledAt=System.currentTimeMillis())
        try {
            LocalFinanceStore.saveEntriesAndBankAccountLinks(context,nextEntries,nextLinks)
        } catch (_: Exception) {
            message="اصلاح مغایرت ذخیره نشد؛ ماندهٔ قبلی حفظ شد."
            return
        }
        entries.clear()
        entries.addAll(nextEntries)
        bankAccountLinks.clear()
        bankAccountLinks.addAll(nextLinks)
        pendingBankAdjustment=null
        message="رویداد اصلاح مغایرت در دفتر ثبت شد."
    }

    suspend fun scanBankInbox() {
        if(!SmsInboxRepository.hasReadPermission(context)) {
            message="مجوز خواندن صندوق پیامک داده نشده است؛ می‌توانی همچنان از Share استفاده کنی."
            return
        }
        smsInboxScanInProgress = true
        try {
            val count = withContext(Dispatchers.IO) { SmsInboxRepository.scanLatest(context,500) }
            refreshBankSmsData()
            message = "$count پیامک بانکی مرتبط از ۵۰۰ پیامک اخیر تحلیل شد."
        } catch (error: Exception) {
            message = error.message ?: "خواندن صندوق پیامک ناموفق بود."
        } finally {
            smsInboxScanInProgress = false
        }
    }

    suspend fun refreshRates() {
        marketLoading = true
        marketError = null
        try {
            val latest = withContext(Dispatchers.IO) { MarketRatesRepository.fetchLatest() }
            marketRates.clear()
            marketRates.addAll(latest)
            if (latest.isEmpty()) marketError = "داده‌ای از سرویس نرخ دریافت نشد."
        } catch (error: Exception) {
            marketError = error.message ?: "خطا در دریافت نرخ‌ها."
        } finally {
            marketLoading = false
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if(uri!=null) runCatching {
            val names=accounts.associate{it.id to it.name}
            val rows: List<List<String>> = when (csvExportType) {
                "accounts"->buildList { add(listOf("نام حساب","نوع","موجودی اولیه","موجودی فعلی"));accounts.forEach{add(listOf(it.name,it.type,it.openingBalance.toString(),calculateAccountBalance(it,entries,transfers).toString()))} }
                "assets"->buildList { add(listOf("نام دارایی","نوع","مقدار","ارزش تخمینی","یادداشت"));assets.forEach{add(listOf(it.title,it.kind,it.quantity,it.estimatedValue.toString(),it.note))} }
                "installments"->buildList { add(listOf("عنوان","حساب","مبلغ","تاریخ"));entries.filter{it.installmentPlanId!=null}.forEach{add(listOf(it.title,names[it.accountId].orEmpty(),it.amount.toString(),it.createdAt.toString()))} }
                "reports"->buildList { add(listOf("نوع","دسته‌بندی","مبلغ"));entries.groupBy{(if(it.isIncome)"درآمد" else "هزینه") to it.category}.forEach{(key,values)->add(listOf(key.first,key.second,values.sumOf{it.amount}.toString()))} }
                else->buildList { add(listOf("نوع","عنوان","دسته‌بندی","حساب","مبلغ","تاریخ"));entries.forEach{add(listOf(if(it.isIncome)"درآمد" else "هزینه",it.title,it.category,names[it.accountId].orEmpty(),it.amount.toString(),it.createdAt.toString()))} }
            }
            val csv=buildString { rows.forEach{row->append(row.joinToString(","){csvCell(it)});append('\n')} }
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use{it.write("\uFEFF");it.write(csv)}
                ?:error("فایل خروجی باز نشد.")
        }.onSuccess{message="فایل CSV ذخیره شد."}.onFailure{message=it.message?:"ذخیرهٔ خروجی ناموفق بود."}
    }
    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val encrypted = BackupCrypto.encrypt(LocalFinanceStore.exportBackup(context), backupPassword)
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(encrypted)
                } ?: error("فایل پشتیبان ایجاد نشد.")
            }.onSuccess {
                val savedAt = System.currentTimeMillis()
                context.getSharedPreferences("hesabkhane_local", Context.MODE_PRIVATE)
                    .edit().putLong("backup_last_export_at", savedAt).apply()
                lastBackupAt = savedAt
                message = "پشتیبان رمزگذاری‌شده ذخیره شد."
            }.onFailure { message = it.message ?: "ساخت پشتیبان ناموفق بود." }
        }
        backupPassword = ""
    }

    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) runCatching {
            val encrypted=context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use{it.readText()}
                ?:error("خواندن فایل پشتیبان ممکن نشد.")
            val clear=BackupCrypto.decrypt(encrypted,backupPassword)
            pendingBackupPreview=LocalFinanceStore.previewBackup(clear)
            pendingBackupJson=clear
            showRestoreConfirmation=true
        }.onSuccess{message="پشتیبان اعتبارسنجی شد؛ پیش‌نمایش را بررسی کن."}
            .onFailure{message=it.message?:"خواندن پشتیبان ناموفق بود؛ رمز را بررسی کن."}
        backupPassword=""
    }

    val bankSmsPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val readGranted = grants[Manifest.permission.READ_SMS] == true || SmsInboxRepository.hasReadPermission(context)
        val receiveGranted = grants[Manifest.permission.RECEIVE_SMS] == true || SmsInboxRepository.hasReceivePermission(context)
        bankSmsSettings = bankSmsSettings.copy(inboxScanEnabled=readGranted,liveReceiveEnabled=receiveGranted)
        LocalFinanceStore.saveBankSmsSettings(context,bankSmsSettings)
        message = when {
            readGranted && receiveGranted -> "دسترسی خواندن و دریافت پیامک فعال شد؛ پردازش فقط روی گوشی انجام می‌شود."
            readGranted -> "خواندن صندوق پیامک فعال شد؛ دریافت زنده فعال نشد."
            else -> "دسترسی پیامک داده نشد؛ ورود با Share همچنان فعال است."
        }
        if (readGranted) scope.launch { scanBankInbox() }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        remindersEnabled = granted
        context.getSharedPreferences("hesabkhane_local", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("remindersEnabled", granted).apply()
        if (granted) {
            installments.filter { it.paidPeriods < it.totalPeriods }.forEach { InstallmentReminder.schedule(context, it) }
            bills.filter { !it.paid }.forEach { BillReminderScheduler.schedule(context, it) }
            message = "یادآور اقساط و قبض‌ها فعال شد."
        } else {
            message = "اجازهٔ اعلان داده نشد؛ یادآورهای گوشی فعال نشدند."
        }
    }

    fun requestReminders() {
        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            remindersEnabled = true
            context.getSharedPreferences("hesabkhane_local", android.content.Context.MODE_PRIVATE)
                .edit().putBoolean("remindersEnabled", true).apply()
            installments.filter { it.paidPeriods < it.totalPeriods }.forEach { InstallmentReminder.schedule(context, it) }
            bills.filter { !it.paid }.forEach { BillReminderScheduler.schedule(context, it) }
            message = "یادآور اقساط و قبض‌ها فعال شد."
        }
    }

    DisposableEffect(context,pinConfigured) {
        val lifecycle=ProcessLifecycleOwner.get().lifecycle
        val observer=LifecycleEventObserver { _, event ->
            if(event==Lifecycle.Event.ON_STOP && PinSecurity.isConfigured(context)) {
                isLocked=true
                biometricPromptAttempted=false
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(pinConfigured) {
        if (pinConfigured && FingerprintAuthenticator.isAvailable(context) &&
            !PinSecurity.hasBiometricPreference(context)) {
            PinSecurity.setBiometricEnabled(context,true)
            biometricEnabled=true
        }
    }

    LaunchedEffect(hasEntered,isLocked,biometricEnabled,biometricPromptAttempted) {
        if (pinConfigured && biometricEnabled && (!hasEntered || isLocked) &&
            !biometricPromptAttempted) {
            biometricPromptAttempted=true
            val activity=context as? Activity
            if (activity == null) {
                pinError="ورود زیست‌سنجی در این صفحه در دسترس نیست؛ PIN را وارد کن."
            } else {
                FingerprintAuthenticator.authenticate(
                    activity,
                    onSuccess={isLocked=false;hasEntered=true;pinError=null},
                    onFailure={pinError=it}
                )
            }
        }
    }

    LaunchedEffect(hasEntered,isLocked) {
        if (hasEntered && !isLocked) {
            val prefs = context.getSharedPreferences("hesabkhane_local", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("initial_sms_setup_completed",false)) {
                if (SmsInboxRepository.hasReadPermission(context)) {
                    scanBankInbox()
                }
                if (!SmsInboxRepository.hasReadPermission(context) ||
                    !SmsInboxRepository.hasReceivePermission(context)) {
                    showSmsPermissionDisclosure=true
                } else {
                    prefs.edit().putBoolean("initial_sms_setup_completed",true).apply()
                }
            }
        }
    }

    LaunchedEffect(sharedSmsText,sharedSmsSender) {
        if(!sharedSmsText.isNullOrBlank()) {
            val imported = withContext(Dispatchers.IO) {
                BankSmsProcessor.importMessage(context,sharedSmsSender ?: "اشتراک‌گذاری پیامک",sharedSmsText)
            }
            refreshBankSmsData()
            currentScreen = Screen.BANK_SMS.name
            message = if(imported==null) "این پیامک تکراری، امنیتی یا غیرتراکنشی بود؛ به فهرست بانکی اضافه نشد."
                else "پیامک به‌صورت محلی تحلیل شد؛ برای ثبت مالی، جزئیات را بررسی و تأیید کن."
            onSharedSmsConsumed()
        }
    }

    LaunchedEffect(currentScreen) {
        if (currentScreen in setOf(Screen.MARKET.name,Screen.CAPITAL.name,Screen.INSIGHTS.name) &&
            marketRates.isEmpty() && !marketLoading) refreshRates()
        if (currentScreen == Screen.BANK_SMS.name) refreshBankSmsData()
    }

    BackHandler(enabled = !hasEntered || isLocked || currentScreen != Screen.HOME.name) {
        if (hasEntered && !isLocked && currentScreen != Screen.HOME.name) currentScreen = Screen.HOME.name
    }

    val editingEntry = editingEntryId?.let { id -> entries.firstOrNull { it.id == id } }
    val editingAccount = editingAccountId?.let { id -> accounts.firstOrNull { it.id == id } }

    androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        HesabKhaneTheme(userSettings.themeMode) {
            androidx.compose.material3.Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    val primaryTabs = listOf(Screen.HOME, Screen.TRANSACTIONS, Screen.BANK_SMS, Screen.ACCOUNTS, Screen.MORE)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        primaryTabs.forEach { screen ->
                            NavigationBarItem(
                                selected = if (currentScreen in setOf(Screen.SAVINGS.name, Screen.REPORTS.name, Screen.INSTALLMENTS.name, Screen.ASSETS.name, Screen.MARKET.name, Screen.BUDGETS.name, Screen.CASHFLOW.name, Screen.RECURRING.name, Screen.BILLS.name, Screen.CATEGORIES.name, Screen.SETTINGS.name, Screen.CAPITAL.name, Screen.INSIGHTS.name, Screen.BACKUP.name)) {
                                    screen == Screen.MORE
                                } else currentScreen == screen.name,
                                onClick = { currentScreen = screen.name },
                                icon = {
                                    if (screen == Screen.BANK_SMS && pendingSmsReviewCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge {
                                                    Text(if (pendingSmsReviewCount > 99) "99+" else pendingSmsReviewCount.toString())
                                                }
                                            }
                                        ) {
                                            Text(screen.mark, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    } else {
                                        Text(screen.mark, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                },
                                label = { Text(screen.title, style = MaterialTheme.typography.labelSmall) },
                                alwaysShowLabel = true,
                                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            ) { padding ->
                Column(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding)
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = HesabKhaneSpacing.md, vertical = HesabKhaneSpacing.sm)) {
                        Text("حساب‌خانه", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                        Text("مدیریت مالی شخصی", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    message?.let { text ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
                        ) {
                            Text(text, modifier = Modifier.padding(10.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer, fontSize = 11.sp)
                        }
                    }
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInHorizontally { width -> width / 24 }) togetherWith
                                (fadeOut(tween(135)) + slideOutHorizontally { width -> -width / 24 })
                        },
                        label = "screen-transition"
                    ) { activeScreen ->
                    when (Screen.valueOf(activeScreen)) {
                        Screen.HOME -> HomeScreen(
                            entries, goals, income, expense, balance, accounts, accountBalances,
                            bankSmsRecords = bankSmsRecords,
                            onAdd = { editingEntryId = null; showEntryDialog = true },
                            onGoToTransactions = { currentScreen = Screen.TRANSACTIONS.name },
                            onGoToAccounts = { currentScreen = Screen.ACCOUNTS.name },
                            onGoToBankSms = { currentScreen = Screen.BANK_SMS.name }
                        )
                        Screen.TRANSACTIONS -> TransactionsScreen(
                            entries, accounts,
                            onAdd = { editingEntryId = null; showEntryDialog = true },
                            onEdit = { editingEntryId = it.id; showEntryDialog = true },
                            onDelete = { deleteEntry(it) }
                        )
                        Screen.ACCOUNTS -> AccountsScreen(
                            accounts, accountBalances, transfers, accountsById,
                            onAdd = { editingAccountId = null; showAccountDialog = true },
                            onEdit = { editingAccountId = it.id; showAccountDialog = true },
                            onTransfer = { showTransferDialog = true }
                        )
                        Screen.MORE -> MoreScreen(
                            onNavigate = { currentScreen = it },
                            onExportCsv={kind->csvExportType=kind;csvLauncher.launch(when(kind){"accounts"->"hesabkhane-accounts.csv";"assets"->"hesabkhane-assets.csv";"installments"->"hesabkhane-installment-payments.csv";"reports"->"hesabkhane-reports.csv";else->"hesabkhane-transactions.csv"})}
                        )
                        Screen.BACKUP -> BackupScreen(
                            lastBackupAt = lastBackupAt,
                            onBackup = { backupAction = "export"; showBackupPasswordDialog = true },
                            onRestore = { backupAction = "import"; showBackupPasswordDialog = true }
                        )
                        Screen.SAVINGS -> SavingsScreen(
                            goals,
                            accounts,
                            savingsWithdrawableAmounts,
                            onAdd = { editingGoalId=null; showGoalDialog = true },
                            onEdit = { editingGoalId=it.id; showGoalDialog=true },
                            onContribute = { contributionGoalId = it.id },
                            onWithdraw = { withdrawalGoalId = it.id },
                            onDelete = { deleteGoalAndReturnFunds(it) }
                        )
                        Screen.REPORTS -> ReportsScreen(entries, assets)
                        Screen.CASHFLOW -> CashflowScreen(entries)
                        Screen.RECURRING -> RecurringScreen(
                            recurringRules,
                            onAdd={editingRecurringId=null;showRecurringDialog=true},
                            onEdit={editingRecurringId=it.id;showRecurringDialog=true},
                            onToggle={rule->
                                val index=recurringRules.indexOfFirst{item->item.id==rule.id}
                                if(index>=0) recurringRules[index]=rule.copy(active=!rule.active)
                                LocalFinanceStore.saveRecurringTransactions(context,recurringRules)
                            },
                            onRegister={registerRecurring(it)},
                            onDelete={recurringRules.remove(it);LocalFinanceStore.saveRecurringTransactions(context,recurringRules);message="قاعدهٔ تکرارشونده حذف شد."}
                        )
                        Screen.BILLS -> BillsScreen(
                            bills,accounts,
                            onAdd={editingBillId=null;showBillDialog=true},
                            onEdit={editingBillId=it.id;showBillDialog=true},
                            onPay={payBill(it)},
                            onSnooze={snoozeBill(it)},
                            onDelete={bill->BillReminderScheduler.cancel(context,bill.id);bills.remove(bill);LocalFinanceStore.saveBillReminders(context,bills);message="یادآور حذف شد."}
                        )
                        Screen.CATEGORIES -> CategoriesScreen(
                            customCategories,
                            onAdd={addCustomCategory(it)},
                            onDelete={removeCustomCategory(it)}
                        )
                        Screen.BANK_SMS -> BankSmsAssistantScreen(
                            records=bankSmsRecords,
                            banks=bankProfiles,
                            bankLinks=bankAccountLinks,
                            cards=bankCards,
                            balanceHistory=bankBalanceHistory,
                            financeAccounts=accounts,
                            ledgerBalances=accountBalances,
                            readPermission=SmsInboxRepository.hasReadPermission(context),
                            receivePermission=SmsInboxRepository.hasReceivePermission(context),
                            liveReceiveEnabled=bankSmsSettings.liveReceiveEnabled,
                            scanInProgress=smsInboxScanInProgress,
                            onScanInbox={scope.launch{scanBankInbox()}},
                            onSmartCleanup={cleanupBankSmsHistory()},
                            onRequestSmsPermissions={showSmsPermissionDisclosure=true},
                            onAddBank={name,code,patterns->addBankProfile(name,code,patterns)},
                            onAddBankLink={bankId,financeId,title,masked->addBankAccountLink(bankId,financeId,title,masked)},
                            onAddCard={linkId,last4,title->addBankCard(linkId,last4,title)},
                            onEditCard={card,linkId,last4,title->editBankCard(card,linkId,last4,title)},
                            onToggleCard={toggleBankCard(it)},
                            onAssignAccount={record,linkId->assignBankSmsAccount(record,linkId)},
                            onIgnore={ignoreBankSms(it)},
                            onRestoreIgnored={restoreIgnoredBankSms(it)},
                            onDelete={deleteBankSms(it)},
                            onRegister={record,unit,linkId,atmToWallet,destination->registerBankSms(record,unit,linkId,atmToWallet,destination)},
                            onUpdateBalance={record,unit,linkId->updateReportedBankBalance(record,unit,linkId)},
                            onConfirmPair={confirmInternalBankTransfer(it)},
                            onAdjust={link,delta->pendingBankAdjustment=link to delta}
                        )
                        Screen.SETTINGS -> SettingsScreen(
                            settings=userSettings,remindersEnabled=remindersEnabled,pinEnabled=pinConfigured,
                            onCurrency={updateSettings(userSettings.copy(currencyUnit=it))},
                            onCalendar={updateSettings(userSettings.copy(usePersianCalendar=it))},
                            onHideAmounts={updateSettings(userSettings.copy(hideAmounts=it))},
                            onThemeMode={updateSettings(userSettings.copy(themeMode=it))},
                            onReminders={requestReminders()},
                            onSetPin={pinSetupError=null;showPinSetupDialog=true},
                            onRemovePin={pinRemoveError=null;showPinRemoveDialog=true},
                            onLockNow={isLocked=pinConfigured},
                            fingerprintEnabled=biometricEnabled,
                            fingerprintAvailable=FingerprintAuthenticator.isAvailable(context),
                            onFingerprintChanged={enabled->
                                if(!pinConfigured) {
                                    message="برای فعال‌کردن اثر انگشت، ابتدا PIN بساز."
                                } else if(enabled && !FingerprintAuthenticator.isAvailable(context)) {
                                    message="حسگر اثر انگشت ثبت‌شده در این دستگاه پیدا نشد."
                                } else {
                                    PinSecurity.setBiometricEnabled(context,enabled)
                                    biometricEnabled=enabled
                                    message=if(enabled) "ورود با اثر انگشت فعال شد؛ PIN همچنان جایگزین است."
                                        else "ورود با اثر انگشت غیرفعال شد."
                                }
                            },
                            onFamilyNameChanged={name->
                                updateSettings(userSettings.copy(familyName=name))
                                message="نام فضای خانوادگی ذخیره شد."
                            }
                        )
                        Screen.BUDGETS -> BudgetsScreen(budgets,entries,
                            onAdd={editingBudgetId=null;showBudgetDialog=true},
                            onEdit={editingBudgetId=it.id;showBudgetDialog=true},
                            onDelete={budgets.remove(it);LocalFinanceStore.saveBudgets(context,budgets);message="بودجه حذف شد."})
                        Screen.INSTALLMENTS -> InstallmentsScreen(
                            installments, accounts, remindersEnabled,
                            onAdd = { editingInstallmentId = null; showInstallmentDialog = true },
                            onEdit = { editingInstallmentId = it.id; showInstallmentDialog = true },
                            onMarkPaid = { markInstallmentPaid(it) },
                            onDelete = {
                                val nextEntries = entries.map { entry ->
                                    if (entry.installmentPlanId == it.id) entry.copy(installmentPlanId = null) else entry
                                }
                                val nextInstallments = installments.filterNot { plan -> plan.id == it.id }
                                try {
                                    LocalFinanceStore.saveEntriesAndInstallments(context, nextEntries, nextInstallments)
                                    entries.clear()
                                    entries.addAll(nextEntries)
                                    installments.clear()
                                    installments.addAll(nextInstallments)
                                    InstallmentReminder.cancel(context, it.id)
                                    message = "برنامهٔ قسط حذف شد؛ هزینه‌های پرداخت‌شده در دفتر باقی ماندند."
                                } catch (_: Exception) {
                                    message = "حذف برنامهٔ قسط ذخیره نشد؛ اطلاعات قبلی حفظ شد."
                                }
                            },
                            onEnableReminders = { requestReminders() }
                        )
                        Screen.ASSETS -> AssetsScreen(
                            assets,
                            onAdd = { editingAssetId=null;showAssetDialog = true },
                            onEdit = { editingAssetId=it.id;showAssetDialog=true },
                            onDelete = {
                                assets.remove(it)
                                LocalFinanceStore.saveAssets(context, assets)
                                message = "دارایی حذف شد."
                            }
                        )
                        Screen.CAPITAL -> CapitalMarketScreen(
                            assets=assets,
                            rates=marketRates,
                            loading=marketLoading,
                            error=marketError,
                            onRefresh={scope.launch { refreshRates() }},
                            onManageAssets={currentScreen=Screen.ASSETS.name}
                        )
                        Screen.INSIGHTS -> SmartAnalysisScreen(
                            entries=entries,
                            rates=marketRates,
                            loading=marketLoading,
                            error=marketError,
                            onRefreshRates={scope.launch { refreshRates() }},
                            onViewCapital={currentScreen=Screen.CAPITAL.name}
                        )
                        Screen.MARKET -> MarketScreen(
                            marketRates, marketLoading, marketError,
                            onRefresh = { scope.launch { refreshRates() } },
                            onOpenSource = { uriHandler.openUri("https://nerkhara.com/en/api/") }
                        )
                    }
                    }
                }
            }
        }
    }

    if (showEntryDialog) {
        EntryDialog(
            initial = editingEntry,
            accounts = accounts,
            categories = (customCategories + entries.map{it.category}).distinct(),
            onDismiss = { showEntryDialog = false; editingEntryId = null },
            onSave = { saveEntry(it) }
        )
    }
    if (showAccountDialog) {
        AccountDialog(
            initial = editingAccount,
            onDismiss = { showAccountDialog = false; editingAccountId = null },
            onSave = { name, type, opening -> saveAccount(name, type, opening) }
        )
    }
    if (showTransferDialog) {
        TransferDialog(
            accounts = accounts,
            onDismiss = { showTransferDialog = false },
            onSave = { from, to, amount, note -> addTransfer(from, to, amount, note) }
        )
    }
    val editingGoal=editingGoalId?.let{id->goals.firstOrNull{it.id==id}}
    if(showGoalDialog) {
        GoalDialog(initial=editingGoal,onDismiss={showGoalDialog=false;editingGoalId=null},
            onSave={title,target->saveGoal(editingGoal,title,target)})
    }
    contributionGoalId?.let { id ->
        goals.firstOrNull { it.id == id }?.let { goal ->
            ContributionDialog(
                goal,
                accounts,
                onDismiss = { contributionGoalId = null },
                onSave = { amount, sourceAccountId ->
                    contributeToGoal(id, amount, sourceAccountId)
                }
            )
        } ?: run { contributionGoalId = null }
    }
    withdrawalGoalId?.let { id ->
        goals.firstOrNull { it.id == id }?.let { goal ->
            WithdrawalDialog(
                goal = goal,
                accounts = accounts,
                maximumAmount = savingsWithdrawableAmounts[goal.id] ?: 0L,
                onDismiss = { withdrawalGoalId = null },
                onSave = { amount, destinationId -> withdrawFromGoal(id, amount, destinationId) }
            )
        } ?: run { withdrawalGoalId = null }
    }
    val editingInstallment = editingInstallmentId?.let { id -> installments.firstOrNull { it.id == id } }
    if (showInstallmentDialog) {
        InstallmentDialog(
            initial = editingInstallment,
            accounts = accounts,
            onDismiss = { showInstallmentDialog = false; editingInstallmentId = null },
            onSave = { title, total, periods, note, accountId, nextDueAt ->
                saveInstallment(editingInstallment, title, total, periods, note, accountId, nextDueAt)
            }
        )
    }
    val editingAsset=editingAssetId?.let{id->assets.firstOrNull{it.id==id}}
    if(showAssetDialog) {
        AssetDialog(initial=editingAsset,
            onDismiss={showAssetDialog=false;editingAssetId=null},
            onSave={title,kind,quantity,value,note->saveAsset(editingAsset,title,kind,quantity,value,note)})
    }

    val editingRecurring=editingRecurringId?.let{id->recurringRules.firstOrNull{it.id==id}}
    if(showRecurringDialog) RecurringDialog(
        initial=editingRecurring,accounts=accounts,categories=(customCategories+entries.map{it.category}).distinct(),
        onDismiss={showRecurringDialog=false;editingRecurringId=null},
        onSave={title,amount,income,category,account,interval,due->saveRecurring(editingRecurring,title,amount,income,category,account,interval,due)}
    )
    val editingBill=editingBillId?.let{id->bills.firstOrNull{it.id==id}}
    if(showBillDialog) BillDialog(
        initial=editingBill,accounts=accounts,categories=(customCategories+entries.map{it.category}).distinct(),
        onDismiss={showBillDialog=false;editingBillId=null},
        onSave={title,amount,due,account,category,monthly->saveBill(editingBill,title,amount,due,account,category,monthly)}
    )
    val editingBudget = editingBudgetId?.let{id->budgets.firstOrNull{it.id==id}}
    if(showBudgetDialog) CategoryBudgetDialog(
        initial=editingBudget,categories=entries.map{it.category}+budgets.map{it.category},
        onDismiss={showBudgetDialog=false;editingBudgetId=null},
        onSave={category,limit->saveBudget(category,limit)}
    )
    if (showBackupPasswordDialog) {
        BackupPasswordDialog(
            title = if (backupAction == "export") "ساخت پشتیبان رمزگذاری‌شده" else "بازیابی پشتیبان",
            help = if (backupAction == "export") "رمز را در جای امن نگه دار. بدون آن، بازیابی فایل ممکن نیست."
                else "همان رمزی را وارد کن که هنگام ساخت فایل پشتیبان استفاده شده است.",
            onDismiss = { showBackupPasswordDialog = false; backupPassword = "" },
            onConfirm = { password ->
                backupPassword = password
                showBackupPasswordDialog = false
                if (backupAction == "export") {
                    backupExportLauncher.launch("hesabkhane-backup.hkb")
                } else {
                    backupImportLauncher.launch(arrayOf("application/octet-stream", "application/json", "text/plain", "*/*"))
                }
            }
        )
    }


    if(showSmsPermissionDisclosure) androidx.compose.material3.AlertDialog(
        onDismissRequest={
            showSmsPermissionDisclosure=false
            context.getSharedPreferences("hesabkhane_local",Context.MODE_PRIVATE).edit()
                .putBoolean("initial_sms_setup_completed",true).apply()
        },
        title={Text("راه‌اندازی تحلیل پیامک بانکی")},
        text={Text("برای تحلیل پیامک‌های بانکی، حساب‌خانه می‌تواند با اجازهٔ شما پیامک‌های قبلی را با مجوز READ_SMS بررسی کند و با RECEIVE_SMS پیامک‌های بانکی جدید را دریافت کند. پس از تأیید، ۵۰۰ پیامک دریافتی اخیر به‌صورت محلی تحلیل می‌شوند. متن پیامک‌ها به سرور ارسال نمی‌شود و رمزهای یک‌بارمصرف وارد فهرست دستیار مالی نمی‌شوند. این دسترسی اختیاری است؛ قابلیت اشتراک‌گذاری پیامک بدون آن نیز کار می‌کند.")},
        confirmButton={androidx.compose.material3.TextButton(onClick={
            showSmsPermissionDisclosure=false
            context.getSharedPreferences("hesabkhane_local",Context.MODE_PRIVATE).edit()
                .putBoolean("initial_sms_setup_completed",true).apply()
            bankSmsPermissionLauncher.launch(arrayOf(Manifest.permission.READ_SMS,Manifest.permission.RECEIVE_SMS))
        }){Text("تأیید دسترسی و شروع تحلیل")}},
        dismissButton={androidx.compose.material3.TextButton(onClick={
            showSmsPermissionDisclosure=false
            context.getSharedPreferences("hesabkhane_local",Context.MODE_PRIVATE).edit()
                .putBoolean("initial_sms_setup_completed",true).apply()
        }){Text("فعلاً نه")}}
    )

    if(smsInboxScanInProgress) androidx.compose.material3.AlertDialog(
        onDismissRequest={},
        title={Text("تحلیل هوشمند پیامک‌ها")},
        text={
            Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                androidx.compose.material3.CircularProgressIndicator()
                Text("در حال بررسی ۵۰۰ پیامک دریافتی اخیر هستیم. پردازش فقط روی همین گوشی انجام می‌شود.")
            }
        },
        confirmButton={}
    )
    pendingBankAdjustment?.let { (link,delta) ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest={pendingBankAdjustment=null},
            title={Text("ثبت رویداد اصلاح مغایرت")},
            text={Text("اختلاف موجودی حساب «" + link.accountTitle + "» برابر " + MoneyFormat.formatTomanWithWords(delta) + " است. با تأیید، یک تراکنش مستقل و قابل پیگیری در دفتر ثبت می‌شود؛ مقدار موجودی به‌صورت مخفیانه تغییر نمی‌کند.")},
            confirmButton={androidx.compose.material3.TextButton(onClick={applyBankBalanceAdjustment(link,delta)}){Text("تأیید و ثبت رویداد")}},
            dismissButton={androidx.compose.material3.TextButton(onClick={pendingBankAdjustment=null}){Text("انصراف")}}
        )
    }

    if(showRestoreConfirmation && pendingBackupPreview!=null) BackupRestorePreviewDialog(
        preview=pendingBackupPreview!!,
        onDismiss={showRestoreConfirmation=false;pendingBackupJson=null;pendingBackupPreview=null},
        onConfirm={
            runCatching{
                val clear=pendingBackupJson?:error("پشتیبان آمادهٔ بازیابی نیست.")
                installments.forEach{InstallmentReminder.cancel(context,it.id)}
                bills.forEach{BillReminderScheduler.cancel(context,it.id)}
                LocalFinanceStore.importBackup(context,clear)
                reloadAllData()
                if(remindersEnabled) {
                    installments.filter{it.paidPeriods<it.totalPeriods}.forEach{InstallmentReminder.schedule(context,it)}
                    bills.filter{!it.paid}.forEach{BillReminderScheduler.schedule(context,it)}
                }
            }.onSuccess{message="اطلاعات پشتیبان با موفقیت جایگزین شد."}
                .onFailure{message=it.message?:"بازیابی پشتیبان ناموفق بود."}
            showRestoreConfirmation=false
            pendingBackupJson=null
            pendingBackupPreview=null
        }
    )
    if(showPinSetupDialog) PinSetupDialog(
        pinEnabled=pinConfigured,
        error=pinSetupError,
        onDismiss={showPinSetupDialog=false;pinSetupError=null},
        onSave={newPin,currentPin->
            if(pinConfigured && (currentPin==null || !PinSecurity.verify(context,currentPin))) {
                pinSetupError=pinFailureMessage(context,"PIN فعلی درست نیست.")
            } else {
                runCatching { PinSecurity.setPin(context,newPin) }
                    .onSuccess {
                        pinConfigured=true
                        pinError=null
                        pinSetupError=null
                        if (FingerprintAuthenticator.isAvailable(context)) {
                            PinSecurity.setBiometricEnabled(context,true)
                            biometricEnabled=true
                        }
                        isLocked=true
                        hasEntered=false
                        biometricPromptAttempted=false
                        message=if (biometricEnabled) "قفل امن ساخته شد؛ اکنون با اثر انگشت وارد شو."
                            else "قفل PIN ساخته شد؛ برای ورود از PIN استفاده کن."
                    }
                    .onFailure { pinSetupError=it.message?:"تنظیم PIN ناموفق بود." }
                showPinSetupDialog=false
            }
        }
    )
    if(showPinRemoveDialog) PinVerifyDialog(
        error=pinRemoveError,
        onDismiss={showPinRemoveDialog=false;pinRemoveError=null},
        onVerify={pin->
            if(PinSecurity.verify(context,pin)) {
                PinSecurity.clear(context);pinConfigured=false;biometricEnabled=false;isLocked=false
                showPinRemoveDialog=false;pinRemoveError=null
                message="قفل PIN غیرفعال شد."
            } else pinRemoveError=pinFailureMessage(context,"PIN واردشده درست نیست.")
        }
    )
    if((!hasEntered || isLocked) && !showPinSetupDialog) WelcomeLoginScreen(
        pinEnabled=pinConfigured,
        error=pinError,
        familyName=userSettings.familyName,
        themeMode=userSettings.themeMode,
        biometricEnabled=pinConfigured && biometricEnabled && FingerprintAuthenticator.isAvailable(context),
        onBiometricUnlock={
            biometricPromptAttempted=true
            val activity=context as? Activity
            if(activity==null) {
                pinError="ورود با اثر انگشت در این صفحه در دسترس نیست؛ PIN را وارد کن."
            } else {
                FingerprintAuthenticator.authenticate(
                    activity,
                    onSuccess={isLocked=false;hasEntered=true;pinError=null},
                    onFailure={pinError=it}
                )
            }
        },
        onUnlock={pin->
            if(PinSecurity.verify(context,pin)) {
                isLocked=false
                hasEntered=true
                pinError=null
            } else pinError=pinFailureMessage(context,"PIN اشتباه است.")
        },
        onSetupPin={pinSetupError=null;showPinSetupDialog=true}
    )

}
private fun pinFailureMessage(context:Context,defaultMessage:String):String {
    val remaining=PinSecurity.remainingLockMillis(context)
    return if(remaining>0L) {
        val seconds=((remaining+999L)/1000L).coerceAtLeast(1L)
        "$defaultMessage ورود برای $seconds ثانیه محدود شده است."
    } else defaultMessage
}
private fun savingsAccountId(goalId: String): String = "saving:$goalId"

private data class SavingsDepositLot(
    val sourceAccountId: String,
    var remainingAmount: Long
)

private fun calculateSavingsAccountBalance(goalId: String, transfers: List<AccountTransfer>): Long {
    val virtualId = savingsAccountId(goalId)
    val incoming = transfers.filter { it.toAccountId == virtualId }.sumOf { it.amount }
    val outgoing = transfers.filter { it.fromAccountId == virtualId }.sumOf { it.amount }
    return (incoming - outgoing).coerceAtLeast(0L)
}

private fun remainingSavingsBySource(goalId: String, transfers: List<AccountTransfer>): Map<String, Long> {
    val virtualId = savingsAccountId(goalId)
    val lots = mutableListOf<SavingsDepositLot>()
    val relevant = transfers.filter {
        it.toAccountId == virtualId || it.fromAccountId == virtualId
    }.sortedWith(
        compareBy<AccountTransfer> { it.createdAt }
            .thenBy { if (it.toAccountId == virtualId) 0 else 1 }
    )
    relevant.forEach { transfer ->
        if (transfer.toAccountId == virtualId && transfer.fromAccountId != virtualId) {
            lots.add(SavingsDepositLot(transfer.fromAccountId, transfer.amount.coerceAtLeast(0L)))
        } else if (transfer.fromAccountId == virtualId && transfer.toAccountId != virtualId) {
            var amountToConsume = transfer.amount.coerceAtLeast(0L)
            while (amountToConsume > 0L) {
                val lot = lots.firstOrNull { it.remainingAmount > 0L } ?: break
                val consumed = minOf(amountToConsume, lot.remainingAmount)
                lot.remainingAmount -= consumed
                amountToConsume -= consumed
            }
        }
    }
    return lots.filter { it.remainingAmount > 0L }
        .groupBy { it.sourceAccountId }
        .mapValues { (_, sourceLots) -> sourceLots.sumOf { it.remainingAmount } }
}

private fun calculateAccountBalance(
    account: FinanceAccount,
    entries: List<FinanceEntry>,
    transfers: List<AccountTransfer>
): Long {
    val accountNet = entries.filter { it.accountId == account.id }.sumOf { if (it.isIncome) it.amount else -it.amount }
    val incoming = transfers.filter { it.toAccountId == account.id }.sumOf { it.amount }
    val outgoing = transfers.filter { it.fromAccountId == account.id }.sumOf { it.amount }
    return account.openingBalance + accountNet + incoming - outgoing
}

private fun csvCell(value: String): String {
    val safe = if (value.firstOrNull() in listOf('=', '+', '-', '@')) "'$value" else value
    return "\"${safe.replace("\"", "\"\"")}\""
}
