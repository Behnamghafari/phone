package ir.behnamghafari.phone

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class CallRecording(
    val id: String,
    val number: String,
    val displayName: String,
    val createdAt: Long,
    val durationMillis: Long,
    val fileName: String
)

object CallRecordingManager {
    var revision by mutableIntStateOf(0)
        private set
    var isRecording by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf("")
        private set

    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null
    private var activeNumber = ""
    private var activeName = ""
    private var startedAt = 0L

    @Suppress("DEPRECATION")
    private fun createRecorder(context: Context): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()

    @Synchronized
    fun start(context: Context, number: String, displayName: String): Boolean {
        if (isRecording) return false
        errorMessage = ""
        return try {
            val directory = File(context.filesDir, "call_recordings").apply { mkdirs() }
            val file = File(directory, "${System.currentTimeMillis()}-${UUID.randomUUID()}.m4a")
            val mediaRecorder = createRecorder(context)
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mediaRecorder.setAudioEncodingBitRate(96000)
            mediaRecorder.setAudioSamplingRate(44100)
            mediaRecorder.setOutputFile(file.absolutePath)
            mediaRecorder.prepare()
            mediaRecorder.start()
            recorder = mediaRecorder
            activeFile = file
            activeNumber = number
            activeName = displayName
            startedAt = System.currentTimeMillis()
            isRecording = true
            true
        } catch (error: Exception) {
            runCatching { recorder?.release() }
            recorder = null
            activeFile?.delete()
            activeFile = null
            errorMessage = error.localizedMessage ?: "ضبط صدا شروع نشد."
            isRecording = false
            false
        }
    }

    @Synchronized
    fun stop(context: Context) {
        val current = recorder ?: return
        val file = activeFile
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L)
        runCatching { current.stop() }
        runCatching { current.reset() }
        runCatching { current.release() }
        recorder = null
        activeFile = null
        isRecording = false
        if (file != null && file.exists() && file.length() > 1024L && elapsed >= 1000L) {
            val recording = CallRecording(
                UUID.randomUUID().toString(), activeNumber, activeName,
                startedAt, elapsed, file.name
            )
            val all = readAll(context).toMutableList()
            all.add(recording)
            saveAll(context, all)
            revision++
        } else {
            file?.delete()
            errorMessage = "فایل ضبط‌شده قابل ذخیره نبود."
        }
        activeNumber = ""
        activeName = ""
        startedAt = 0L
    }

    fun recordingsFor(context: Context, numbers: List<String>): List<CallRecording> {
        val normalized = numbers.map(PhoneNumberMatcher::normalize).filter(String::isNotBlank).toSet()
        return readAll(context).filter { PhoneNumberMatcher.normalize(it.number) in normalized }
            .sortedByDescending { it.createdAt }
    }

    fun fileFor(context: Context, recording: CallRecording): File =
        File(File(context.filesDir, "call_recordings"), recording.fileName)

    private fun readAll(context: Context): List<CallRecording> = runCatching {
        val json = context.getSharedPreferences("call_recordings", Context.MODE_PRIVATE)
            .getString("items", "[]") ?: "[]"
        val array = JSONArray(json)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(CallRecording(
                    item.getString("id"), item.getString("number"),
                    item.optString("displayName"), item.getLong("createdAt"),
                    item.getLong("durationMillis"), item.getString("fileName")
                ))
            }
        }
    }.getOrDefault(emptyList())

    private fun saveAll(context: Context, recordings: List<CallRecording>) {
        val array = JSONArray()
        recordings.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id)
                put("number", item.number)
                put("displayName", item.displayName)
                put("createdAt", item.createdAt)
                put("durationMillis", item.durationMillis)
                put("fileName", item.fileName)
            })
        }
        context.getSharedPreferences("call_recordings", Context.MODE_PRIVATE)
            .edit().putString("items", array.toString()).apply()
    }
}
