package ir.hesabkhane.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object LocalFinanceStore {
    private const val PREFS = "hesabkhane_local"

    fun loadEntries(context: Context): List<FinanceEntry> {
        val raw = prefs(context).getString("entries", "[]") ?: "[]"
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
                            accountId = item.optString("accountId", "cash-default")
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
            })
        }
        prefs(context).edit().putString("entries", array.toString()).apply()
    }

    fun loadGoals(context: Context): List<SavingGoal> {
        val raw = prefs(context).getString("goals", "[]") ?: "[]"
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
        prefs(context).edit().putString("goals", array.toString()).apply()
    }

    fun loadAccounts(context: Context): List<FinanceAccount> {
        val raw = prefs(context).getString("accounts", "[]") ?: "[]"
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
        prefs(context).edit().putString("accounts", array.toString()).apply()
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
        prefs(context).edit().putString("transfers", array.toString()).apply()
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
                note = item.optString("note")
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
            })
        }
        prefs(context).edit().putString("installments", array.toString()).apply()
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
        prefs(context).edit().putString("assets", array.toString()).apply()
    }

    fun exportBackup(context: Context): String {
        val p = prefs(context)
        return JSONObject().apply {
            put("format", "hesabkhane-backup")
            put("version", 1)
            put("createdAt", System.currentTimeMillis())
            put("entries", JSONArray(p.getString("entries", "[]")))
            put("goals", JSONArray(p.getString("goals", "[]")))
            put("accounts", JSONArray(p.getString("accounts", "[]")))
            put("transfers", JSONArray(p.getString("transfers", "[]")))
            put("installments", JSONArray(p.getString("installments", "[]")))
            put("assets", JSONArray(p.getString("assets", "[]")))
        }.toString()
    }

    fun importBackup(context: Context, json: String) {
        val root = JSONObject(json)
        require(root.optString("format") == "hesabkhane-backup") {
            "فایل پشتیبان حساب‌خانه معتبر نیست."
        }
        require(root.optInt("version") == 1) {
            "نسخهٔ فایل پشتیبان پشتیبانی نمی‌شود."
        }
        val editor = prefs(context).edit()
        listOf("entries", "goals", "accounts", "transfers", "installments", "assets").forEach { key ->
            editor.putString(key, root.optJSONArray(key)?.toString() ?: "[]")
        }
        editor.apply()
    }

    private fun <T> readArray(context: Context, key: String, mapper: (JSONObject) -> T): List<T> {
        val raw = prefs(context).getString(key, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    add(mapper(array.getJSONObject(index)))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
