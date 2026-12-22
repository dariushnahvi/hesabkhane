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

    fun exportBackup(context: Context): String = JSONObject().apply {
        put("format","hesabkhane-backup"); put("version",2); put("createdAt",System.currentTimeMillis())
        listOf("entries","goals","accounts","transfers","installments","assets","budgets").forEach {
            put(it,JSONArray(readValue(context,it)))
        }
    }.toString()

    fun previewBackup(json:String):BackupPreview {
        val root=JSONObject(json)
        require(root.optString("format")=="hesabkhane-backup") { "فایل پشتیبان حساب‌خانه معتبر نیست." }
        require(root.optInt("version") in 1..2) { "نسخهٔ فایل پشتیبان پشتیبانی نمی‌شود." }
        val required=listOf("entries","goals","accounts","transfers","installments","assets")
        val arrays=required.associateWith { key ->
            root.optJSONArray(key) ?: throw IllegalArgumentException("بخش «$key» در پشتیبان وجود ندارد.")
        }
        val accounts=arrays.getValue("accounts")
        require(accounts.length()>0) { "پشتیبان باید دست‌کم یک حساب داشته باشد." }
        val accountIds=mutableSetOf<String>()
        for(i in 0 until accounts.length()) {
            val item=accounts.getJSONObject(i); val id=item.optString("id")
            require(id.isNotBlank() && accountIds.add(id) && item.optString("name").isNotBlank() &&
                item.optLong("openingBalance")>=0L) { "اطلاعات یکی از حساب‌ها نامعتبر است." }
        }
        val entryIds=mutableSetOf<String>()
        for(i in 0 until arrays.getValue("entries").length()) {
            val item=arrays.getValue("entries").getJSONObject(i)
            require(item.optString("id").isNotBlank() && entryIds.add(item.optString("id")) &&
                item.optString("title").isNotBlank() && item.optLong("amount")>0L &&
                accountIds.contains(item.optString("accountId","cash-default"))) { "اطلاعات یکی از تراکنش‌ها نامعتبر است." }
        }
        for(i in 0 until arrays.getValue("transfers").length()) {
            val item=arrays.getValue("transfers").getJSONObject(i)
            val from=item.optString("fromAccountId"); val to=item.optString("toAccountId")
            require(item.optLong("amount")>0L &&
                (accountIds.contains(from)||from.startsWith("saving:")) &&
                (accountIds.contains(to)||to.startsWith("saving:"))) { "اطلاعات یکی از انتقال‌ها نامعتبر است." }
        }
        for(i in 0 until arrays.getValue("installments").length()) {
            val item=arrays.getValue("installments").getJSONObject(i)
            require(item.optString("id").isNotBlank() && item.optString("title").isNotBlank() &&
                item.optLong("totalAmount")>0L && item.optInt("totalPeriods")>0 &&
                item.optLong("paidAmount",0L) in 0L..item.optLong("totalAmount") &&
                accountIds.contains(item.optString("accountId","cash-default"))) {
                "اطلاعات یکی از برنامه‌های اقساط نامعتبر است."
            }
        }
        for(key in listOf("goals","assets")) for(i in 0 until arrays.getValue(key).length()) {
            val item=arrays.getValue(key).getJSONObject(i)
            require(item.optString("id").isNotBlank() && item.optString("title").isNotBlank()) { "اطلاعات بخش $key ناقص است." }
            if(key=="goals") require(item.optLong("targetAmount")>0L &&
                item.optLong("savedAmount") in 0L..item.optLong("targetAmount")) { "مبلغ یکی از هدف‌ها نامعتبر است." }
            if(key=="assets") require(item.optLong("estimatedValue")>=0L) { "ارزش یکی از دارایی‌ها نامعتبر است." }
        }
        val budgets=root.optJSONArray("budgets") ?: JSONArray()
        val seen=mutableSetOf<String>()
        for(i in 0 until budgets.length()) {
            val item=budgets.getJSONObject(i); val category=item.optString("category").trim().lowercase()
            require(category.isNotBlank() && item.optLong("monthlyLimit")>0L && seen.add(category)) {
                "یکی از بودجه‌ها تکراری یا نامعتبر است."
            }
        }
        return BackupPreview(root.optLong("createdAt",System.currentTimeMillis()),accounts.length(),
            arrays.getValue("entries").length(),arrays.getValue("goals").length(),
            arrays.getValue("transfers").length(),arrays.getValue("installments").length(),
            arrays.getValue("assets").length(),budgets.length())
    }

    fun importBackup(context:Context,json:String) {
        previewBackup(json)
        val root=JSONObject(json)
        val keys=listOf("entries","goals","accounts","transfers","installments","assets","budgets")
        writeValues(context,keys.associateWith { root.optJSONArray(it)?.toString() ?: "[]" })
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
