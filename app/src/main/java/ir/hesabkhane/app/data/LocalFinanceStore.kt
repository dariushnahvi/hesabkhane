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
        return runCatching {
            val array = JSONArray(raw)
            buildList {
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
                                else item.optString("installmentPlanId").takeIf(String::isNotBlank)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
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
            })
        }
        writeValue(context, "entries", array.toString())
    }

    fun loadGoals(context: Context): List<SavingGoal> {
        val raw = readValue(context, "goals")
        return runCatching {
            val array = JSONArray(raw)
            buildList {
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
        }.getOrDefault(emptyList())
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
        val loaded = runCatching {
            val array = JSONArray(raw)
            buildList {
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
        }.getOrDefault(emptyList())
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

    fun loadCustomCategories(context:Context):List<String> = runCatching {
        val array=JSONArray(readValue(context,"customCategories"))
        buildList { for(i in 0 until array.length()) add(array.optString(i)) }.filter{it.isNotBlank()}.distinct()
    }.getOrDefault(emptyList())

    fun saveCustomCategories(context:Context,categories:List<String>) {
        val array=JSONArray()
        categories.map{it.trim()}.filter{it.isNotBlank()}.distinct().forEach(array::put)
        writeValue(context,"customCategories",array.toString())
    }

    fun loadUserSettings(context:Context):UserSettings {
        val item=runCatching { JSONObject(readValue(context,"userSettings")) }.getOrNull()
        if(item==null) {
            val defaults=UserSettings()
            saveUserSettings(context,defaults)
            return defaults
        }
        return UserSettings(
            currencyUnit=item.optString("currencyUnit","toman"),
            usePersianCalendar=item.optBoolean("usePersianCalendar",true),
            hideAmounts=item.optBoolean("hideAmounts",false)
        )
    }

    fun saveUserSettings(context:Context,settings:UserSettings) {
        val item=JSONObject().apply {
            put("currencyUnit",settings.currencyUnit)
            put("usePersianCalendar",settings.usePersianCalendar)
            put("hideAmounts",settings.hideAmounts)
        }
        writeValue(context,"userSettings",item.toString())
    }

    fun exportBackup(context: Context): String = JSONObject().apply {
        put("format","hesabkhane-backup"); put("version",3); put("createdAt",System.currentTimeMillis())
        listOf("entries","goals","accounts","transfers","installments","assets","budgets","recurring","bills","customCategories").forEach {
            put(it,JSONArray(readValue(context,it)))
        }
        put("userSettings",JSONObject(readValue(context,"userSettings")))
    }.toString()

    fun previewBackup(json:String):BackupPreview {
        val root=JSONObject(json)
        require(root.optString("format")=="hesabkhane-backup") { "فایل پشتیبان حساب‌خانه معتبر نیست." }
        require(root.optInt("version") in 1..3) { "نسخهٔ فایل پشتیبان پشتیبانی نمی‌شود." }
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
                item.optLong("savedAmount") in 0L..item.optLong("targetAmount") &&
                accountIds.contains(item.optString("accountId","cash-default"))) {
                "اطلاعات یکی از هدف‌های پس‌انداز نامعتبر است."
            }
        }
        val assets=arrays.getValue("assets")
        validateIds("دارایی‌ها",assets)
        for(index in 0 until assets.length()) {
            val item=assets.getJSONObject(index)
            require(item.optString("title").isNotBlank() && item.optString("kind").isNotBlank() &&
                item.optString("quantity").isNotBlank() && item.optLong("estimatedValue")>=0L) {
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
            customCategoryCount=categories.length()
        )
    }

    fun importBackup(context:Context,json:String) {
        previewBackup(json)
        val root=JSONObject(json)
        val keys=listOf("entries","goals","accounts","transfers","installments","assets","budgets","recurring","bills","customCategories")
        val values=keys.associateWith { root.optJSONArray(it)?.toString() ?: "[]" }.toMutableMap()
        values["userSettings"]=root.optJSONObject("userSettings")?.toString() ?: "{}"
        writeValues(context,values)
    }

    private fun <T> readArray(context: Context, key: String, mapper: (JSONObject) -> T): List<T> {
        val raw = readValue(context, key)
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    add(mapper(array.getJSONObject(index)))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun readValue(context: Context, key: String): String {
        val preferences = prefs(context)
        val secureKey = ENCRYPTED_PREFIX + key
        preferences.getString(secureKey, null)?.let { return decryptValue(it) }

        // One-time migration: encrypt any data written by versions before 0.5.0.
        val legacyValue = preferences.getString(key, "[]") ?: "[]"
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
