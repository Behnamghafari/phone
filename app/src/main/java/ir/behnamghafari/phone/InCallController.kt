package ir.behnamghafari.phone

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.IdentityHashMap

data class InCallOther(
    val key: Int,
    val number: String,
    val displayName: String,
    val state: Int
)

data class InCallUiState(
    val number: String = "",
    val displayName: String = "",
    val state: Int = Call.STATE_NEW,
    val isMuted: Boolean = false,
    val audioRoute: Int = CallAudioState.ROUTE_EARPIECE,
    val canHold: Boolean = false,
    val connectedAt: Long = 0L,
    val ended: Boolean = false,
    val isSpam: Boolean = false,
    val otherCalls: List<InCallOther> = emptyList()
)

object InCallController {
    var uiState by mutableStateOf(InCallUiState())
        private set

    private var service: InCallService? = null
    private val calls = mutableListOf<Call>()
    private val callbacks = IdentityHashMap<Call, Call.Callback>()
    private var activeCall: Call? = null
    private var previousNonSpeakerRoute: Int = CallAudioState.ROUTE_EARPIECE

    fun attach(owner: InCallService, call: Call) {
        service = owner
        if (!calls.contains(call)) {
            calls.add(call)
            val callback = object : Call.Callback() {
                override fun onStateChanged(call: Call, state: Int) {
                    when {
                        state == Call.STATE_RINGING -> activeCall = call
                        activeCall === call && (state == Call.STATE_HOLDING || state == Call.STATE_DISCONNECTED) ->
                            activeCall = chooseNextCall()
                        activeCall == null -> activeCall = call
                        activeCall?.state == Call.STATE_HOLDING && state == Call.STATE_ACTIVE ->
                            activeCall = call
                    }
                    publish()
                }
                override fun onDetailsChanged(call: Call, details: Call.Details) = publish()
                override fun onCallDestroyed(call: Call) = detach(call)
            }
            callbacks[call] = callback
            call.registerCallback(callback)
        }
        if (activeCall == null || call.state == Call.STATE_RINGING) activeCall = call
        publish()
    }

    fun detach(call: Call) {
        if (activeCall === call && CallRecordingManager.isRecording) service?.let { CallRecordingManager.stop(it) }
        callbacks.remove(call)?.let { call.unregisterCallback(it) }
        calls.remove(call)
        if (activeCall === call) activeCall = chooseNextCall()
        if (calls.isEmpty()) {
            activeCall = null
            service = null
            uiState = uiState.copy(state = Call.STATE_DISCONNECTED, ended = true, otherCalls = emptyList())
        } else publish()
    }

    private fun chooseNextCall(): Call? =
        calls.firstOrNull { it.state == Call.STATE_RINGING }
            ?: calls.firstOrNull { it.state == Call.STATE_ACTIVE }
            ?: calls.firstOrNull { it.state == Call.STATE_HOLDING }
            ?: calls.lastOrNull()

    private fun publish() {
        val call = activeCall ?: return
        if (call.state == Call.STATE_DISCONNECTED && CallRecordingManager.isRecording) service?.let { CallRecordingManager.stop(it) }
        val details = call.details
        val handle = details.handle?.schemeSpecificPart.orEmpty()
        val name = details.callerDisplayName?.takeIf { it.isNotBlank() } ?: lookupContactName(handle)
        val audio = service?.callAudioState
        audio?.route?.takeIf { it != CallAudioState.ROUTE_SPEAKER }?.let { previousNonSpeakerRoute = it }
        val others = calls.filter { it !== call }.map {
            val otherNumber = it.details.handle?.schemeSpecificPart.orEmpty()
            InCallOther(it.hashCode(), otherNumber,
                it.details.callerDisplayName?.takeIf(String::isNotBlank) ?: lookupContactName(otherNumber), it.state)
        }
        uiState = InCallUiState(
            number = handle,
            displayName = name,
            state = call.state,
            isMuted = audio?.isMuted ?: uiState.isMuted,
            audioRoute = audio?.route ?: uiState.audioRoute,
            canHold = call.details.can(Call.Details.CAPABILITY_HOLD),
            connectedAt = details.connectTimeMillis,
            ended = call.state == Call.STATE_DISCONNECTED,
            isSpam = SpamNumberStore.read(service ?: return).contains(PhoneNumberMatcher.normalize(handle)),
            otherCalls = others
        )
    }

    fun onAudioStateChanged(audio: CallAudioState) {
        if (audio.route != CallAudioState.ROUTE_SPEAKER) previousNonSpeakerRoute = audio.route
        uiState = uiState.copy(isMuted = audio.isMuted, audioRoute = audio.route)
    }

    fun selectCall(key: Int) {
        val target = calls.firstOrNull { it.hashCode() == key } ?: return
        val current = activeCall
        if (current !== target && CallRecordingManager.isRecording) service?.let { CallRecordingManager.stop(it) }
        // Keep the ringing call selected so answer/reject controls remain visible.
        if (current?.state == Call.STATE_RINGING || current === target) return
        if (current?.state == Call.STATE_ACTIVE && current.details.can(Call.Details.CAPABILITY_HOLD)) {
            runCatching { current.hold() }
        }
        activeCall = target
        if (target.state == Call.STATE_HOLDING) runCatching { target.unhold() }
        publish()
    }

    private fun lookupContactName(number: String): String {
        if (number.isBlank()) return ""
        val owner = service ?: return ""
        return runCatching {
            val uri = android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI.buildUpon()
                .appendPath(number).build()
            owner.contentResolver.query(uri,
                arrayOf(android.provider.ContactsContract.PhoneLookup.DISPLAY_NAME),
                null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
            } ?: ""
        }.getOrDefault("")
    }

    fun answer() { activeCall?.answer(VideoProfile.STATE_AUDIO_ONLY) }
    fun reject() { activeCall?.reject(false, null) }
    fun hangUp() { activeCall?.disconnect() }
    fun toggleHold() {
        val call = activeCall ?: return
        if (!call.details.can(Call.Details.CAPABILITY_HOLD)) return
        if (call.state == Call.STATE_HOLDING) call.unhold() else call.hold()
    }
    fun toggleMute() {
        val owner = service ?: return
        owner.setMuted(!uiState.isMuted)
    }
    fun toggleSpeaker() {
        val owner = service ?: return
        val available = owner.callAudioState?.supportedRouteMask ?: return
        val speakerOn = uiState.audioRoute == CallAudioState.ROUTE_SPEAKER
        if (!speakerOn && (available and CallAudioState.ROUTE_SPEAKER) != 0) {
            if (uiState.audioRoute != CallAudioState.ROUTE_SPEAKER) previousNonSpeakerRoute = uiState.audioRoute
            owner.setAudioRoute(CallAudioState.ROUTE_SPEAKER)
        } else if (speakerOn) {
            val fallback = previousNonSpeakerRoute.takeIf { (available and it) != 0 } ?: when {
                (available and CallAudioState.ROUTE_EARPIECE) != 0 -> CallAudioState.ROUTE_EARPIECE
                (available and CallAudioState.ROUTE_WIRED_HEADSET) != 0 -> CallAudioState.ROUTE_WIRED_HEADSET
                (available and CallAudioState.ROUTE_BLUETOOTH) != 0 -> CallAudioState.ROUTE_BLUETOOTH
                else -> return
            }
            owner.setAudioRoute(fallback)
        }
    }
    fun playDtmf(digit: Char) {
        if (digit in "0123456789*#") activeCall?.playDtmfTone(digit)
    }
    fun stopDtmf() { activeCall?.stopDtmfTone() }
}
