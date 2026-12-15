package ir.behnamghafari.phone

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class InCallUiState(
    val number: String = "",
    val displayName: String = "",
    val state: Int = Call.STATE_NEW,
    val isMuted: Boolean = false,
    val audioRoute: Int = CallAudioState.ROUTE_EARPIECE,
    val canHold: Boolean = false,
    val connectedAt: Long = 0L,
    val ended: Boolean = false
)

object InCallController {
    var uiState by mutableStateOf(InCallUiState())
        private set
    private var service: InCallService? = null
    private var activeCall: Call? = null

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) = publish(call)
        override fun onDetailsChanged(call: Call, details: Call.Details) = publish(call)
    }

    fun attach(owner: InCallService, call: Call) {
        service = owner
        activeCall?.unregisterCallback(callback)
        activeCall = call
        uiState = InCallUiState(ended = false)
        call.registerCallback(callback)
        publish(call)
    }

    fun detach(call: Call) {
        if (activeCall === call) {
            call.unregisterCallback(callback)
            activeCall = null
            service = null
            uiState = uiState.copy(state = Call.STATE_DISCONNECTED, ended = true)
        }
    }

    private fun publish(call: Call) {
        val details = call.details
        val handle = details.handle?.schemeSpecificPart.orEmpty()
        val name = details.callerDisplayName?.takeIf { it.isNotBlank() }
            ?: lookupContactName(handle)
        val audio = service?.callAudioState
        uiState = uiState.copy(
            number = handle,
            displayName = name,
            state = call.state,
            isMuted = audio?.isMuted ?: uiState.isMuted,
            audioRoute = audio?.route ?: uiState.audioRoute,
            canHold = call.details.hasProperty(Call.Details.PROPERTY_CONFERENCE) ||
                call.details.hasCapability(Call.Details.CAPABILITY_HOLD),
            connectedAt = details.connectTimeMillis
        )
    }

    private fun lookupContactName(number: String): String {
        if (number.isBlank()) return ""
        val owner = service ?: return ""
        return runCatching {
            val uri = android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI.buildUpon()
                .appendPath(number).build()
            owner.contentResolver.query(
                uri,
                arrayOf(android.provider.ContactsContract.PhoneLookup.DISPLAY_NAME),
                null, null, null
            )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else "" } ?: ""
        }.getOrDefault("")
    }

    fun answer() { activeCall?.answer(VideoProfile.STATE_AUDIO_ONLY) }
    fun reject() { activeCall?.disconnect() }
    fun hangUp() { activeCall?.disconnect() }
    fun toggleHold() {
        val call = activeCall ?: return
        if (call.state == Call.STATE_HOLDING) call.unhold() else call.hold()
    }
    fun toggleMute() {
        val owner = service ?: return
        val next = !uiState.isMuted
        owner.setMuted(next)
        uiState = uiState.copy(isMuted = next)
    }
    fun toggleSpeaker() {
        val owner = service ?: return
        val speakerOn = uiState.audioRoute == CallAudioState.ROUTE_SPEAKER
        owner.setAudioRoute(if (speakerOn) CallAudioState.ROUTE_EARPIECE else CallAudioState.ROUTE_SPEAKER)
        uiState = uiState.copy(audioRoute = if (speakerOn) CallAudioState.ROUTE_EARPIECE else CallAudioState.ROUTE_SPEAKER)
    }
}
