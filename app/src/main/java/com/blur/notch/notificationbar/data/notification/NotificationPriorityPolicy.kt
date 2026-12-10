package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationInfo

/**
 * Classifies notifications that deserve the live-activity compact treatment
 * and instant heads-up interrupt over ongoing background activities.
 *
 * Includes navigation, calls, alarms, timers, as well as critical
 * financial transactions (UPI, banking debit/credit) and OTP verification codes.
 */
object NotificationPriorityPolicy {

    private val priorityCategories = setOf(
        "navigation",
        "call",
        "missed_call",
        "transport",
        "alarm",
        "timer",
        "stopwatch"
    )

    val upiAndFinancePackages = setOf(
        "com.google.android.apps.nbu.paisa.user", // Google Pay
        "com.phonepe.app",                       // PhonePe
        "net.one97.paytm",                       // Paytm
        "in.org.npci.upiapp",                    // BHIM UPI
        "com.sbi.upi",                           // SBI YONO / Pay
        "com.icicibank.pockets",                 // Pockets
        "com.csam.icici.bank.imobile",           // iMobile
        "com.hdfcbank.payzapp",                  // PayZapp
        "com.axis.mobile",                       // Axis Mobile
        "com.bankofbaroda.mconnect",             // BoB Mobile
        "com.kotak.mbusiness",                   // Kotak 811
        "com.cred.club",                         // CRED
        "com.mobikwik_new",                      // MobiKwik
        "com.freecharge.android"                 // Freecharge
    )

    val messagingPackages = setOf(
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.samsung.android.messaging",
        "com.whatsapp",
        "org.telegram.messenger",
        "com.facebook.orca"
    )

    private val otpKeyword = Regex(
        """\b(otp|one[ -]time (password|passcode|code)|verification code|security code|auth(entication)? code|secret code|login code|passcode)\b""",
        RegexOption.IGNORE_CASE
    )
    private val otpRegex = Regex("""\b\d{4,8}\b""")

    private val amountRegex = Regex("""(₹|\brs\.?|\binr|\$|€|£)\s?\d""", RegexOption.IGNORE_CASE)
    private val paymentPhrase = Regex(
        """\b(credited|debited|upi ref|payment (received|successful)|transaction alert|withdrawn|money received)\b""",
        RegexOption.IGNORE_CASE
    )
    private val accountContext = Regex("""\b(bank|upi|a/c|acct|account|card)\b""", RegexOption.IGNORE_CASE)

    fun evaluateOtp(title: String, text: String, expandedText: String): Boolean {
        val copy = "$title\n$text\n$expandedText"
        return otpKeyword.containsMatchIn(copy) && otpRegex.containsMatchIn(copy)
    }

    fun evaluateFinancial(packageName: String, title: String, text: String, expandedText: String): Boolean {
        val pkg = packageName.lowercase()
        if (upiAndFinancePackages.any { pkg.contains(it) }) return true
        val copy = "$title\n$text\n$expandedText"
        return paymentPhrase.containsMatchIn(copy) ||
            (amountRegex.containsMatchIn(copy) && accountContext.containsMatchIn(copy))
    }

    fun isOtp(notification: NotificationInfo): Boolean =
        if (notification.isOtp) true else evaluateOtp(notification.title, notification.text, notification.expandedText)

    fun isFinancialTransaction(notification: NotificationInfo): Boolean =
        if (notification.isFinancial) true else evaluateFinancial(notification.packageName, notification.title, notification.text, notification.expandedText)

    fun isFinancialOrOtp(notification: NotificationInfo): Boolean =
        (notification.isOtp || notification.isFinancial) || isOtp(notification) || isFinancialTransaction(notification)

    fun isPriority(notification: NotificationInfo): Boolean =
        notification.isPriority ||
            notification.isOngoing ||
            notification.category in priorityCategories ||
            notification.title.contains("incoming call", ignoreCase = true) ||
            CallNotificationPolicy.isMissedCall(notification) ||
            isFinancialOrOtp(notification)

    fun recommendedDisplaySeconds(notification: NotificationInfo, userSeconds: Int): Int {
        if (isFinancialOrOtp(notification)) {
            return maxOf(userSeconds, 8) // Guarantee at least 8s for OTP/financial alerts
        }
        return userSeconds
    }
}
