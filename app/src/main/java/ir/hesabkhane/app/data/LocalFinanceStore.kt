package ir.hesabkhane.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object LocalFinanceStore {
    private const val PREFS = "hesabkhane_local"

    fun loadEntries(context: Context): List<FinanceEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("entries", "[]") ?: "[]"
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
                            createdAt = item.optLong("createdAt")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveEntries(context: Context, entries: List<FinanceEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("title", entry.title)
                    put("amount", entry.amount)
                    put("income", entry.isIncome)
                    put("category", entry.category)
                    put("createdAt", entry.createdAt)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("entries", array.toString()).apply()
    }

    fun loadGoals(context: Context): List<SavingGoal> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("goals", "[]") ?: "[]"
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
                            savedAmount = item.optLong("savedAmount")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveGoals(context: Context, goals: List<SavingGoal>) {
        val array = JSONArray()
        goals.forEach { goal ->
            array.put(
                JSONObject().apply {
                    put("id", goal.id)
                    put("title", goal.title)
                    put("targetAmount", goal.targetAmount)
                    put("savedAmount", goal.savedAmount)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("goals", array.toString()).apply()
    }
}
