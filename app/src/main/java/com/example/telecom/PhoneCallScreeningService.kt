package com.example.telecom

import android.telecom.Call
import android.telecom.CallScreeningService
import com.example.data.CallerIdEngine
import com.example.data.CallerTrustLevel
import com.example.data.local.AppDatabase
import com.example.data.model.CallType
import com.example.data.preferences.ThemePreferences
import com.example.data.repository.LiquidCallRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Play-Policy Compliant Android CallScreeningService.
 * When the user grants the Android Caller ID & Spam role (ROLE_CALL_SCREENING),
 * Android Telecom invokes onScreenCall() for real incoming calls with zero dangerous permissions.
 */
class PhoneCallScreeningService : CallScreeningService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        val incomingNumber = callDetails.handle?.schemeSpecificPart.orEmpty()
        if (incomingNumber.isBlank()) {
            respondToCall(callDetails, CallResponse.Builder().setDisallowCall(false).build())
            return
        }

        serviceScope.launch {
            val response = try {
                val db = AppDatabase.getInstance(applicationContext)
                val prefs = ThemePreferences(applicationContext)
                val repo = LiquidCallRepository(db, prefs)

                val settings = prefs.themeSettings.first()
                val contacts = repo.contacts.first()
                val blocked = repo.blockedNumbers.first()

                val identity = CallerIdEngine.identify(
                    phoneNumber = incomingNumber,
                    contacts = contacts,
                    blockedNumbers = blocked
                )

                val shouldAutoBlock = settings.autoBlockSpam &&
                    (identity.trustLevel == CallerTrustLevel.BLOCKED_SPAM ||
                        (identity.trustLevel == CallerTrustLevel.SUSPECTED_SPAM && identity.spamRiskScore >= 85))

                if (shouldAutoBlock) {
                    repo.blockNumber(
                        phoneNumber = incomingNumber,
                        label = identity.displayName,
                        reason = identity.category
                    )
                    repo.logCall(
                        phoneNumber = incomingNumber,
                        contact = null,
                        callType = CallType.MISSED,
                        durationSeconds = 0,
                        isSpamBlocked = true
                    )
                    CallResponse.Builder()
                        .setDisallowCall(true)
                        .setRejectCall(true)
                        .setSkipCallLog(false)
                        .setSkipNotification(true)
                        .build()
                } else {
                    CallResponse.Builder()
                        .setDisallowCall(false)
                        .setRejectCall(false)
                        .build()
                }
            } catch (_: Exception) {
                CallResponse.Builder()
                    .setDisallowCall(false)
                    .build()
            }

            respondToCall(callDetails, response)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
