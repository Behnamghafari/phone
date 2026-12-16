package ir.behnamghafari.phone

import android.telecom.Call
import android.telecom.CallScreeningService

/**
 * Android invokes this service for incoming calls when the user grants the
 * Call Screening role. Only numbers explicitly placed in the local block list
 * are rejected; spam reports alone never trigger automatic blocking.
 */
class PhoneCallScreeningService : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        val number = details.handle?.schemeSpecificPart.orEmpty()
        val blocked = number.isNotBlank() && BlockedNumberStore.isBlocked(this, number)
        val response = if (blocked) {
            CallScreeningService.CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(true)
                .build()
        } else {
            CallScreeningService.CallResponse.Builder().build()
        }
        respondToCall(details, response)
    }
}
