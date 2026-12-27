package ir.hesabkhane.app.data

enum class BankSmsKind {
    PURCHASE, WITHDRAWAL, TRANSFER_OUT, DEPOSIT, TRANSFER_IN, ATM_WITHDRAWAL,
    BANK_FEE, REFUND, REVERSAL, FAILED, BALANCE, NON_FINANCIAL, SECURITY_CODE, UNKNOWN
}

enum class BankSmsConfidence { HIGH, MEDIUM, LOW }
enum class BankSmsStatus { PENDING, REGISTERED, IGNORED, SUSPICIOUS }
enum class BankSmsUnit { TOMAN, RIAL, UNKNOWN }
enum class BankSmsUnitSource { EXPLICIT_RIAL, EXPLICIT_TOMAN, BANK_DEFAULT_RIAL, MANUAL, UNKNOWN }
enum class BankSmsDirection { INFLOW, OUTFLOW, UNKNOWN }

data class BankProfile(
    val id: String,
    val bankName: String,
    val bankCode: String = "",
    val senderPatterns: String = "",
    val active: Boolean = true
)

data class BankAccountLink(
    val id: String,
    val bankId: String,
    val financeAccountId: String,
    val accountTitle: String,
    val maskedAccountNumber: String = "",
    val reportedBankBalance: Long? = null,
    val availableBalance: Long? = null,
    val blockedBalance: Long? = null,
    val lastReconciledAt: Long? = null
)

data class BankCard(
    val id: String,
    val bankAccountId: String,
    val lastFourDigits: String,
    val maskedCardNumber: String,
    val cardTitle: String,
    val active: Boolean = true
)

data class BankSmsRecord(
    val id: String,
    val fingerprint: String,
    val sender: String,
    val bankId: String? = null,
    val bankName: String = "بانک شناسایی‌نشده",
    val kind: BankSmsKind = BankSmsKind.UNKNOWN,
    val amount: Long? = null,
    val amountUnit: BankSmsUnit = BankSmsUnit.UNKNOWN,
    val amountUnitSource: BankSmsUnitSource = BankSmsUnitSource.UNKNOWN,
    val direction: BankSmsDirection = BankSmsDirection.UNKNOWN,
    val transactionAt: Long? = null,
    val receivedAt: Long,
    val lastFourDigits: String? = null,
    val maskedAccountNumber: String? = null,
    val reference: String? = null,
    val reportedBalance: Long? = null,
    val availableBalance: Long? = null,
    val blockedBalance: Long? = null,
    val confidence: BankSmsConfidence = BankSmsConfidence.LOW,
    val status: BankSmsStatus = BankSmsStatus.PENDING,
    val rawText: String = "",
    val matchedBankAccountId: String? = null,
    val linkedFinanceEntryId: String? = null,
    val linkedTransferId: String? = null,
    val reversalOfEntryId: String? = null,
    val category: String = "",
    val description: String = "",
    val note: String = ""
)

data class BankBalanceHistory(
    val id: String,
    val bankAccountId: String,
    val reportedBalance: Long?,
    val availableBalance: Long?,
    val blockedBalance: Long?,
    val observedAt: Long,
    val smsRecordId: String?,
    val note: String = ""
)

data class BankSmsSettings(
    val inboxScanEnabled: Boolean = false,
    val liveReceiveEnabled: Boolean = false,
    val lastInboxScanAt: Long = 0L,
    val lastInboxCount: Int = 0
)

data class BankSmsParseResult(
    val record: BankSmsRecord,
    val needsManualReview: Boolean,
    val safeToRegister: Boolean,
    val keepInAssistant: Boolean = true
)

data class BankSmsCleanupResult(
    val reclassified: Int,
    val ignored: Int
)

data class BankSmsTransferPair(
    val outgoing: BankSmsRecord,
    val incoming: BankSmsRecord,
    val sourceBankAccountId: String,
    val destinationBankAccountId: String,
    val amountToman: Long
)
