package com.moth.app.measurement

import android.content.Context
import androidx.core.content.edit
import com.moth.app.SetupRun

/**
 * Payment and bank apps that refuse to pay while an accessibility service from outside the Play Store is switched on
 * (MTH-047). Google Pay India blocks payments when it finds "unknown or unauthorised" apps with active accessibility
 * permissions, to stop remote phone takeover scams, and developers report PhonePe, Paytm and bank apps doing the same.
 * They check that a service is switched on, not what it does, so Moth switches its own service off as soon as one of
 * these apps comes to the front, and the person switches it back on after paying.
 *
 * Only the package name of an accessibility event is compared. Which payment app it was is never stored, logged,
 * shown or sent.
 */
object PaymentApps {
    /** Known UPI, wallet and bank apps used in India. Names a heuristic below would miss, or that it might later. */
    private val known = setOf(
        "com.google.android.apps.nbu.paisa.user", // Google Pay
        "com.phonepe.app",
        "net.one97.paytm",
        "in.org.npci.upiapp", // BHIM
        "com.dreamplug.androidapp", // CRED
        "com.mobikwik_new",
        "com.freecharge.android",
        "money.super.payments", // super.money
        "com.naviapp", // Navi
        "com.nextbillion.groww", // Groww (UPI)
        "com.fampay.in", // FamPay
        "com.epifi.paisa", // Fi
        "money.jupiter",
        "indwin.c3.shareapp", // slice
        "com.myairtelapp", // Airtel Thanks (Airtel Payments Bank UPI)
        "com.sbi.upi", // BHIM SBI Pay
        "com.sbi.lotusintouch", // YONO SBI
        "com.sbi.SBIFreedomPlus", // YONO Lite SBI
        "com.snapwork.hdfc", // HDFC Bank
        "com.enstage.wibmo.hdfc", // PayZapp
        "com.csam.icici.bank.imobile", // ICICI iMobile Pay
        "com.axis.mobile",
        "com.msf.kbank.mobile", // Kotak
        "com.bankofbaroda.mconnect", // bob World
        "com.canarabank.mobility",
        "com.idfcfirstbank.optimus",
        "com.samsung.android.spay", // Samsung Wallet
        "com.google.android.apps.walletnfcrel", // Google Wallet
        "com.paypal.android.p2pmobile",
    )

    /** Words in a package name segment that mark a payment, wallet or bank app the list above does not name. */
    private val segmentWords = listOf("bank", "pay", "paisa", "wallet", "bhim")

    /**
     * True when [packageName] belongs to a payment or bank app. Moth itself and the apps the counter watches are never
     * payment apps. A false match only switches the counter off until the person switches it back on; a miss lets a
     * payment app see the service switched on, so the match leans wide.
     */
    fun isPaymentApp(packageName: CharSequence?, ownPackage: String? = null): Boolean {
        val name = packageName?.takeIf { it.length in 1..256 }?.toString() ?: return false
        if (name == ownPackage || name.startsWith("com.moth.app") || name in SetupRun.watchedPackages) return false
        if (name in known) return true
        return name.lowercase().split('.', '_').any { segment ->
            segmentWords.any { it in segment } || segment.startsWith("upi") || segment.endsWith("upi")
        }
    }
}

/**
 * Whether Moth switched its counter off for a payment app and it has not been switched back on since (MTH-047), so
 * the Counter tab can offer to switch it back on without walking through first-time setup again. Only this one flag
 * is kept, in Moth's private storage: never which app, when, or anything about the payment.
 */
object PaymentPause {
    private const val FILE = "moth_counter_pause"
    private const val KEY = "paused_for_payment"

    /** Written synchronously: the service switches itself off right after, and the process may end soon after that. */
    fun mark(context: Context) { prefs(context).edit(commit = true) { putBoolean(KEY, true) } }

    fun clear(context: Context) { if (isPaused(context)) prefs(context).edit { remove(KEY) } }

    fun isPaused(context: Context): Boolean = prefs(context).getBoolean(KEY, false)

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}
