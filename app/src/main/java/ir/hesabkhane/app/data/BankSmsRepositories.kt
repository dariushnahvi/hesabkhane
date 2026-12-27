package ir.hesabkhane.app.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import android.telephony.SmsMessage
import android.content.BroadcastReceiver
import android.util.Log
import java.util.UUID
import java.util.concurrent.Executors

object BankSmsProcessor {
    @Synchronized
    fun importMessage(
        context: Context,
        sender: String,
        body: String,
        receivedAt: Long = System.currentTimeMillis()
    ): BankSmsRecord? {
        val safeBody = body.take(6000)
        val profiles = LocalFinanceStore.loadBankProfiles(context)
        val parsed = BankSmsParser.parse(sender, safeBody, receivedAt, profiles)
        if (!parsed.keepInAssistant) return null
        val current = LocalFinanceStore.loadBankSmsRecords(context)
        if (current.any { it.fingerprint == parsed.record.fingerprint }) return null

        val links = LocalFinanceStore.loadBankAccountLinks(context)
        val cards = LocalFinanceStore.loadBankCards(context)
        val matched = BankAccountMatcher.match(parsed.record, links, cards)
        val record = parsed.record.copy(matchedBankAccountId = matched)
        LocalFinanceStore.saveBankSmsRecords(context, listOf(record) + current)
        return record
    }

    /**
     * Imports a batch with one read of the existing queue and one encrypted write.
     * The fingerprint set also removes duplicates within the incoming batch.
     */
    @Synchronized
    fun importMessages(context: Context, messages: List<Triple<String, String, Long>>): Int {
        if (messages.isEmpty()) return 0
        val profiles = LocalFinanceStore.loadBankProfiles(context)
        val current = LocalFinanceStore.loadBankSmsRecords(context)
        val seen = current.mapTo(mutableSetOf()) { it.fingerprint }
        val links = LocalFinanceStore.loadBankAccountLinks(context)
        val cards = LocalFinanceStore.loadBankCards(context)
        val added = messages.mapNotNull { (sender, body, receivedAt) ->
            val safeBody = body.take(6000)
            val parsed = BankSmsParser.parse(sender, safeBody, receivedAt, profiles)
            if (!parsed.keepInAssistant || !seen.add(parsed.record.fingerprint)) {
                null
            } else {
                val matched = BankAccountMatcher.match(parsed.record, links, cards)
                parsed.record.copy(matchedBankAccountId = matched)
            }
        }
        if (added.isNotEmpty()) {
            LocalFinanceStore.saveBankSmsRecords(context, added + current)
        }
        return added.size
    }

    fun reclassifySuspiciousRecords(context: Context): BankSmsCleanupResult {
        val existing = LocalFinanceStore.loadBankSmsRecords(context)
        if (existing.isEmpty()) return BankSmsCleanupResult(0, 0)
        val profiles = LocalFinanceStore.loadBankProfiles(context)
        var reclassified = 0
        var ignored = 0

        val updated = existing.map { old ->
            if (old.status != BankSmsStatus.SUSPICIOUS) {
                old
            } else {
                val parsed = BankSmsParser.parse(old.sender, old.rawText, old.receivedAt, profiles)
                if (!parsed.keepInAssistant) {
                    ignored++
                    old.copy(
                        status = BankSmsStatus.IGNORED,
                        rawText = if (parsed.record.kind == BankSmsKind.SECURITY_CODE) "" else old.rawText,
                        note = if (parsed.record.kind == BankSmsKind.SECURITY_CODE)
                            "بازبینی هوشمند: پیامک حاوی کد امنیتی بود؛ متن حساس حذف شد."
                        else
                            "بازبینی هوشمند: پیامک مالی بانکی نبود یا فقط اطلاع‌رسانی بود؛ از صف مشکوک کنار گذاشته شد."
                    )
                } else {
                    reclassified++
                    val row = parsed.record
                    old.copy(
                        bankId = row.bankId ?: old.bankId,
                        bankName = row.bankName,
                        kind = row.kind,
                        amount = row.amount,
                        amountUnit = row.amountUnit,
                        amountUnitSource = row.amountUnitSource,
                        direction = row.direction,
                        transactionAt = row.transactionAt ?: old.transactionAt,
                        lastFourDigits = row.lastFourDigits ?: old.lastFourDigits,
                        maskedAccountNumber = row.maskedAccountNumber ?: old.maskedAccountNumber,
                        reference = row.reference ?: old.reference,
                        reportedBalance = row.reportedBalance ?: old.reportedBalance,
                        availableBalance = row.availableBalance ?: old.availableBalance,
                        blockedBalance = row.blockedBalance ?: old.blockedBalance,
                        confidence = row.confidence,
                        status = row.status,
                        note = row.note
                    )
                }
            }
        }
        LocalFinanceStore.saveBankSmsRecords(context, updated)
        return BankSmsCleanupResult(reclassified, ignored)
    }

    fun refreshAccountMatch(context: Context, record: BankSmsRecord): BankSmsRecord {
        val match = BankAccountMatcher.match(
            record,
            LocalFinanceStore.loadBankAccountLinks(context),
            LocalFinanceStore.loadBankCards(context)
        )
        return record.copy(matchedBankAccountId = match)
    }

    fun updateRecord(context: Context, updated: BankSmsRecord) {
        val rows = LocalFinanceStore.loadBankSmsRecords(context).toMutableList()
        val index = rows.indexOfFirst { it.id == updated.id }
        if (index >= 0) rows[index] = updated else rows.add(0, updated)
        LocalFinanceStore.saveBankSmsRecords(context, rows)
    }

    fun deleteRecord(context: Context, id: String) {
        LocalFinanceStore.saveBankSmsRecords(
            context, LocalFinanceStore.loadBankSmsRecords(context).filterNot { it.id == id }
        )
    }

    fun recordBankBalance(context: Context, record: BankSmsRecord, link: BankAccountLink, amountUnit: BankSmsUnit): String? {
        val currentRecord=LocalFinanceStore.loadBankSmsRecords(context).firstOrNull{it.id==record.id}
            ?: return "رکورد پیامک دیگر وجود ندارد."
        if(currentRecord.status==BankSmsStatus.REGISTERED) return "این پیامک قبلاً ثبت شده است."
        if(currentRecord.fingerprint!=record.fingerprint || currentRecord.status!=record.status) {
            return "وضعیت پیامک تغییر کرده است؛ فهرست را دوباره بررسی کن."
        }
        val observedAt = record.transactionAt ?: record.receivedAt
        if (link.lastReconciledAt != null && observedAt < link.lastReconciledAt) {
            return "این پیامک قدیمی‌تر از آخرین موجودی ثبت‌شده است؛ موجودی حساب تغییر نکرد."
        }
        val reported = record.reportedBalance?.let { BankSmsParser.toToman(it, amountUnit) }
        val available = record.availableBalance?.let { BankSmsParser.toToman(it, amountUnit) }
        val blocked = record.blockedBalance?.let { BankSmsParser.toToman(it, amountUnit) }
        if (reported == null && available == null && blocked == null) {
            return "پیامک موجودی قابل ثبت ندارد یا واحد آن مشخص نیست."
        }
        val updated = link.copy(
            reportedBankBalance = reported ?: link.reportedBankBalance,
            availableBalance = available ?: link.availableBalance,
            blockedBalance = blocked ?: link.blockedBalance,
            lastReconciledAt = observedAt
        )
        val links = LocalFinanceStore.loadBankAccountLinks(context).toMutableList()
        val index = links.indexOfFirst { it.id == link.id }
        if (index < 0) return "حساب بانکی متصل پیدا نشد."
        links[index] = updated
        val history = BankBalanceHistory(
            id = UUID.randomUUID().toString(), bankAccountId = link.id,
            reportedBalance = reported, availableBalance = available, blockedBalance = blocked,
            observedAt = observedAt, smsRecordId = record.id, note = "به‌روزرسانی از پیامک بانکی"
        )
        val nextHistory = listOf(history) + LocalFinanceStore.loadBankBalanceHistory(context)
        val currentRecords = LocalFinanceStore.loadBankSmsRecords(context)
        val nextRecords = currentRecords.map { row ->
            if (row.id == record.id) row.copy(
                status = BankSmsStatus.REGISTERED,
                matchedBankAccountId = link.id,
                note = "موجودی بانکی به‌روزرسانی شد؛ ماندهٔ دفتر دست‌نخورده باقی ماند."
            ) else row
        }
        LocalFinanceStore.saveBankReconciliationState(context, links, nextHistory, nextRecords)
        return null
    }
}

object BankBalanceRepository {
    fun accounts(context: Context) = LocalFinanceStore.loadBankAccountLinks(context)
    fun history(context: Context) = LocalFinanceStore.loadBankBalanceHistory(context)
    fun cards(context: Context) = LocalFinanceStore.loadBankCards(context)
    fun record(context: Context, link: BankAccountLink, row: BankBalanceHistory) {
        val links = LocalFinanceStore.loadBankAccountLinks(context).toMutableList()
        val index = links.indexOfFirst { it.id == link.id }
        if (index >= 0) {
            links[index] = link
            LocalFinanceStore.saveBankAccountLinks(context, links)
            LocalFinanceStore.saveBankBalanceHistory(context, listOf(row) + LocalFinanceStore.loadBankBalanceHistory(context))
        }
    }
}

object SmsShareReceiver {
    data class SharedMessage(val sender: String, val body: String)

    fun extract(context: Context, intent: Intent?): SharedMessage? {
        if (intent == null) return null
        val body = when (intent.action) {
            Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
                ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            else -> null
        }?.trim()?.takeIf(String::isNotBlank) ?: return null
        val sender = intent.getStringExtra("address")
            ?: intent.getStringExtra("sender")
            ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
            ?: "اشتراک‌گذاری پیامک"
        return SharedMessage(sender.take(120), body.take(6000))
    }
}

object SmsInboxRepository {
    fun hasReadPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun hasReceivePermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED

    fun scanLatest(context: Context, limit: Int = 20_000): Int {
        check(hasReadPermission(context)) { "برای خواندن صندوق پیامک، مجوز READ_SMS لازم است." }
        val uri: Uri = Telephony.Sms.Inbox.CONTENT_URI
        val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE)
        val pageSize = 500
        val maxRows = limit.coerceIn(1, 50_000)
        var offset = 0
        val batch = mutableListOf<Triple<String, String, Long>>()

        // Page the inbox cursor, then write the encrypted review queue only once.
        while (offset < maxRows) {
            val pageLimit = minOf(pageSize, maxRows - offset)
            var pageCount = 0
            val cursor: Cursor? = context.contentResolver.query(
                uri, projection, null, null,
                Telephony.Sms.DATE + " DESC LIMIT " + pageLimit + " OFFSET " + offset
            )
            cursor?.use { rows ->
                val addressIndex = rows.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIndex = rows.getColumnIndex(Telephony.Sms.BODY)
                val dateIndex = rows.getColumnIndex(Telephony.Sms.DATE)
                while (rows.moveToNext()) {
                    pageCount++
                    val sender = if (addressIndex >= 0) rows.getString(addressIndex).orEmpty() else ""
                    val body = if (bodyIndex >= 0) rows.getString(bodyIndex).orEmpty() else ""
                    val received = if (dateIndex >= 0) rows.getLong(dateIndex) else System.currentTimeMillis()
                    if (body.isNotBlank()) batch += Triple(sender, body, received)
                }
            }
            if (pageCount == 0) break
            offset += pageCount
            if (pageCount < pageLimit) break
        }
        val imported = if (batch.isEmpty()) 0 else BankSmsProcessor.importMessages(context, batch)

        val settings = LocalFinanceStore.loadBankSmsSettings(context)
        LocalFinanceStore.saveBankSmsSettings(
            context,
            settings.copy(lastInboxScanAt = System.currentTimeMillis(), lastInboxCount = imported)
        )
        return imported
    }}

class SmsTransactionReviewViewModel(private val context: Context) {
    fun importShared(sender: String, body: String): BankSmsRecord? =
        BankSmsProcessor.importMessage(context, sender, body)

    fun importReceived(sender: String, body: String, timestamp: Long): BankSmsRecord? =
        BankSmsProcessor.importMessage(context, sender, body, timestamp)
}

private object BankSmsWorker {
    val executor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "HesabKhane-SMS").apply { isDaemon = true }
    }
}

class BankSmsBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        BankSmsWorker.executor.execute {
            try {
                val settings = LocalFinanceStore.loadBankSmsSettings(appContext)
                if (!settings.liveReceiveEnabled || !SmsInboxRepository.hasReceivePermission(appContext)) return@execute
                val messages = runCatching {
                    Telephony.Sms.Intents.getMessagesFromIntent(intent)
                }.getOrNull() ?: return@execute
                if (messages.isEmpty()) return@execute
                val sender = messages.firstOrNull()?.originatingAddress.orEmpty()
                val body = messages.joinToString(separator = "") { it.messageBody.orEmpty() }
                val timestamp = messages.minOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()
                if (body.isNotBlank()) {
                    BankSmsProcessor.importMessage(appContext, sender, body, timestamp)
                }
            } catch (_: Exception) {
                Log.w("HesabKhaneSms", "Unable to store incoming bank message")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
