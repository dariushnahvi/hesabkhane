package ir.hesabkhane.app.data

data class FinanceEntry(
    val id: String,
    val title: String,
    val amount: Long,
    val isIncome: Boolean,
    val category: String,
    val createdAt: Long
)

data class SavingGoal(
    val id: String,
    val title: String,
    val targetAmount: Long,
    val savedAmount: Long
)
