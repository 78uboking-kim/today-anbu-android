package kr.anbu.today

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * 폰 안에만 저장하는 0.1 버전 저장소. 가족에게 알리는 기능은 서버가 필요해서 아직 없다.
 */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("anbu", Context.MODE_PRIVATE)

    private fun today(): String = LocalDate.now().toString()

    // "2026-12-14|08:12" 형태. 날짜가 오늘이 아니면 오늘은 아직 확인 전이다.
    private var stamp by mutableStateOf(prefs.getString("checked", "") ?: "")
    private var moodStamp by mutableStateOf(prefs.getString("mood", "") ?: "")
    private var medsDate by mutableStateOf(prefs.getString("meds", "") ?: "")

    /** 도우미의 답과 배우기 설명을 소리로 읽어 줄지. 처음에는 켜 둔다. */
    var voiceOut by mutableStateOf(prefs.getBoolean("voiceOut", true))
        private set

    fun updateVoiceOut(value: Boolean) {
        voiceOut = value
        prefs.edit().putBoolean("voiceOut", value).apply()
    }

    val checkedToday: Boolean get() = stamp.startsWith(today())
    val checkedTime: String get() = stamp.substringAfter("|", "")

    /** "2026-12-14|good" 형태에서 오늘 것만 돌려준다. */
    val moodToday: String get() = if (moodStamp.startsWith(today())) moodStamp.substringAfter("|", "") else ""
    val medsToday: Boolean get() = medsDate == today()

    fun checkIn() {
        val time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        stamp = "${today()}|$time"
        prefs.edit().putString("checked", stamp).apply()
    }

    fun setMood(value: String) {
        moodStamp = "${today()}|$value"
        prefs.edit().putString("mood", moodStamp).apply()
    }

    fun toggleMeds() {
        medsDate = if (medsToday) "" else today()
        prefs.edit().putString("meds", medsDate).apply()
    }

    val lessonsDone = mutableStateListOf<String>().apply {
        addAll(prefs.getStringSet("lessons", emptySet()) ?: emptySet())
    }

    fun finishLesson(id: String) {
        if (id !in lessonsDone) lessonsDone.add(id)
        prefs.edit().putStringSet("lessons", lessonsDone.toSet()).apply()
    }

    fun phone(name: String): String = prefs.getString("tel_$name", "") ?: ""

    fun setPhone(name: String, value: String) {
        prefs.edit().putString("tel_$name", value.filter { it.isDigit() || it == '-' || it == '+' }).apply()
    }
}
