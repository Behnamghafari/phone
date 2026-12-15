package ir.behnamghafari.phone.telecom

import android.content.Intent
import android.net.Uri
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import ir.behnamghafari.phone.InCallActivity
import ir.behnamghafari.phone.InCallController

class PhoneInCallService : InCallService() {
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        InCallController.attach(this, call)
        val intent = Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            data = call.details.handle ?: Uri.EMPTY
        }
        startActivity(intent)
    }

    override fun onCallRemoved(call: Call) {
        InCallController.detach(call)
        super.onCallRemoved(call)
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        InCallController.onAudioStateChanged(audioState)
    }
}
