package com.moth.app.measurement

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentAppsTest {
    @Test fun `major UPI apps are payment apps`() {
        listOf(
            "com.google.android.apps.nbu.paisa.user", "com.phonepe.app", "net.one97.paytm", "in.org.npci.upiapp",
            "com.dreamplug.androidapp", "com.mobikwik_new", "money.super.payments", "com.fampay.in",
        ).forEach { assertTrue(it, PaymentApps.isPaymentApp(it)) }
    }

    @Test fun `bank and wallet apps are payment apps, named or not`() {
        listOf(
            "com.sbi.lotusintouch", "com.snapwork.hdfc", "com.csam.icici.bank.imobile", "com.axis.mobile",
            "com.msf.kbank.mobile", "com.samsung.android.spay", "com.google.android.apps.walletnfcrel",
            // Not in the list: caught by a word in a segment.
            "com.example.netbanking", "in.somebank.mobile", "com.example.payments", "com.example.bhimpay",
            "com.example.upiapp", "org.example.mobileupi",
        ).forEach { assertTrue(it, PaymentApps.isPaymentApp(it)) }
    }

    @Test fun `watched apps and Moth itself are never payment apps`() {
        listOf(
            "com.instagram.android", "com.google.android.youtube", "com.facebook.katana", "com.instagram.barcelona",
            "com.twitter.android", "com.moth.app", "com.moth.app.capture",
        ).forEach { assertFalse(it, PaymentApps.isPaymentApp(it)) }
        assertFalse(PaymentApps.isPaymentApp("org.example.ownpay", ownPackage = "org.example.ownpay"))
    }

    @Test fun `everyday apps and system windows are not payment apps`() {
        listOf(
            "com.android.systemui", "android", "com.android.settings", "com.whatsapp", "com.google.android.gm",
            "com.google.android.apps.photos", "com.sec.android.app.launcher", "com.android.chrome",
            "com.spotify.music", "com.samsung.android.honeyboard", "com.google.android.inputmethod.latin",
            // "upi" inside a word is not a UPI app.
            "com.example.cupid", "com.example.groupies",
        ).forEach { assertFalse(it, PaymentApps.isPaymentApp(it)) }
    }

    @Test fun `missing or oversized names are not payment apps`() {
        assertFalse(PaymentApps.isPaymentApp(null))
        assertFalse(PaymentApps.isPaymentApp(""))
        assertFalse(PaymentApps.isPaymentApp("com.example.bank" + "x".repeat(300)))
    }
}
