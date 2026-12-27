package ir.hesabkhane.app.data

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object BankSmsClassifier {
    private val otp = Regex("(رمز\\s*(پویا|یکبار\\s*مصرف|ورود)|کد\\s*(تأیید|تایید|تاييد|فعال.?سازی)|رمز\\s*تراکنش|\\bOTP\\b|\\bCVV2\\b)", RegexOption.IGNORE_CASE)
    private val financialAuthCode = Regex(
        "(?:شناسه\\s*(?:تأیید|تایید)\\s*برداشت\\s*از\\s*حساب\\s*شما|(?:خرید|انتقال|پرداخت)[\\s\\S]{0,180}(?:مبلغ\\s*[:：]?\\s*[0-9][0-9,٬٫.]*)?[\\s\\S]{0,60}رمز\\s*[:：]?\\s*[0-9]{4,8})",
        RegexOption.IGNORE_CASE
    )
    private val loginCode = Regex(
        "(?:کد\\s*(?:ورود|تأیید|تایید|تاييد)|کد.{0,30}جهت ورود|جهت ورود.{0,30}کد)",
        RegexOption.IGNORE_CASE
    )
    private val loginNotice = Regex(
        "ورود به (?:همراه\\s*بانک|سامانه|اپلیکیشن)",
        RegexOption.IGNORE_CASE
    )
    private val futureRefundNotice = Regex(
        "سفارش.{0,30}لغو شد[\\s\\S]{0,140}(?:برمی.?گردد|بازگشت داده خواهد شد)",
        RegexOption.IGNORE_CASE
    )
    private val failed = listOf("ناموفق", "انجام نشد", "عدم موفقیت", "لغو شد", "تراکنش نامعتبر")
    private val reversal = listOf("برگشت وجه", "بازگشت وجه", "عودت وجه", "برگشت تراکنش", "ابطال تراکنش")
    private val refund = listOf("استرداد", "مسترد شد", "عودت خرید", "برگشت خرید", "مرجوع شدن خرید")
    private val transfer = listOf("انتقال", "کارت به کارت", "پایا", "ساتنا", "شبا", "حواله پل")

    fun classify(input: String): BankSmsKind {
        val text = BankSmsParser.normalize(input)
        if (otp.containsMatchIn(text) || financialAuthCode.containsMatchIn(text) || loginCode.containsMatchIn(text)) {
            return BankSmsKind.SECURITY_CODE
        }
        if (futureRefundNotice.containsMatchIn(text) || loginNotice.containsMatchIn(text)) {
            return BankSmsKind.NON_FINANCIAL
        }
        if (failed.any(text::contains)) return BankSmsKind.FAILED
        if (reversal.any(text::contains)) return BankSmsKind.REVERSAL
        if (refund.any(text::contains)) return BankSmsKind.REFUND
        if (Regex("دریافت\\s*پل").containsMatchIn(text)) return BankSmsKind.TRANSFER_IN

        if (Regex("به حساب شما\\\\s*(نشست|واریز شد)").containsMatchIn(text)) return BankSmsKind.DEPOSIT

        BankSmsParser.statementKind(text)?.let { return it }

        val hasTransactionVerb = listOf("خرید", "برداشت", "واریز", "انتقال", "کارمزد", "خودپرداز", "پرداخت").any(text::contains)
        val hasBalanceLabel = listOf("موجودی قابل برداشت", "موجودی مسدود", "موجودی", "مانده حساب").any(text::contains)
        val hasBareBalance = Regex("(^|\\n)\\s*مانده\\s*[:：]").containsMatchIn(text)
        if ((hasBalanceLabel || hasBareBalance) && !hasTransactionVerb) return BankSmsKind.BALANCE
        if (text.contains("کارمزد")) return BankSmsKind.BANK_FEE
        if (text.contains("خودپرداز") || text.contains("ATM", true)) return BankSmsKind.ATM_WITHDRAWAL
        if (transfer.any { text.contains(it, true) }) {
            return if (text.contains("واریز") || text.contains("دریافت وجه")) BankSmsKind.TRANSFER_IN else BankSmsKind.TRANSFER_OUT
        }
        if (listOf("خرید", "پرداخت", "پوز", "POS", "قبض").any { text.contains(it, true) }) return BankSmsKind.PURCHASE
        if (Regex("از حساب شما\\\\s*پرید").containsMatchIn(text)) return BankSmsKind.WITHDRAWAL
        if (text.contains("برداشت")) return BankSmsKind.WITHDRAWAL
        if (text.contains("واریز") || text.contains("دریافت وجه")) return BankSmsKind.DEPOSIT
        if (listOf("خوش آمد", "تبلیغ", "پیشنهاد ویژه", "خدمات غیرحضوری").any(text::contains)) return BankSmsKind.NON_FINANCIAL
        return BankSmsKind.UNKNOWN
    }
}

object BankPatternRegistry {
    private val bankNames = listOf(
        "ملت", "ملی", "صادرات", "تجارت", "سپه", "پاسارگاد", "سامان", "کشاورزی",
        "رفاه", "مسکن", "پست بانک ایران", "توسعه تعاون", "توسعه صادرات ایران", "صنعت و معدن",
        "اقتصاد نوین", "پارسیان", "سرمایه", "شهر", "دی", "گردشگری", "آینده", "ایران زمین",
        "خاورمیانه", "کارآفرین", "سینا", "قرض الحسنه مهر ایران", "قرض الحسنه رسالت",
        "موسسه اعتباری ملل", "نور", "بلو", "بانکینو", "ویپاد", "انصار", "حکمت ایرانیان",
        "موسسه اعتباری کوثر", "ایران ونزوئلا"
    )
    private val aliases = mapOf(
        "ملت" to listOf("بانک ملت", "mellat", "mellatbank"),
        "ملی" to listOf("بانک ملی", "bmi", "bmiir", "bank melli", "melli"),
        "صادرات" to listOf("بانک صادرات", "bsi", "saderat"),
        "تجارت" to listOf("بانک تجارت", "tejarat", "tejaratbank"),
        "سپه" to listOf("بانک سپه", "sepah", "sepahbank"),
        "پاسارگاد" to listOf("بانک پاسارگاد", "pasargad"),
        "سامان" to listOf("بانک سامان", "saman", "sb24"),
        "کشاورزی" to listOf("بانک کشاورزی", "keshavarzi", "bki"),
        "رفاه" to listOf("بانک رفاه", "refah", "refahbank"),
        "مسکن" to listOf("بانک مسکن", "maskan", "maskanbank"),
        "پست بانک ایران" to listOf("پست بانک", "post bank", "postbank", "postbankiran"),
        "توسعه تعاون" to listOf("بانک توسعه تعاون", "ttbank", "tosee taavon"),
        "توسعه صادرات ایران" to listOf("بانک توسعه صادرات", "edbi", "tosee saderat"),
        "صنعت و معدن" to listOf("بانک صنعت و معدن", "bim", "sanat madan"),
        "اقتصاد نوین" to listOf("بانک اقتصادنوین", "enbank", "eghtesadnovin"),
        "پارسیان" to listOf("بانک پارسیان", "parsian", "parsianbank"),
        "سرمایه" to listOf("بانک سرمایه", "sarmayeh", "sarmayehbank"),
        "شهر" to listOf("بانک شهر", "shahr", "shahrbank"),
        "دی" to listOf("بانک دی", "daybank", "day bank"),
        "گردشگری" to listOf("بانک گردشگری", "tourism bank", "tourismbank"),
        "آینده" to listOf("بانک آینده", "ayandeh", "ayandehbank"),
        "ایران زمین" to listOf("بانک ایران زمین", "iranzamin", "izbank"),
        "خاورمیانه" to listOf("بانک خاورمیانه", "middle east bank", "mebank"),
        "کارآفرین" to listOf("بانک کارآفرین", "karafarin", "karafarinbank"),
        "سینا" to listOf("بانک سینا", "sinabank", "sina bank"),
        "قرض الحسنه مهر ایران" to listOf("بانک مهر ایران", "mehr iran", "qmb", "mehriran"),
        "قرض الحسنه رسالت" to listOf("بانک رسالت", "resalat", "rqbank"),
        "موسسه اعتباری ملل" to listOf("موسسه ملل", "melal", "melalbank"),
        "نور" to listOf("موسسه نور", "noor", "noorbank"),
        "بلو" to listOf("بلوبانک", "blu", "blubank"),
        "بانکینو" to listOf("بانکینو", "bankino"),
        "ویپاد" to listOf("ویپاد", "vpay", "wepod"),
        "انصار" to listOf("بانک انصار", "ansar", "ansarbank"),
        "حکمت ایرانیان" to listOf("بانک حکمت ایرانیان", "hekmat", "hekmatiranian"),
        "موسسه اعتباری کوثر" to listOf("موسسه کوثر", "kosar", "kosarbank"),
        "ایران ونزوئلا" to listOf("بانک مشترک ایران و ونزوئلا", "iran venezuela bank")
    )

    fun defaultProfiles(): List<BankProfile> = bankNames.map { name ->
        BankProfile("bank-${name.hashCode().toUInt().toString(16)}", "بانک $name")
    }

    private fun containsWholeTerm(source: String, term: String): Boolean {
        val haystack = BankSmsParser.normalize(source).lowercase(Locale.ROOT)
        val needle = BankSmsParser.normalize(term).lowercase(Locale.ROOT).trim()
        if (needle.isBlank()) return false
        var from = 0
        while (from <= haystack.length - needle.length) {
            val index = haystack.indexOf(needle, from)
            if (index < 0) return false
            val before = haystack.getOrNull(index - 1)
            val after = haystack.getOrNull(index + needle.length)
            val leftBoundary = before == null || !before.isLetterOrDigit()
            val rightBoundary = after == null || !after.isLetterOrDigit()
            if (leftBoundary && rightBoundary) return true
            from = index + needle.length
        }
        return false
    }

    private fun firstLineMatches(body: String, term: String): Boolean {
        val firstLine = BankSmsParser.normalize(body).lineSequence()
            .map { it.trim().trim('*', ' ', '\t', '-', '_', ':', '：') }
            .firstOrNull { it.isNotBlank() }
            ?: return false
        return firstLine.equals(BankSmsParser.normalize(term).trim(), ignoreCase = true) ||
            firstLine.equals("بانک " + BankSmsParser.normalize(term).trim(), ignoreCase = true)
    }

    private fun firstLineContainsTerm(body: String, term: String): Boolean {
        val firstLine = BankSmsParser.normalize(body).lineSequence()
            .map { it.trim().trim('*', ' ', '\t', '-', '_', ':', '：') }
            .firstOrNull { it.isNotBlank() }
            ?: return false
        return containsWholeTerm(firstLine, term)
    }

    fun detect(sender: String, body: String, profiles: List<BankProfile>): BankProfile? {
        val normalizedSender = BankSmsParser.normalize(sender).lowercase(Locale.ROOT)
        val normalizedBody = BankSmsParser.normalize(body).lowercase(Locale.ROOT)

        return profiles.firstOrNull { profile ->
            if (!profile.active) return@firstOrNull false
            val shortName = BankSmsParser.normalize(profile.bankName)
                .removePrefix("بانک ").trim()
            val aliasesForBank = aliases[shortName].orEmpty()

            val codeMatch = profile.bankCode.isNotBlank() &&
                containsWholeTerm(normalizedSender, profile.bankCode)
            val configuredSenderMatch = profile.senderPatterns
                .split('|', ',', ';')
                .map(String::trim)
                .filter(String::isNotEmpty)
                .any { containsWholeTerm(normalizedSender, it) }
            val namedSenderMatch = aliasesForBank.any { containsWholeTerm(normalizedSender, it) } ||
                containsWholeTerm(normalizedSender, profile.bankName)

            val fullBodyNameMatch = firstLineMatches(normalizedBody, profile.bankName)
            val bodyAliasMatch = aliasesForBank.any { alias ->
                firstLineContainsTerm(normalizedBody, alias)
            }
            val shortNameBodyMatch = shortName.length >= 3 &&
                firstLineMatches(normalizedBody, shortName)

            codeMatch || configuredSenderMatch || namedSenderMatch ||
                fullBodyNameMatch || bodyAliasMatch || shortNameBodyMatch
        }
    }

    fun knownBankNames(): List<String> = bankNames.map { "بانک $it" }
}

object SmsDeduplicationEngine {
    fun fingerprint(sender: String, normalizedText: String, reference: String?, bankId: String?): String {
        val normalizedSender = BankSmsParser.normalize(sender).lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ").trim()
        val normalizedReference = reference?.let {
            BankSmsParser.normalize(it).lowercase(Locale.ROOT).filterNot { ch -> ch.isWhitespace() }
        }
        val compactBody = BankSmsParser.normalize(normalizedText)
            .replace(Regex("\\s+"), " ").trim()
        val basis = if (!normalizedReference.isNullOrBlank()) {
            (bankId ?: "") + "|" + normalizedSender + "|" + normalizedReference
        } else {
            normalizedSender + "|" + compactBody
        }
        return MessageDigest.getInstance("SHA-256").digest(basis.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }
}

object BankSmsParser {
    private val amountPattern = Regex("(?:مبلغ(?:\\s*(?:تراکنش|خرید))?|خرید(?:\\s*مبلغ)?|برداشت(?:\\s*مبلغ)?|واریز(?:\\s*مبلغ)?|انتقال(?:\\s*مبلغ)?|کارمزد|دریافت\\s*وجه)\\s*[:：=]?\\s*([0-9][0-9,٬٫.]*)\\s*-?\\s*(ریال|تومان)?")
    private val balancePattern = Regex("(?:موجودی(?!\\s*(?:قابل\\s*برداشت|مسدود))(?:\\s*(?:فعلی|پس\\s*از\\s*تراکنش))?|مانده(?:\\s*حساب)?)\\s*[:：=]?\\s*([0-9][0-9,٬٫.]*)\\s*(ریال|تومان)?")
    private val availablePattern = Regex("(?:موجودی\\s*قابل\\s*برداشت|قابل\\s*برداشت)\\s*[:：=]?\\s*([0-9][0-9,٬٫.]*)\\s*(ریال|تومان)?")
    private val blockedPattern = Regex("(?:موجودی\\s*مسدود|مبلغ\\s*مسدود|مسدودی)\\s*[:：=]?\\s*([0-9][0-9,٬٫.]*)\\s*(ریال|تومان)?")
    private val longCardPattern = Regex("(?:شماره\\s*کارت|کارت)\\s*[:：-]?\\s*(?:[0-9][ -]?){12,19}")
    private val cardPattern = Regex("(?:شماره\\s*کارت|کارت)\\s*[:：-]?\\s*(?:\\*{2,}|x{2,}|X{2,}|[0-9]{4}[ -]?[0-9]{4}[ -]?[0-9]{4}[ -]?)([0-9]{4})")
    private val referencePattern = Regex("(?:شماره\\s*پیگیری|پیگیری|شناسه\\s*(?:تراکنش|مرجع)?|مرجع)\\s*[:：=#-]?\\s*([A-Za-z0-9-]{4,})", RegexOption.IGNORE_CASE)
    private val datePattern = Regex("((?:13|14|19|20)[0-9]{2})[/.-]([0-9]{1,2})[/.-]([0-9]{1,2})(?:\\s+([0-9]{1,2}):([0-9]{2})(?::([0-9]{2}))?)?")
    private val blueDebitPattern = Regex(
        """([0-9][0-9,٬٫.]*)\s*(ریال|تومان)\s+از حساب شما پرید"""
    )
    private val blueExpensePattern = Regex(
        """(?:(?:پرداخت\s*قبض)|(?:شارژ))\s*([0-9][0-9,٬٫.]*)\s*(ریال|تومان)\s*(?:پرداخت\s*قبض|خرید\s*شارژ)\s+از حساب شما پرید"""
    )
    private val blueCreditPattern = Regex(
        """(?:مبلغ\s*)?([0-9][0-9,٬٫.]*)\s*(ریال|تومان)?\s+(?:به حساب شما نشست|به حساب شما واریز شد)"""
    )
    private val compactStatementPattern = Regex(
        """(?s)^\s*[0-9][0-9.]{6,}\s*\n\s*([+-])\s*([0-9][0-9,٬٫.]*)\s*\n\s*[0-9]{1,2}/[0-9]{1,2}[_ ](?:[0-9]{1,2}):[0-9]{2}\s*\n\s*مانده\s*[:：]\s*([0-9][0-9,٬٫.]*)\s*$"""
    )
    private val statementAmountPattern = Regex(
        """(?:^|\s)(خرید\s*شارژ|قبض(?:\s*(?:برق|آب|گاز|تلفن))?|یارانه|برداشت|واریز|انتقالی?|حواله\s*پل|پایا|ساتنا)\s*[:：=]?\s*([+-])?\s*([0-9][0-9,٬٫.]*)\s*([+-])?"""
    )
    private val promotionalPattern = Regex(
        """(لغو\s*[:：]?\s*11|کد\s*تخفیف|تخفیف.{0,30}خرید|قرعه.?کشی|پیشنهاد ویژه|اعتبار بانکی.{0,40}خرید|برای خرید.{0,40}تخفیف)""",
        RegexOption.IGNORE_CASE
    )

    fun normalize(input: String): String = buildString(input.length) {
        input.forEach { ch ->
            when (ch) {
                in '۰'..'۹' -> append(('0'.code + ch.code - '۰'.code).toChar())
                in '٠'..'٩' -> append(('0'.code + ch.code - '٠'.code).toChar())
                'ي' -> append('ی')
                'ك' -> append('ک')
                // Strip bidi/zero-width controls while preserving meaningful plus/minus signs.
                '\u200c', '\u200e', '\u200f', '\ufeff', '\u061c',
                '\u202a', '\u202b', '\u202c', '\u202d', '\u202e',
                '\u2066', '\u2067', '\u2068', '\u2069' -> Unit
                else -> append(ch)
            }
        }
    }

    fun statementKind(input: String): BankSmsKind? {
        val text = normalize(input)
        val compact = compactStatementPattern.find(text)
        if (compact != null) {
            return if (compact.groupValues[1] == "-") BankSmsKind.WITHDRAWAL else BankSmsKind.DEPOSIT
        }
        val statement = statementAmountPattern.find(text) ?: return null
        val signedDirection = statement.groupValues[2].ifBlank { statement.groupValues[4] }
        return when (statement.groupValues[1]) {
            "یارانه", "واریز" -> BankSmsKind.DEPOSIT
            "برداشت" -> BankSmsKind.WITHDRAWAL
            "انتقال", "انتقالی", "حواله پل", "پایا", "ساتنا" -> when (signedDirection) {
                "+" -> BankSmsKind.TRANSFER_IN
                "-" -> BankSmsKind.TRANSFER_OUT
                else -> BankSmsKind.TRANSFER_OUT
            }
            else -> BankSmsKind.PURCHASE
        }
    }

    private fun shouldKeepInAssistant(
        sender: String,
        text: String,
        profile: BankProfile?,
        kind: BankSmsKind,
        amount: Long?,
        reportedBalance: Long?,
        availableBalance: Long?,
        blockedBalance: Long?
    ): Boolean {
        if (kind in setOf(BankSmsKind.SECURITY_CODE, BankSmsKind.NON_FINANCIAL, BankSmsKind.FAILED)) return false
        if (promotionalPattern.containsMatchIn(text)) return false

        val hasValue = amount != null || reportedBalance != null ||
            availableBalance != null || blockedBalance != null
        if (!hasValue) return false

        val strongTransactionShape = listOf(
            "مبلغ تراکنش", "نوع تراکنش", "وضعیت تراکنش", "رسید کارت به کارت",
            "شماره پیگیری", "از حساب شما پرید", "موجودی:", "مانده:",
            "حساب:", "کارت مبدا", "کارت مبدأ", "مبلغ:"
        ).any { text.contains(it, ignoreCase = true) }

        val reminderOnly = (text.contains("تسهیلات") || text.contains("وام گیرنده")) &&
            (text.contains("سررسید") || text.contains("معوق") || text.contains("اقدام نمایید")) &&
            !listOf("از حساب شما کسر", "با موفقیت پرداخت", "پرداخت شد").any(text::contains)
        if (reminderOnly) return false

        val failedWithContext = kind == BankSmsKind.FAILED &&
            (text.contains("تراکنش") || text.contains("خرید") || text.contains("برداشت"))
        if (profile != null) return hasValue || failedWithContext
        return hasValue && strongTransactionShape
    }

    fun parse(sender: String, rawText: String, receivedAt: Long = System.currentTimeMillis(),
              profiles: List<BankProfile> = BankPatternRegistry.defaultProfiles()): BankSmsParseResult {
        val text = normalize(rawText)
        val kind = BankSmsClassifier.classify(text)
        val profile = BankPatternRegistry.detect(sender, text, profiles)
        val extractedReference = referencePattern.find(text)?.groupValues?.getOrNull(1)
        val reference = extractedReference?.takeUnless { it.matches(Regex("[0-9]{12,19}")) }
        val fingerprint = SmsDeduplicationEngine.fingerprint(sender, text, reference, profile?.id)

        if (kind == BankSmsKind.SECURITY_CODE) {
            val item = BankSmsRecord(
                id = fingerprint.take(32), fingerprint = fingerprint, sender = sender.take(120),
                bankId = profile?.id, bankName = profile?.bankName ?: "پیامک امنیتی",
                kind = kind, receivedAt = receivedAt, confidence = BankSmsConfidence.LOW,
                status = BankSmsStatus.IGNORED, rawText = "",
                note = "پیامک دارای رمز پویا/کد امنیتی بود؛ متن آن ذخیره نشد."
            )
            return BankSmsParseResult(item, false, false, false)
        }

        val blueDebit = blueDebitPattern.find(text)
        val blueExpense = blueExpensePattern.find(text)
        val blueCredit = blueCreditPattern.find(text)
        val compactStatement = compactStatementPattern.find(text)
        val accountStatement = statementAmountPattern.find(text)
        val amountMatch = if (kind == BankSmsKind.BALANCE) null else amountPattern.find(text)
        val amount = when {
            blueDebit != null -> parseNumber(blueDebit.groupValues[1])
            blueExpense != null -> parseNumber(blueExpense.groupValues[1])
            blueCredit != null -> parseNumber(blueCredit.groupValues[1])
            compactStatement != null -> parseNumber(compactStatement.groupValues[2])
            accountStatement != null -> parseNumber(accountStatement.groupValues[3])
            else -> amountMatch?.groupValues?.getOrNull(1)?.let(::parseNumber)
        }
        val financialKind = kind in setOf(
            BankSmsKind.PURCHASE, BankSmsKind.WITHDRAWAL, BankSmsKind.TRANSFER_OUT,
            BankSmsKind.DEPOSIT, BankSmsKind.TRANSFER_IN, BankSmsKind.ATM_WITHDRAWAL,
            BankSmsKind.BANK_FEE, BankSmsKind.REFUND, BankSmsKind.REVERSAL
        )
        val bankTemplateMatched = blueDebit != null || blueExpense != null || blueCredit != null ||
            compactStatement != null || accountStatement != null ||
            listOf(
                "مبلغ تراکنش", "نوع تراکنش", "وضعیت تراکنش", "رسید کارت به کارت",
                "شماره پیگیری", "از حساب شما پرید", "کارت مبدا", "کارت مبدأ",
                "حساب:", "مانده:", "موجودی:"
            ).any { text.contains(it, ignoreCase = true) }
        val explicitUnit = when {
            blueDebit != null -> blueDebit.groupValues[2]
            blueExpense != null -> blueExpense.groupValues[2]
            blueCredit != null -> blueCredit.groupValues[2]
            else -> amountMatch?.groupValues?.getOrNull(2).orEmpty()
        }
        val textualUnit = if (explicitUnit.isBlank()) inferUnit(text) else BankSmsUnit.UNKNOWN
        val hasAnyCurrencyMarker = text.contains("ریال") || text.contains("تومان")
        val unit = when {
            explicitUnit.isNotBlank() -> parseUnit(explicitUnit)
            textualUnit != BankSmsUnit.UNKNOWN -> textualUnit
            // Do not infer Rial when both currencies occur in different fields, or when
            // an amount is present but its currency is genuinely ambiguous.
            profile != null && bankTemplateMatched && financialKind && amount != null &&
                !hasAnyCurrencyMarker -> BankSmsUnit.RIAL
            else -> BankSmsUnit.UNKNOWN
        }
        val unitSource = when {
            explicitUnit == "ریال" -> BankSmsUnitSource.EXPLICIT_RIAL
            explicitUnit == "تومان" -> BankSmsUnitSource.EXPLICIT_TOMAN
            textualUnit == BankSmsUnit.RIAL -> BankSmsUnitSource.EXPLICIT_RIAL
            textualUnit == BankSmsUnit.TOMAN -> BankSmsUnitSource.EXPLICIT_TOMAN
            unit == BankSmsUnit.RIAL && profile != null && bankTemplateMatched ->
                BankSmsUnitSource.BANK_DEFAULT_RIAL
            else -> BankSmsUnitSource.UNKNOWN
        }
        val signedMarker = accountStatement?.groupValues?.get(2).orEmpty()
            .ifBlank { accountStatement?.groupValues?.get(4).orEmpty() }
            .ifBlank { compactStatement?.groupValues?.get(1).orEmpty() }
        val direction = when {
            blueDebit != null || blueExpense != null -> BankSmsDirection.OUTFLOW
            blueCredit != null -> BankSmsDirection.INFLOW
            signedMarker == "+" -> BankSmsDirection.INFLOW
            signedMarker == "-" -> BankSmsDirection.OUTFLOW
            kind in setOf(BankSmsKind.PURCHASE, BankSmsKind.WITHDRAWAL, BankSmsKind.ATM_WITHDRAWAL, BankSmsKind.BANK_FEE) ->
                BankSmsDirection.OUTFLOW
            kind in setOf(BankSmsKind.DEPOSIT, BankSmsKind.TRANSFER_IN) ->
                BankSmsDirection.INFLOW
            kind == BankSmsKind.TRANSFER_OUT && listOf("واریز", "دریافت", "به حساب شما").any(text::contains) ->
                BankSmsDirection.INFLOW
            kind == BankSmsKind.TRANSFER_OUT && listOf("برداشت", "از حساب شما", "پرداخت").any(text::contains) ->
                BankSmsDirection.OUTFLOW
            else -> BankSmsDirection.UNKNOWN
        }
        val reported = balancePattern.find(text)?.let { parseNumber(it.groupValues[1]) }
            ?: compactStatement?.groupValues?.getOrNull(3)?.let(::parseNumber)
        val available = availablePattern.find(text)?.let { parseNumber(it.groupValues[1]) }
        val blocked = blockedPattern.find(text)?.let { parseNumber(it.groupValues[1]) }
        val cardNumber = longCardPattern.find(text)?.value?.filter(Char::isDigit)?.takeLast(4)
            ?: cardPattern.find(text)?.groupValues?.getOrNull(1)
        val maskedAccount = Regex("(?:حساب|شماره\\s*حساب)\\s*[:：-]?\\s*(?:\\*+|x+)?([0-9]{4,6})", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.getOrNull(1)?.takeLast(4)?.let { "••••$it" }
        val txAt = parseTransactionDate(text)
        val hasType = kind !in setOf(BankSmsKind.UNKNOWN, BankSmsKind.NON_FINANCIAL, BankSmsKind.SECURITY_CODE)
        val hasValue = amount != null || reported != null || available != null || blocked != null
        val templateMatched = bankTemplateMatched
        val transferDirectionKnown = kind !in setOf(BankSmsKind.TRANSFER_IN, BankSmsKind.TRANSFER_OUT) ||
            direction != BankSmsDirection.UNKNOWN
        val confidence = when {
            profile != null && financialKind && amount != null && amount > 0L &&
                unit != BankSmsUnit.UNKNOWN && templateMatched && transferDirectionKnown -> BankSmsConfidence.HIGH
            hasType && amount != null && amount > 0L && unit != BankSmsUnit.UNKNOWN -> BankSmsConfidence.MEDIUM
            else -> BankSmsConfidence.LOW
        }
        val status = when {
            kind == BankSmsKind.NON_FINANCIAL || kind == BankSmsKind.FAILED -> BankSmsStatus.IGNORED
            kind == BankSmsKind.UNKNOWN || confidence == BankSmsConfidence.LOW ||
                (kind in setOf(BankSmsKind.TRANSFER_IN, BankSmsKind.TRANSFER_OUT) && direction == BankSmsDirection.UNKNOWN) -> BankSmsStatus.SUSPICIOUS
            else -> BankSmsStatus.PENDING
        }
        val safe = financialKind && amount != null && amount > 0L && unit != BankSmsUnit.UNKNOWN &&
            (kind !in setOf(BankSmsKind.TRANSFER_IN, BankSmsKind.TRANSFER_OUT) || direction != BankSmsDirection.UNKNOWN)
        val maskedText = longCardPattern.replace(text) { match ->
            "شماره کارت: •••• •••• •••• " + match.value.filter(Char::isDigit).takeLast(4)
        }
        val item = BankSmsRecord(
            id = fingerprint.take(32), fingerprint = fingerprint, sender = sender.take(120),
            bankId = profile?.id, bankName = profile?.bankName ?: "بانک شناسایی‌نشده", kind = kind,
            amount = amount, amountUnit = unit, amountUnitSource = unitSource, direction = direction,
            transactionAt = txAt, receivedAt = receivedAt,
            lastFourDigits = cardNumber, maskedAccountNumber = maskedAccount, reference = reference?.take(80),
            reportedBalance = reported, availableBalance = available, blockedBalance = blocked,
            confidence = confidence, status = status, rawText = maskedText.take(5000),
            note = when {
                kind == BankSmsKind.BALANCE -> "موجودی بانک جدا از ماندهٔ دفتر نگه‌داری می‌شود."
                kind in setOf(BankSmsKind.TRANSFER_IN, BankSmsKind.TRANSFER_OUT) && direction == BankSmsDirection.UNKNOWN ->
                    "جهت انتقال از متن پیامک قطعی نیست؛ پیش از ثبت، واریز یا برداشت را انتخاب کن."
                unit == BankSmsUnit.UNKNOWN && amount != null -> "واحد پول مشخص نشد؛ پیش از ثبت، واحد را تعیین کن."
                unitSource == BankSmsUnitSource.BANK_DEFAULT_RIAL ->
                    "واحد ریال از قالب بانکی شناخته‌شده استنباط شد؛ پیش از ثبت بررسی کن."
                profile == null -> "بانک شناسایی نشد؛ بانک و حساب را دستی متصل کن."
                else -> ""
            }
        )
        val keepInAssistant = shouldKeepInAssistant(
            sender, text, profile, kind, amount, reported, available, blocked
        )
        return BankSmsParseResult(item, status != BankSmsStatus.IGNORED, safe, keepInAssistant)
    }

    fun toToman(amount: Long, unit: BankSmsUnit): Long? = when (unit) {
        BankSmsUnit.TOMAN -> amount
        BankSmsUnit.RIAL -> if (amount % 10L == 0L) amount / 10L else null
        BankSmsUnit.UNKNOWN -> null
    }

    private fun parseNumber(value: String): Long? =
        value.replace(",", "").replace("٬", "").replace("٫", "").replace(".", "")
            .filter(Char::isDigit).toLongOrNull()

    private fun parseUnit(value: String?): BankSmsUnit = when (value?.trim()) {
        "تومان" -> BankSmsUnit.TOMAN
        "ریال" -> BankSmsUnit.RIAL
        else -> BankSmsUnit.UNKNOWN
    }

    private fun inferUnit(text: String): BankSmsUnit {
        val rial = text.contains("ریال")
        val toman = text.contains("تومان")
        return when { rial && !toman -> BankSmsUnit.RIAL; toman && !rial -> BankSmsUnit.TOMAN; else -> BankSmsUnit.UNKNOWN }
    }

    private fun parseTransactionDate(text: String): Long? {
        val match = datePattern.find(text) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        val hour = match.groupValues[4].toIntOrNull() ?: 0
        val minute = match.groupValues[5].toIntOrNull() ?: 0
        val second = match.groupValues[6].toIntOrNull() ?: 0
        if (month !in 1..12 || day !in 1..31 || hour !in 0..23 || minute !in 0..59 || second !in 0..59) return null
        return runCatching {
            val persian = year in 1300..1499
            val pattern = if (match.groupValues[4].isBlank()) "yyyy/MM/dd" else "yyyy/MM/dd HH:mm:ss"
            val dateText = if (match.groupValues[4].isBlank()) {
                year.toString() + "/" + month + "/" + day
            } else {
                year.toString() + "/" + month + "/" + day + " " + hour + ":" + minute + ":" + second
            }
            val locale = if (persian) Locale.forLanguageTag("fa-IR-u-ca-persian") else Locale.US
            SimpleDateFormat(pattern, locale).apply { isLenient = false; timeZone = TimeZone.getDefault() }.parse(dateText)?.time
        }.getOrNull()
    }
}

object BankAccountMatcher {
    fun match(record: BankSmsRecord, links: List<BankAccountLink>, cards: List<BankCard>): String? {
        if (!record.lastFourDigits.isNullOrBlank()) {
            val matchingCards = cards.filter { it.active && it.lastFourDigits == record.lastFourDigits }
            val cardMatches = matchingCards.mapNotNull { card ->
                links.firstOrNull {
                    it.id == card.bankAccountId && (record.bankId.isNullOrBlank() || it.bankId == record.bankId)
                }?.id
            }.distinct()
            if (cardMatches.size == 1) return cardMatches.single()
            if (cardMatches.size > 1 || matchingCards.isNotEmpty()) return null
        }
        return links.filter { it.bankId == record.bankId }.map { it.id }.distinct().singleOrNull()
    }
}

object TransactionReconciliationEngine {
    fun findInternalTransferPairs(
        records: List<BankSmsRecord>,
        links: List<BankAccountLink>,
        cards: List<BankCard>,
        windowMillis: Long = 24L * 60L * 60L * 1000L
    ): List<BankSmsTransferPair> {
        val pending = records.filter {
            it.status == BankSmsStatus.PENDING &&
                it.kind in setOf(BankSmsKind.TRANSFER_OUT, BankSmsKind.TRANSFER_IN) &&
                it.amount != null
        }
        val result = mutableListOf<BankSmsTransferPair>()
        val used = mutableSetOf<String>()

        fun compatible(outgoing: BankSmsRecord, incoming: BankSmsRecord): Boolean {
            if (outgoing.kind != BankSmsKind.TRANSFER_OUT ||
                incoming.kind != BankSmsKind.TRANSFER_IN || outgoing.id == incoming.id) return false
            val outAmount = BankSmsParser.toToman(outgoing.amount ?: return false, outgoing.amountUnit) ?: return false
            val inAmount = BankSmsParser.toToman(incoming.amount ?: return false, incoming.amountUnit) ?: return false
            if (outAmount != inAmount) return false
            if (!outgoing.reference.isNullOrBlank() && !incoming.reference.isNullOrBlank() &&
                outgoing.reference != incoming.reference) return false
            val outTime = outgoing.transactionAt ?: outgoing.receivedAt
            val inTime = incoming.transactionAt ?: incoming.receivedAt
            return kotlin.math.abs(inTime - outTime) <= windowMillis
        }

        pending.filter { it.kind == BankSmsKind.TRANSFER_OUT }.forEach { outgoing ->
            if (outgoing.id in used) return@forEach
            val sourceId = BankAccountMatcher.match(outgoing, links, cards) ?: return@forEach
            val source = links.firstOrNull { it.id == sourceId } ?: return@forEach
            val amount = BankSmsParser.toToman(outgoing.amount ?: return@forEach, outgoing.amountUnit)
                ?: return@forEach

            val candidates = pending.filter { it.id !in used && compatible(outgoing, it) }
            if (candidates.size != 1) return@forEach
            val incoming = candidates.single()

            // Do not guess when another pending outgoing message could pair with this incoming message.
            val competingOutgoing = pending.any { candidate ->
                candidate.id !in used && candidate.id != outgoing.id && compatible(candidate, incoming)
            }
            if (competingOutgoing) return@forEach

            val destinationId = BankAccountMatcher.match(incoming, links, cards) ?: return@forEach
            val destination = links.firstOrNull { it.id == destinationId } ?: return@forEach
            if (source.financeAccountId == destination.financeAccountId) return@forEach

            result += BankSmsTransferPair(outgoing, incoming, sourceId, destinationId, amount)
            used += outgoing.id
            used += incoming.id
        }
        return result
    }

    fun balanceDifference(ledgerBalance: Long, reportedBalance: Long?): Long? =
        reportedBalance?.minus(ledgerBalance)
}
