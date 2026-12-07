package com.moth.app.measurement

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/** Capture mode exists only in the local capture build; this variant leaves the service disabled. */
internal object TesterCalibration {
    fun configure(service: AccessibilityService): Boolean = false
    fun record(event: AccessibilityEvent) = Unit
    fun stop() = Unit
    fun pausedForPayment() = Unit
}
