package ir.hesabkhane.app.data

data class FinanceEntry(
    val id: String,
    val title: String,
    val amount: Long,
    val isIncome: Boolean,
    val category: String,
    val createdAt: Long,
    val accountId: String = "cash-default",
    val installmentPlanId: String? = null,
    val note: String = ""
)

data class SavingGoal(
    val id: String,
    val title: String,
    val targetAmount: Long,
    val savedAmount: Long,
    val accountId: String = "cash-default"
)

data class FinanceAccount(
    val id: String,
    val name: String,
    val type: String,
    val openingBalance: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

data class AccountTransfer(
    val id: String,
    val fromAccountId: String,
    val toAccountId: String,
    val amount: Long,
    val note: String,
    val createdAt: Long
)

data class InstallmentPlan(
    val id: String,
    val title: String,
    val totalAmount: Long,
    val installmentAmount: Long,
    val totalPeriods: Int,
    val paidPeriods: Int,
    val nextDueAt: Long,
    val note: String = "",
    val accountId: String = "cash-default",
    val paidAmount: Long = installmentPaidAmount(totalAmount, installmentAmount, paidPeriods)
)

fun installmentPaidAmount(totalAmount: Long, installmentAmount: Long, paidPeriods: Int): Long {
    if (totalAmount <= 0L || installmentAmount <= 0L || paidPeriods <= 0) return 0L
    val count = paidPeriods.toLong()
    if (count > totalAmount / installmentAmount) return totalAmount
    return installmentAmount * count
}

data class AssetItem(
    val id: String,
    val title: String,
    val kind: String,
    val quantity: String,
    val estimatedValue: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class MarketRate(
    val id: String,
    val name: String,
    val price: Double,
    val unit: String,
    val changePercent: Double?,
    val updatedUtc: String,
    val stale: Boolean
)


data class CategoryBudget(val id:String,val category:String,val monthlyLimit:Long)

data class BackupPreview(
    val createdAt:Long,
    val accountCount:Int,
    val entryCount:Int,
    val goalCount:Int,
    val transferCount:Int,
    val installmentCount:Int,
    val assetCount:Int,
    val budgetCount:Int,
    val recurringCount:Int,
    val billCount:Int,
    val customCategoryCount:Int,
    val bankCount:Int=0,
    val bankAccountCount:Int=0,
    val bankCardCount:Int=0,
    val bankSmsCount:Int=0
) {
    fun asPersianText():String = listOf(
        "حساب‌ها: $accountCount",
        "تراکنش‌ها: $entryCount",
        "اهداف پس‌انداز: $goalCount",
        "انتقال‌ها: $transferCount",
        "برنامه‌های اقساط: $installmentCount",
        "دارایی‌ها: $assetCount",
        "بودجه‌ها: $budgetCount",
        "تراکنش‌های تکرارشونده: $recurringCount",
        "یادآورهای قبض: $billCount",
        "دسته‌بندی‌های سفارشی: $customCategoryCount",
        "بانک‌ها: $bankCount",
        "حساب‌های بانکی متصل: $bankAccountCount",
        "کارت‌ها: $bankCardCount",
        "پیامک‌های ذخیره‌شده: $bankSmsCount",
        "با تأیید بازیابی، داده‌های فعلی جایگزین این اطلاعات می‌شوند."
    ).joinToString("\n",prefix="تاریخ ساخت: "+
        java.text.SimpleDateFormat("yyyy/MM/dd HH:mm",java.util.Locale("fa")).format(java.util.Date(createdAt))+"\n")
}


data class RecurringTransaction(
    val id:String,val title:String,val amount:Long,val isIncome:Boolean,
    val category:String,val accountId:String,val intervalDays:Int,val nextDueAt:Long,val active:Boolean=true
)

data class BillReminder(
    val id:String,val title:String,val amount:Long,val dueAt:Long,val accountId:String,
    val category:String="قبض و بدهی",val repeatMonthly:Boolean=false,
    val paid:Boolean=false,val snoozedUntil:Long=0L
)

data class UserSettings(
    val currencyUnit:String="toman",
    val usePersianCalendar:Boolean=true,
    val hideAmounts:Boolean=false,
    val familyName:String="خانوادهٔ ما",
    val themeMode:String="system"
)
