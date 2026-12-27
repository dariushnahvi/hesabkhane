package ir.hesabkhane.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONArray
import org.json.JSONObject

object LocalFinanceStore {
    private const val PREFS = "hesabkhane_local"
    private const val KEY_ALIAS = "ir.hesabkhane.finance-data.v1"
    private const val ENCRYPTED_PREFIX = "secure_"
    private const val ENCRYPTED_FORMAT = "v1:"
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    fun loadEntries(context: Context): List<FinanceEntry> {
        val raw = readValue(context, "entries")
        val array = JSONArray(raw)
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(
                    FinanceEntry(
                        id = item.optString("id"),
                        title = item.optString("title"),
                        amount = item.optLong("amount"),
                        isIncome = item.optBoolean("income"),
                        category = item.optString("category", "متفرقه"),
                        createdAt = item.optLong("createdAt"),
                        accountId = item.optString("accountId", "cash-default"),
                        installmentPlanId = if (item.isNull("installmentPlanId")) null
                            else item.optString("installmentPlanId").takeIf(String::isNotBlank),
                        note = item.optString("note")
                    )
                )
            }
        }
    }

    fun saveEntries(context: Context, entries: List<FinanceEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(JSONObject().apply {
                put("id", entry.id)
                put("title", entry.title)
                put("amount", entry.amount)
                put("income", entry.isIncome)
                put("category", entry.category)
                put("createdAt", entry.createdAt)
                put("accountId", entry.accountId)
                put("installmentPlanId", entry.installmentPlanId)
                put("note", entry.note)
            })
        }
        writeValue(context, "entries", array.toString())
    }

    fun loadGoals(context: Context): List<SavingGoal> {
        val raw = readValue(context, "goals")
        val array = JSONArray(raw)
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(
                    SavingGoal(
                        id = item.optString("id"),
                        title = item.optString("title"),
                        targetAmount = item.optLong("targetAmount"),
                        savedAmount = item.optLong("savedAmount"),
                        accountId = item.optString("accountId", "cash-default")
                    )
                )
            }
        }
    }

    fun saveGoals(context: Context, goals: List<SavingGoal>) {
        val array = JSONArray()
        goals.forEach { goal ->
            array.put(JSONObject().apply {
                put("id", goal.id)
                put("title", goal.title)
                put("targetAmount", goal.targetAmount)
                put("savedAmount", goal.savedAmount)
                put("accountId", goal.accountId)
            })
        }
        writeValue(context, "goals", array.toString())
    }

    fun loadAccounts(context: Context): List<FinanceAccount> {
        val raw = readValue(context, "accounts")
        val array = JSONArray(raw)
        val loaded = buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(
                    FinanceAccount(
                        id = item.optString("id"),
                        name = item.optString("name"),
                        type = item.optString("type", "cash"),
                        openingBalance = item.optLong("openingBalance"),
                        createdAt = item.optLong("createdAt")
                    )
                )
            }
        }
        return if (loaded.isEmpty()) listOf(
            FinanceAccount("cash-default", "کیف پول اصلی", "cash", 0L, 0L)
        ) else loaded
    }

    fun saveAccounts(context: Context, accounts: List<FinanceAccount>) {
        val array = JSONArray()
        accounts.forEach { account ->
            array.put(JSONObject().apply {
                put("id", account.id)
                put("name", account.name)
                put("type", account.type)
                put("openingBalance", account.openingBalance)
                put("createdAt", account.createdAt)
            })
        }
        writeValue(context, "accounts", array.toString())
    }

    fun loadTransfers(context: Context): List<AccountTransfer> =
        readArray(context, "transfers") { item ->
            AccountTransfer(
                id = item.optString("id"),
                fromAccountId = item.optString("fromAccountId"),
                toAccountId = item.optString("toAccountId"),
                amount = item.optLong("amount"),
                note = item.optString("note"),
                createdAt = item.optLong("createdAt")
            )
        }

    fun saveTransfers(context: Context, transfers: List<AccountTransfer>) {
        val array = JSONArray()
        transfers.forEach { transfer ->
            array.put(JSONObject().apply {
                put("id", transfer.id)
                put("fromAccountId", transfer.fromAccountId)
                put("toAccountId", transfer.toAccountId)
                put("amount", transfer.amount)
                put("note", transfer.note)
                put("createdAt", transfer.createdAt)
            })
        }
        writeValue(context, "transfers", array.toString())
    }

    fun loadInstallments(context: Context): List<InstallmentPlan> =
        readArray(context, "installments") { item ->
            InstallmentPlan(
                id = item.optString("id"),
                title = item.optString("title"),
                totalAmount = item.optLong("totalAmount"),
                installmentAmount = item.optLong("installmentAmount"),
                totalPeriods = item.optInt("totalPeriods"),
                paidPeriods = item.optInt("paidPeriods"),
                nextDueAt = item.optLong("nextDueAt"),
                note = item.optString("note"),
                accountId = item.optString("accountId", "cash-default"),
                paidAmount = item.optLong(
                    "paidAmount",
                    installmentPaidAmount(
                        item.optLong("totalAmount"),
                        item.optLong("installmentAmount"),
                        item.optInt("paidPeriods")
                    )
                )
            )
        }

    fun saveInstallments(context: Context, plans: List<InstallmentPlan>) {
        val array = JSONArray()
        plans.forEach { plan ->
            array.put(JSONObject().apply {
                put("id", plan.id)
                put("title", plan.title)
                put("totalAmount", plan.totalAmount)
                put("installmentAmount", plan.installmentAmount)
                put("totalPeriods", plan.totalPeriods)
                put("paidPeriods", plan.paidPeriods)
                put("nextDueAt", plan.nextDueAt)
                put("note", plan.note)
                put("accountId", plan.accountId)
                put("paidAmount", plan.paidAmount)
            })
        }
        writeValue(context, "installments", array.toString())
    }

    fun loadAssets(context: Context): List<AssetItem> =
        readArray(context, "assets") { item ->
            AssetItem(
                id = item.optString("id"),
                title = item.optString("title"),
                kind = item.optString("kind"),
                quantity = item.optString("quantity"),
                estimatedValue = item.optLong("estimatedValue"),
                note = item.optString("note"),
                createdAt = item.optLong("createdAt")
            )
        }

    fun saveAssets(context: Context, assets: List<AssetItem>) {
        val array = JSONArray()
        assets.forEach { asset ->
            array.put(JSONObject().apply {
                put("id", asset.id)
                put("title", asset.title)
                put("kind", asset.kind)
                put("quantity", asset.quantity)
                put("estimatedValue", asset.estimatedValue)
                put("note", asset.note)
                put("createdAt", asset.createdAt)
            })
        }
        writeValue(context, "assets", array.toString())
    }

    fun loadBudgets(context: Context): List<CategoryBudget> =
        readArray(context, "budgets") { CategoryBudget(it.optString("id"),it.optString("category"),it.optLong("monthlyLimit")) }

    fun saveBudgets(context: Context, budgets: List<CategoryBudget>) {
        val array=JSONArray()
        budgets.forEach { array.put(JSONObject().apply {
            put("id",it.id); put("category",it.category); put("monthlyLimit",it.monthlyLimit)
        }) }
        writeValue(context,"budgets",array.toString())
    }

    fun loadRecurringTransactions(context: Context): List<RecurringTransaction> =
        readArray(context,"recurring") { item ->
            RecurringTransaction(item.optString("id"),item.optString("title"),item.optLong("amount"),
                item.optBoolean("income"),item.optString("category","متفرقه"),
                item.optString("accountId","cash-default"),item.optInt("intervalDays",30),
                item.optLong("nextDueAt"),item.optBoolean("active",true))
        }

    fun saveRecurringTransactions(context: Context, rules: List<RecurringTransaction>) {
        val array=JSONArray()
        rules.forEach { rule -> array.put(JSONObject().apply {
            put("id",rule.id);put("title",rule.title);put("amount",rule.amount);put("income",rule.isIncome)
            put("category",rule.category);put("accountId",rule.accountId);put("intervalDays",rule.intervalDays)
            put("nextDueAt",rule.nextDueAt);put("active",rule.active)
        }) }
        writeValue(context,"recurring",array.toString())
    }

    fun loadBillReminders(context: Context): List<BillReminder> =
        readArray(context,"bills") { item ->
            BillReminder(item.optString("id"),item.optString("title"),item.optLong("amount"),
                item.optLong("dueAt"),item.optString("accountId","cash-default"),
                item.optString("category","قبض و بدهی"),item.optBoolean("repeatMonthly",false),
                item.optBoolean("paid",false),item.optLong("snoozedUntil",0L))
        }

    fun saveBillReminders(context: Context,bills:List<BillReminder>) {
        val array=JSONArray()
        bills.forEach { bill -> array.put(JSONObject().apply {
            put("id",bill.id);put("title",bill.title);put("amount",bill.amount);put("dueAt",bill.dueAt)
            put("accountId",bill.accountId);put("category",bill.category);put("repeatMonthly",bill.repeatMonthly)
            put("paid",bill.paid);put("snoozedUntil",bill.snoozedUntil)
        }) }
        writeValue(context,"bills",array.toString())
    }

    fun loadCustomCategories(context:Context):List<String> {
        val array=JSONArray(readValue(context,"customCategories"))
        return buildList { for(i in 0 until array.length()) add(array.optString(i)) }
            .filter{it.isNotBlank()}.distinct()
    }

    fun saveCustomCategories(context:Context,categories:List<String>) {
        val array=JSONArray()
        categories.map{it.trim()}.filter{it.isNotBlank()}.distinct().forEach(array::put)
        writeValue(context,"customCategories",array.toString())
    }

    fun loadUserSettings(context:Context):UserSettings {
        val item=JSONObject(readValue(context,"userSettings"))
        if(item.length()==0) {
            val defaults=UserSettings()
            saveUserSettings(context,defaults)
            return defaults
        }
        return UserSettings(
            currencyUnit=item.optString("currencyUnit","toman"),
            usePersianCalendar=item.optBoolean("usePersianCalendar",true),
            hideAmounts=item.optBoolean("hideAmounts",false),
            familyName=item.optString("familyName","خانوادهٔ ما").trim().ifBlank { "خانوادهٔ ما" }.take(48),
            themeMode=item.optString("themeMode","system").takeIf { it in setOf("system","light","dark") } ?: "system"
        )
    }

    fun saveUserSettings(context:Context,settings:UserSettings) {
        val item=JSONObject().apply {
            put("currencyUnit",settings.currencyUnit)
            put("usePersianCalendar",settings.usePersianCalendar)
            put("hideAmounts",settings.hideAmounts)
            put("familyName",settings.familyName.trim().ifBlank { "خانوادهٔ ما" }.take(48))
            put("themeMode",settings.themeMode.takeIf { it in setOf("system","light","dark") } ?: "system")
        }
        writeValue(context,"userSettings",item.toString())
    }

    fun loadBankProfiles(context: Context): List<BankProfile> {
        val stored = readArray(context, "bankProfiles") { item ->
            BankProfile(item.optString("id"), item.optString("bankName"), item.optString("bankCode"),
                item.optString("senderPatterns"), item.optBoolean("active", true))
        }
        val defaults = BankPatternRegistry.defaultProfiles()
        if (stored.isEmpty()) {
            saveBankProfiles(context, defaults)
            return defaults
        }
        // Merge newly supported profiles for existing installations without
        // replacing custom senders or the user's active/inactive choices.
        val existingNames = stored.map { it.bankName.trim().lowercase(java.util.Locale.ROOT) }.toSet()
        val existingIds = stored.map { it.id }.toSet()
        val merged = stored + defaults.filterNot { profile ->
            profile.id in existingIds ||
                profile.bankName.trim().lowercase(java.util.Locale.ROOT) in existingNames
        }
        if (merged.size != stored.size) saveBankProfiles(context, merged)
        return merged
    }

    fun saveBankProfiles(context: Context, profiles: List<BankProfile>) {
        val array = JSONArray()
        profiles.forEach { profile -> array.put(JSONObject().apply {
            put("id", profile.id); put("bankName", profile.bankName); put("bankCode", profile.bankCode)
            put("senderPatterns", profile.senderPatterns); put("active", profile.active)
        }) }
        writeValue(context, "bankProfiles", array.toString())
    }

    fun loadBankAccountLinks(context: Context): List<BankAccountLink> =
        readArray(context, "bankAccountLinks") { item ->
            BankAccountLink(
                id=item.optString("id"), bankId=item.optString("bankId"),
                financeAccountId=item.optString("financeAccountId"), accountTitle=item.optString("accountTitle"),
                maskedAccountNumber=item.optString("maskedAccountNumber"),
                reportedBankBalance=nullableLong(item,"reportedBankBalance"),
                availableBalance=nullableLong(item,"availableBalance"),
                blockedBalance=nullableLong(item,"blockedBalance"),
                lastReconciledAt=nullableLong(item,"lastReconciledAt")
            )
        }

    fun saveBankAccountLinks(context: Context, links: List<BankAccountLink>) {
        val array=JSONArray()
        links.forEach { link -> array.put(JSONObject().apply {
            put("id",link.id);put("bankId",link.bankId);put("financeAccountId",link.financeAccountId)
            put("accountTitle",link.accountTitle);put("maskedAccountNumber",link.maskedAccountNumber)
            put("reportedBankBalance",link.reportedBankBalance ?: JSONObject.NULL)
            put("availableBalance",link.availableBalance ?: JSONObject.NULL)
            put("blockedBalance",link.blockedBalance ?: JSONObject.NULL)
            put("lastReconciledAt",link.lastReconciledAt ?: JSONObject.NULL)
        }) }
        writeValue(context,"bankAccountLinks",array.toString())
    }

    fun loadBankCards(context: Context): List<BankCard> =
        readArray(context,"bankCards") { item ->
            BankCard(item.optString("id"),item.optString("bankAccountId"),item.optString("lastFourDigits"),
                item.optString("maskedCardNumber"),item.optString("cardTitle"),item.optBoolean("active",true))
        }

    fun saveBankCards(context: Context,cards:List<BankCard>) {
        val array=JSONArray()
        cards.forEach { card -> array.put(JSONObject().apply {
            put("id",card.id);put("bankAccountId",card.bankAccountId);put("lastFourDigits",card.lastFourDigits)
            put("maskedCardNumber",card.maskedCardNumber);put("cardTitle",card.cardTitle);put("active",card.active)
        }) }
        writeValue(context,"bankCards",array.toString())
    }

    fun loadBankSmsRecords(context: Context): List<BankSmsRecord> =
        readArray(context,"bankSmsRecords") { item ->
            BankSmsRecord(
                id=item.optString("id"),fingerprint=item.optString("fingerprint"),sender=item.optString("sender"),
                bankId=item.optString("bankId").takeIf(String::isNotBlank),bankName=item.optString("bankName"),
                kind=runCatching { BankSmsKind.valueOf(item.optString("kind")) }.getOrDefault(BankSmsKind.UNKNOWN),
                amount=nullableLong(item,"amount"),
                amountUnit=runCatching { BankSmsUnit.valueOf(item.optString("amountUnit")) }.getOrDefault(BankSmsUnit.UNKNOWN),
                amountUnitSource=runCatching { BankSmsUnitSource.valueOf(item.optString("amountUnitSource")) }.getOrDefault(BankSmsUnitSource.UNKNOWN),
                direction=runCatching { BankSmsDirection.valueOf(item.optString("direction")) }.getOrElse {
                    when (runCatching { BankSmsKind.valueOf(item.optString("kind")) }.getOrDefault(BankSmsKind.UNKNOWN)) {
                        BankSmsKind.DEPOSIT, BankSmsKind.TRANSFER_IN -> BankSmsDirection.INFLOW
                        BankSmsKind.PURCHASE, BankSmsKind.WITHDRAWAL,
                        BankSmsKind.ATM_WITHDRAWAL, BankSmsKind.BANK_FEE -> BankSmsDirection.OUTFLOW
                        // Older parser versions guessed TRANSFER_OUT from the word "انتقال".
                        // Do not preserve that unsafe guess as an established direction.
                        else -> BankSmsDirection.UNKNOWN
                    }
                },
                transactionAt=nullableLong(item,"transactionAt"),receivedAt=item.optLong("receivedAt"),
                lastFourDigits=item.optString("lastFourDigits").takeIf(String::isNotBlank),
                maskedAccountNumber=item.optString("maskedAccountNumber").takeIf(String::isNotBlank),
                reference=item.optString("reference").takeIf(String::isNotBlank),
                reportedBalance=nullableLong(item,"reportedBalance"),availableBalance=nullableLong(item,"availableBalance"),
                blockedBalance=nullableLong(item,"blockedBalance"),
                confidence=runCatching { BankSmsConfidence.valueOf(item.optString("confidence")) }.getOrDefault(BankSmsConfidence.LOW),
                status=runCatching { BankSmsStatus.valueOf(item.optString("status")) }.getOrDefault(BankSmsStatus.PENDING),
                rawText=item.optString("rawText"),
                matchedBankAccountId=item.optString("matchedBankAccountId").takeIf(String::isNotBlank),
                linkedFinanceEntryId=item.optString("linkedFinanceEntryId").takeIf(String::isNotBlank),
                linkedTransferId=item.optString("linkedTransferId").takeIf(String::isNotBlank),
                reversalOfEntryId=item.optString("reversalOfEntryId").takeIf(String::isNotBlank),
                category=item.optString("category"),
                description=item.optString("description"),
                note=item.optString("note")
            )
        }

    fun saveBankSmsRecords(context: Context, records: List<BankSmsRecord>) {
        val array=JSONArray()
        records.forEach { record -> array.put(JSONObject().apply {
            put("id",record.id);put("fingerprint",record.fingerprint);put("sender",record.sender)
            put("bankId",record.bankId ?: JSONObject.NULL);put("bankName",record.bankName)
            put("kind",record.kind.name);put("amount",record.amount ?: JSONObject.NULL)
            put("amountUnit",record.amountUnit.name);put("amountUnitSource",record.amountUnitSource.name)
            put("direction",record.direction.name);put("transactionAt",record.transactionAt ?: JSONObject.NULL)
            put("receivedAt",record.receivedAt);put("lastFourDigits",record.lastFourDigits ?: JSONObject.NULL)
            put("maskedAccountNumber",record.maskedAccountNumber ?: JSONObject.NULL);put("reference",record.reference ?: JSONObject.NULL)
            put("reportedBalance",record.reportedBalance ?: JSONObject.NULL);put("availableBalance",record.availableBalance ?: JSONObject.NULL)
            put("blockedBalance",record.blockedBalance ?: JSONObject.NULL);put("confidence",record.confidence.name)
            put("status",record.status.name);put("rawText",record.rawText)
            put("matchedBankAccountId",record.matchedBankAccountId ?: JSONObject.NULL)
            put("linkedFinanceEntryId",record.linkedFinanceEntryId ?: JSONObject.NULL)
            put("linkedTransferId",record.linkedTransferId ?: JSONObject.NULL)
            put("reversalOfEntryId",record.reversalOfEntryId ?: JSONObject.NULL)
            put("category",record.category);put("description",record.description);put("note",record.note)
        }) }
        writeValue(context,"bankSmsRecords",array.toString())
    }

    fun loadBankBalanceHistory(context: Context): List<BankBalanceHistory> =
        readArray(context,"bankBalanceHistory") { item ->
            BankBalanceHistory(item.optString("id"),item.optString("bankAccountId"),
                nullableLong(item,"reportedBalance"),nullableLong(item,"availableBalance"),
                nullableLong(item,"blockedBalance"),item.optLong("observedAt"),
                item.optString("smsRecordId").takeIf(String::isNotBlank),item.optString("note"))
        }

    fun saveBankBalanceHistory(context: Context, history: List<BankBalanceHistory>) {
        val array=JSONArray()
        history.take(1000).forEach { row -> array.put(JSONObject().apply {
            put("id",row.id);put("bankAccountId",row.bankAccountId)
            put("reportedBalance",row.reportedBalance ?: JSONObject.NULL)
            put("availableBalance",row.availableBalance ?: JSONObject.NULL)
            put("blockedBalance",row.blockedBalance ?: JSONObject.NULL)
            put("observedAt",row.observedAt);put("smsRecordId",row.smsRecordId ?: JSONObject.NULL)
            put("note",row.note)
        }) }
        writeValue(context,"bankBalanceHistory",array.toString())
    }

    fun loadBankSmsSettings(context: Context): BankSmsSettings {
        val item=JSONObject(readValue(context,"bankSmsSettings"))
        if(item.length()==0) {
            val defaults=BankSmsSettings()
            saveBankSmsSettings(context,defaults)
            return defaults
        }
        return BankSmsSettings(item.optBoolean("inboxScanEnabled"),item.optBoolean("liveReceiveEnabled"),
            item.optLong("lastInboxScanAt"),item.optInt("lastInboxCount"))
    }

    fun saveBankSmsSettings(context: Context, settings: BankSmsSettings) {
        writeValue(context,"bankSmsSettings",JSONObject().apply {
            put("inboxScanEnabled",settings.inboxScanEnabled);put("liveReceiveEnabled",settings.liveReceiveEnabled)
            put("lastInboxScanAt",settings.lastInboxScanAt);put("lastInboxCount",settings.lastInboxCount)
        }.toString())
    }

    private fun nullableLong(item: JSONObject, key: String): Long? =
        if (!item.has(key) || item.isNull(key)) null else item.optLong(key)

    fun exportBackup(context: Context): String = JSONObject().apply {
        put("format","hesabkhane-backup"); put("version",4); put("createdAt",System.currentTimeMillis())
        listOf("entries","goals","accounts","transfers","installments","assets","budgets","recurring","bills","customCategories","bankProfiles","bankAccountLinks","bankCards","bankSmsRecords","bankBalanceHistory").forEach {
            put(it,JSONArray(readValue(context,it)))
        }
        put("userSettings",JSONObject(readValue(context,"userSettings")))
        put("bankSmsSettings",JSONObject(readValue(context,"bankSmsSettings")))
    }.toString()

    fun previewBackup(json:String):BackupPreview {
        val root=JSONObject(json)
        require(root.optString("format")=="hesabkhane-backup") { "فایل پشتیبان حساب‌خانه معتبر نیست." }
        require(root.optInt("version") in 1..4) { "نسخهٔ فایل پشتیبان پشتیبانی نمی‌شود." }
        val required=listOf("entries","goals","accounts","transfers","installments","assets")
        val arrays=required.associateWith { key ->
            root.optJSONArray(key) ?: throw IllegalArgumentException("بخش «$key» در پشتیبان وجود ندارد.")
        }
        fun validateIds(section:String,array:JSONArray) {
            val seen=mutableSetOf<String>()
            for(index in 0 until array.length()) {
                val id=array.getJSONObject(index).optString("id")
                require(id.isNotBlank() && seen.add(id)) { "شناسهٔ تکراری یا خالی در بخش $section وجود دارد." }
            }
        }
        val accounts=arrays.getValue("accounts")
        require(accounts.length()>0) { "پشتیبان باید دست‌کم یک حساب داشته باشد." }
        validateIds("حساب‌ها",accounts)
        val accountIds=mutableSetOf<String>()
        for(index in 0 until accounts.length()) {
            val item=accounts.getJSONObject(index)
            val id=item.optString("id")
            accountIds.add(id)
            require(item.optString("name").isNotBlank() && item.optString("type").isNotBlank() &&
                item.optLong("openingBalance")>=0L && item.optLong("createdAt",0L)>=0L) {
                "اطلاعات یکی از حساب‌ها نامعتبر است."
            }
        }
        val entries=arrays.getValue("entries")
        validateIds("تراکنش‌ها",entries)
        for(index in 0 until entries.length()) {
            val item=entries.getJSONObject(index)
            require(item.optString("title").isNotBlank() && item.optString("category").isNotBlank() &&
                item.optLong("amount")>0L && item.optLong("createdAt")>0L &&
                accountIds.contains(item.optString("accountId","cash-default"))) {
                "اطلاعات یکی از تراکنش‌ها نامعتبر است."
            }
            val planId=item.optString("installmentPlanId")
            require(item.isNull("installmentPlanId") || planId.isBlank() ||
                arrays.getValue("installments").let { installmentArray ->
                    (0 until installmentArray.length()).any { installmentArray.optJSONObject(it)?.optString("id")==planId }
                }) { "یک پرداخت به برنامهٔ اقساط ناموجود متصل است." }
        }
        val transfers=arrays.getValue("transfers")
        validateIds("انتقال‌ها",transfers)
        for(index in 0 until transfers.length()) {
            val item=transfers.getJSONObject(index)
            val from=item.optString("fromAccountId")
            val to=item.optString("toAccountId")
            require(item.optLong("amount")>0L && item.optLong("createdAt")>0L &&
                from.isNotBlank() && to.isNotBlank() && from!=to &&
                (accountIds.contains(from)||from.startsWith("saving:")) &&
                (accountIds.contains(to)||to.startsWith("saving:"))) {
                "اطلاعات یکی از انتقال‌ها نامعتبر است."
            }
        }
        val installments=arrays.getValue("installments")
        validateIds("اقساط",installments)
        for(index in 0 until installments.length()) {
            val item=installments.getJSONObject(index)
            val total=item.optLong("totalAmount")
            val periods=item.optInt("totalPeriods")
            require(item.optString("title").isNotBlank() && total>0L &&
                item.optLong("installmentAmount")>0L && periods>0 &&
                item.optInt("paidPeriods") in 0..periods &&
                item.optLong("paidAmount",0L) in 0L..total &&
                item.optLong("nextDueAt")>0L &&
                accountIds.contains(item.optString("accountId","cash-default"))) {
                "اطلاعات یکی از برنامه‌های اقساط نامعتبر است."
            }
        }
        val goals=arrays.getValue("goals")
        validateIds("هدف‌های پس‌انداز",goals)
        for(index in 0 until goals.length()) {
            val item=goals.getJSONObject(index)
            require(item.optString("title").isNotBlank() && item.optLong("targetAmount")>0L &&
                item.optLong("savedAmount") in 0L..item.optLong("targetAmount")) {
                "اطلاعات یکی از هدف‌های پس‌انداز نامعتبر است."
            }
        }
        val assets=arrays.getValue("assets")
        validateIds("دارایی‌ها",assets)
        for(index in 0 until assets.length()) {
            val item=assets.getJSONObject(index)
            require(item.optString("title").isNotBlank() && item.optLong("estimatedValue")>=0L) {
                "اطلاعات یکی از دارایی‌ها نامعتبر است."
            }
        }
        val budgets=root.optJSONArray("budgets") ?: JSONArray()
        validateIds("بودجه‌ها",budgets)
        val seenBudgets=mutableSetOf<String>()
        for(index in 0 until budgets.length()) {
            val item=budgets.getJSONObject(index)
            val category=item.optString("category").trim().lowercase()
            require(category.isNotBlank() && item.optLong("monthlyLimit")>0L && seenBudgets.add(category)) {
                "یکی از بودجه‌ها تکراری یا نامعتبر است."
            }
        }
        val recurring=root.optJSONArray("recurring") ?: JSONArray()
        validateIds("تراکنش‌های تکرارشونده",recurring)
        for(index in 0 until recurring.length()) {
            val item=recurring.getJSONObject(index)
            require(item.optString("title").isNotBlank() && item.optString("category").isNotBlank() &&
                item.optLong("amount")>0L && item.optInt("intervalDays") in 1..365 &&
                item.optLong("nextDueAt")>0L && accountIds.contains(item.optString("accountId","cash-default"))) {
                "اطلاعات تراکنش تکرارشونده نامعتبر است."
            }
        }
        val bills=root.optJSONArray("bills") ?: JSONArray()
        validateIds("یادآورهای قبض",bills)
        for(index in 0 until bills.length()) {
            val item=bills.getJSONObject(index)
            require(item.optString("title").isNotBlank() && item.optString("category").isNotBlank() &&
                item.optLong("amount")>=0L && item.optLong("dueAt")>0L &&
                accountIds.contains(item.optString("accountId","cash-default"))) {
                "اطلاعات یادآور قبض نامعتبر است."
            }
        }
        val categories=root.optJSONArray("customCategories") ?: JSONArray()
        val categoryNames=mutableSetOf<String>()
        for(index in 0 until categories.length()) {
            val name=categories.optString(index).trim()
            require(name.isNotBlank() && categoryNames.add(name.lowercase())) {
                "دسته‌بندی سفارشی خالی یا تکراری است."
            }
        }
        val bankProfiles=root.optJSONArray("bankProfiles") ?: JSONArray()
        validateIds("بانک‌ها",bankProfiles)
        val bankIds=mutableSetOf<String>()
        for(index in 0 until bankProfiles.length()) {
            val item=bankProfiles.getJSONObject(index)
            require(item.optString("bankName").isNotBlank() && bankIds.add(item.optString("id"))) {
                "اطلاعات یکی از بانک‌ها نامعتبر است."
            }
        }
        val bankLinks=root.optJSONArray("bankAccountLinks") ?: JSONArray()
        validateIds("حساب‌های بانکی متصل",bankLinks)
        val bankLinkIds=mutableSetOf<String>()
        val mappedFinanceAccounts=mutableSetOf<String>()
        for(index in 0 until bankLinks.length()) {
            val item=bankLinks.getJSONObject(index)
            val bankId=item.optString("bankId")
            val financeId=item.optString("financeAccountId")
            require(bankIds.contains(bankId) && accountIds.contains(financeId) &&
                item.optString("accountTitle").isNotBlank() && bankLinkIds.add(item.optString("id")) &&
                mappedFinanceAccounts.add(financeId) &&
                nullableLong(item,"reportedBankBalance")?.let{it>=0L} != false &&
                nullableLong(item,"availableBalance")?.let{it>=0L} != false &&
                nullableLong(item,"blockedBalance")?.let{it>=0L} != false) {
                "پیوند یکی از حساب‌های بانکی نامعتبر یا تکراری است."
            }
        }
        val bankCards=root.optJSONArray("bankCards") ?: JSONArray()
        validateIds("کارت‌های بانکی",bankCards)
        val cardKeys=mutableSetOf<String>()
        for(index in 0 until bankCards.length()) {
            val item=bankCards.getJSONObject(index)
            val linkId=item.optString("bankAccountId")
            val lastFour=item.optString("lastFourDigits")
            require(bankLinkIds.contains(linkId) && lastFour.matches(Regex("[0-9]{4}")) &&
                item.optString("cardTitle").isNotBlank() && cardKeys.add(linkId + ":" + lastFour)) {
                "کارت بانکی نامعتبر است؛ فقط چهار رقم آخر باید ذخیره شود."
            }
        }
        val bankSms=root.optJSONArray("bankSmsRecords") ?: JSONArray()
        validateIds("پیامک‌های بانکی",bankSms)
        val knownEntryIds=(0 until entries.length()).mapNotNull{entries.optJSONObject(it)?.optString("id")}.toSet()
        for(index in 0 until bankSms.length()) {
            val item=bankSms.getJSONObject(index)
            val kind=runCatching{BankSmsKind.valueOf(item.optString("kind"))}.getOrDefault(BankSmsKind.UNKNOWN)
            val status=runCatching{BankSmsStatus.valueOf(item.optString("status"))}.getOrDefault(BankSmsStatus.SUSPICIOUS)
            val matched=item.optString("matchedBankAccountId")
            val lastFour=item.optString("lastFourDigits")
            val bankId=item.optString("bankId")
            require(item.optString("fingerprint").isNotBlank() && item.optLong("receivedAt")>0L &&
                (matched.isBlank()||bankLinkIds.contains(matched)) &&
                (bankId.isBlank()||bankIds.contains(bankId)) &&
                (lastFour.isBlank()||lastFour.matches(Regex("[0-9]{4}"))) &&
                (kind!=BankSmsKind.SECURITY_CODE||item.optString("rawText").isBlank()) &&
                (item.isNull("linkedFinanceEntryId")||item.optString("linkedFinanceEntryId").isBlank()||
                    knownEntryIds.contains(item.optString("linkedFinanceEntryId"))) &&
                !(status==BankSmsStatus.REGISTERED && kind in setOf(BankSmsKind.FAILED,BankSmsKind.SECURITY_CODE,BankSmsKind.UNKNOWN))) {
                "رکورد یکی از پیامک‌های بانکی نامعتبر است."
            }
        }
        val balanceHistory=root.optJSONArray("bankBalanceHistory") ?: JSONArray()
        validateIds("سوابق موجودی بانکی",balanceHistory)
        for(index in 0 until balanceHistory.length()) {
            val item=balanceHistory.getJSONObject(index)
            require(bankLinkIds.contains(item.optString("bankAccountId")) && item.optLong("observedAt")>0L) {
                "سابقهٔ موجودی به حساب بانکی معتبری متصل نیست."
            }
        }
        val smsSettings=root.optJSONObject("bankSmsSettings") ?: JSONObject()
        require(smsSettings.optLong("lastInboxScanAt",0L)>=0L && smsSettings.optInt("lastInboxCount",0)>=0) {
            "تنظیمات دستیار پیامک معتبر نیست."
        }
        val settings=root.optJSONObject("userSettings") ?: JSONObject()
        require(settings.optString("currencyUnit","toman") in listOf("toman","rial")) {
            "واحد پول پشتیبان نامعتبر است."
        }
        return BackupPreview(
            createdAt=root.optLong("createdAt",System.currentTimeMillis()),
            accountCount=accounts.length(),
            entryCount=entries.length(),
            goalCount=goals.length(),
            transferCount=transfers.length(),
            installmentCount=installments.length(),
            assetCount=assets.length(),
            budgetCount=budgets.length(),
            recurringCount=recurring.length(),
            billCount=bills.length(),
            customCategoryCount=categories.length(),
            bankCount=(root.optJSONArray("bankProfiles")?.length() ?: 0),
            bankAccountCount=(root.optJSONArray("bankAccountLinks")?.length() ?: 0),
            bankCardCount=(root.optJSONArray("bankCards")?.length() ?: 0),
            bankSmsCount=(root.optJSONArray("bankSmsRecords")?.length() ?: 0)
        )
    }

    fun importBackup(context:Context,json:String) {
        previewBackup(json)
        val root=JSONObject(json)
        val keys=listOf("entries","goals","accounts","transfers","installments","assets","budgets","recurring","bills","customCategories","bankProfiles","bankAccountLinks","bankCards","bankSmsRecords","bankBalanceHistory")
        val values=keys.associateWith { root.optJSONArray(it)?.toString() ?: "[]" }.toMutableMap()
        values["userSettings"]=root.optJSONObject("userSettings")?.toString() ?: "{}"
        values["bankSmsSettings"]=root.optJSONObject("bankSmsSettings")?.toString() ?: "{}"
        writeValues(context,values)
    }

    private fun <T> readArray(context: Context, key: String, mapper: (JSONObject) -> T): List<T> {
        val raw = readValue(context, key)
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    add(mapper(array.getJSONObject(index)))
                }
            }
        } catch (error: Exception) {
            throw IllegalStateException(
                "Local data section '$key' could not be decoded. Stored data was preserved.",
                error
            )
        }
    }

    private fun readValue(context: Context, key: String): String {
        val preferences = prefs(context)
        val secureKey = ENCRYPTED_PREFIX + key
        preferences.getString(secureKey, null)?.let { return decryptValue(it) }

        // One-time migration: encrypt any data written by versions before 0.5.0.
        val defaultValue = if (key == "userSettings" || key == "bankSmsSettings") "{}" else "[]"
        val legacyValue = preferences.getString(key, defaultValue) ?: defaultValue
        val migrated = preferences.edit()
            .putString(secureKey, encryptValue(legacyValue))
            .remove(key)
        check(migrated.commit()) { "ذخیره‌سازی امن اطلاعات ناموفق بود." }
        return legacyValue
    }

    private fun writeValue(context: Context, key: String, value: String) {
        writeValues(context, mapOf(key to value))
    }

    private fun writeValues(context: Context, values: Map<String, String>) {
        val editor = prefs(context).edit()
        values.forEach { (key, value) ->
            editor.putString(ENCRYPTED_PREFIX + key, encryptValue(value))
            editor.remove(key)
        }
        check(editor.commit()) { "ذخیره‌سازی امن اطلاعات ناموفق بود." }
    }


    /**
     * Persists linked financial records in one SharedPreferences commit.
     * Each value is encrypted before the editor is committed, so an interrupted
     * multi-record operation cannot leave only half of its logical state written.
     */
    fun saveGoalsAndTransfers(
        context: Context,
        goals: List<SavingGoal>,
        transfers: List<AccountTransfer>
    ) = writeValues(context, mapOf(
        "goals" to goalsJson(goals),
        "transfers" to transfersJson(transfers)
    ))

    private fun goalsJson(goals: List<SavingGoal>): String = JSONArray().apply {
        goals.forEach { goal ->
            put(JSONObject().apply {
                put("id", goal.id)
                put("title", goal.title)
                put("targetAmount", goal.targetAmount)
                put("savedAmount", goal.savedAmount)
                put("accountId", goal.accountId)
            })
        }
    }.toString()

    fun saveEntriesAndInstallments(
        context: Context,
        entries: List<FinanceEntry>,
        plans: List<InstallmentPlan>
    ) = writeValues(context, mapOf(
        "entries" to entriesJson(entries),
        "installments" to installmentsJson(plans)
    ))

    fun saveEntriesAndRecurring(
        context: Context,
        entries: List<FinanceEntry>,
        rules: List<RecurringTransaction>
    ) = writeValues(context, mapOf(
        "entries" to entriesJson(entries),
        "recurring" to recurringJson(rules)
    ))

    fun saveEntriesAndBills(
        context: Context,
        entries: List<FinanceEntry>,
        bills: List<BillReminder>
    ) = writeValues(context, mapOf(
        "entries" to entriesJson(entries),
        "bills" to billsJson(bills)
    ))

    fun saveEntriesAndBankSmsRecords(
        context: Context,
        entries: List<FinanceEntry>,
        records: List<BankSmsRecord>
    ) = writeValues(context, mapOf(
        "entries" to entriesJson(entries),
        "bankSmsRecords" to bankSmsRecordsJson(records)
    ))

    fun saveTransfersAndBankSmsRecords(
        context: Context,
        transfers: List<AccountTransfer>,
        records: List<BankSmsRecord>
    ) = writeValues(context, mapOf(
        "transfers" to transfersJson(transfers),
        "bankSmsRecords" to bankSmsRecordsJson(records)
    ))

    fun saveEntriesAndBankAccountLinks(
        context: Context,
        entries: List<FinanceEntry>,
        links: List<BankAccountLink>
    ) = writeValues(context, mapOf(
        "entries" to entriesJson(entries),
        "bankAccountLinks" to bankAccountLinksJson(links)
    ))

    fun saveBankReconciliationState(
        context: Context,
        links: List<BankAccountLink>,
        history: List<BankBalanceHistory>,
        records: List<BankSmsRecord>
    ) = writeValues(context, mapOf(
        "bankAccountLinks" to bankAccountLinksJson(links),
        "bankBalanceHistory" to bankBalanceHistoryJson(history),
        "bankSmsRecords" to bankSmsRecordsJson(records)
    ))

    private fun entriesJson(entries: List<FinanceEntry>): String = JSONArray().apply {
        entries.forEach { entry ->
            put(JSONObject().apply {
                put("id", entry.id)
                put("title", entry.title)
                put("amount", entry.amount)
                put("income", entry.isIncome)
                put("category", entry.category)
                put("createdAt", entry.createdAt)
                put("accountId", entry.accountId)
                put("installmentPlanId", entry.installmentPlanId)
                put("note", entry.note)
            })
        }
    }.toString()

    private fun installmentsJson(plans: List<InstallmentPlan>): String = JSONArray().apply {
        plans.forEach { plan ->
            put(JSONObject().apply {
                put("id", plan.id)
                put("title", plan.title)
                put("totalAmount", plan.totalAmount)
                put("installmentAmount", plan.installmentAmount)
                put("totalPeriods", plan.totalPeriods)
                put("paidPeriods", plan.paidPeriods)
                put("nextDueAt", plan.nextDueAt)
                put("note", plan.note)
                put("accountId", plan.accountId)
                put("paidAmount", plan.paidAmount)
            })
        }
    }.toString()

    private fun recurringJson(rules: List<RecurringTransaction>): String = JSONArray().apply {
        rules.forEach { rule ->
            put(JSONObject().apply {
                put("id", rule.id)
                put("title", rule.title)
                put("amount", rule.amount)
                put("income", rule.isIncome)
                put("category", rule.category)
                put("accountId", rule.accountId)
                put("intervalDays", rule.intervalDays)
                put("nextDueAt", rule.nextDueAt)
                put("active", rule.active)
            })
        }
    }.toString()

    private fun billsJson(bills: List<BillReminder>): String = JSONArray().apply {
        bills.forEach { bill ->
            put(JSONObject().apply {
                put("id", bill.id)
                put("title", bill.title)
                put("amount", bill.amount)
                put("dueAt", bill.dueAt)
                put("accountId", bill.accountId)
                put("category", bill.category)
                put("repeatMonthly", bill.repeatMonthly)
                put("paid", bill.paid)
                put("snoozedUntil", bill.snoozedUntil)
            })
        }
    }.toString()

    private fun transfersJson(transfers: List<AccountTransfer>): String = JSONArray().apply {
        transfers.forEach { transfer ->
            put(JSONObject().apply {
                put("id", transfer.id)
                put("fromAccountId", transfer.fromAccountId)
                put("toAccountId", transfer.toAccountId)
                put("amount", transfer.amount)
                put("note", transfer.note)
                put("createdAt", transfer.createdAt)
            })
        }
    }.toString()

    private fun bankAccountLinksJson(links: List<BankAccountLink>): String = JSONArray().apply {
        links.forEach { link ->
            put(JSONObject().apply {
                put("id", link.id)
                put("bankId", link.bankId)
                put("financeAccountId", link.financeAccountId)
                put("accountTitle", link.accountTitle)
                put("maskedAccountNumber", link.maskedAccountNumber)
                put("reportedBankBalance", link.reportedBankBalance ?: JSONObject.NULL)
                put("availableBalance", link.availableBalance ?: JSONObject.NULL)
                put("blockedBalance", link.blockedBalance ?: JSONObject.NULL)
                put("lastReconciledAt", link.lastReconciledAt ?: JSONObject.NULL)
            })
        }
    }.toString()

    private fun bankBalanceHistoryJson(history: List<BankBalanceHistory>): String = JSONArray().apply {
        history.take(1000).forEach { row ->
            put(JSONObject().apply {
                put("id", row.id)
                put("bankAccountId", row.bankAccountId)
                put("reportedBalance", row.reportedBalance ?: JSONObject.NULL)
                put("availableBalance", row.availableBalance ?: JSONObject.NULL)
                put("blockedBalance", row.blockedBalance ?: JSONObject.NULL)
                put("observedAt", row.observedAt)
                put("smsRecordId", row.smsRecordId ?: JSONObject.NULL)
                put("note", row.note)
            })
        }
    }.toString()

    private fun bankSmsRecordsJson(records: List<BankSmsRecord>): String = JSONArray().apply {
        records.forEach { record ->
            put(JSONObject().apply {
                put("id", record.id)
                put("fingerprint", record.fingerprint)
                put("sender", record.sender)
                put("bankId", record.bankId ?: JSONObject.NULL)
                put("bankName", record.bankName)
                put("kind", record.kind.name)
                put("amount", record.amount ?: JSONObject.NULL)
                put("amountUnit", record.amountUnit.name)
                put("amountUnitSource", record.amountUnitSource.name)
                put("direction", record.direction.name)
                put("transactionAt", record.transactionAt ?: JSONObject.NULL)
                put("receivedAt", record.receivedAt)
                put("lastFourDigits", record.lastFourDigits ?: JSONObject.NULL)
                put("maskedAccountNumber", record.maskedAccountNumber ?: JSONObject.NULL)
                put("reference", record.reference ?: JSONObject.NULL)
                put("reportedBalance", record.reportedBalance ?: JSONObject.NULL)
                put("availableBalance", record.availableBalance ?: JSONObject.NULL)
                put("blockedBalance", record.blockedBalance ?: JSONObject.NULL)
                put("confidence", record.confidence.name)
                put("status", record.status.name)
                put("rawText", record.rawText)
                put("matchedBankAccountId", record.matchedBankAccountId ?: JSONObject.NULL)
                put("linkedFinanceEntryId", record.linkedFinanceEntryId ?: JSONObject.NULL)
                put("linkedTransferId", record.linkedTransferId ?: JSONObject.NULL)
                put("reversalOfEntryId", record.reversalOfEntryId ?: JSONObject.NULL)
                put("category", record.category)
                put("description", record.description)
                put("note", record.note)
            })
        }
    }.toString()

    private fun encryptValue(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val payload = cipher.iv + encrypted
        return ENCRYPTED_FORMAT + Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    private fun decryptValue(value: String): String {
        require(value.startsWith(ENCRYPTED_FORMAT)) { "قالب دادهٔ رمزگذاری‌شده معتبر نیست." }
        val payload = Base64.decode(value.removePrefix(ENCRYPTED_FORMAT), Base64.NO_WRAP)
        require(payload.size >= GCM_IV_BYTES + 16) { "دادهٔ رمزگذاری‌شده ناقص است." }
        val iv = payload.copyOfRange(0, GCM_IV_BYTES)
        val ciphertext = payload.copyOfRange(GCM_IV_BYTES, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getExistingKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setUserAuthenticationRequired(false)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun getExistingKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            ?: error("کلید امن داده‌های حساب‌خانه در این دستگاه پیدا نشد.")
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
