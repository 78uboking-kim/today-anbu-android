package kr.anbu.today

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * 폰에 들어 있는 음성 합성(TTS)으로 한국어 문장을 읽어 준다.
 * 초기화가 끝나기 전에 요청한 문장은 하나만 기억해 두었다가 준비되면 읽는다.
 */
class Speaker(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var waiting: String? = null

    /** 이 폰에 한국어 음성이 없으면 true. 화면에 안내를 띄우는 데 쓴다. */
    var unavailable by mutableStateOf(false)
        private set

    init {
        tts = TextToSpeech(context) { status ->
            val engine = tts
            if (status == TextToSpeech.SUCCESS && engine != null) {
                val result = engine.setLanguage(Locale.KOREAN)
                ready = result >= TextToSpeech.LANG_AVAILABLE
                unavailable = !ready
                waiting?.let { text ->
                    waiting = null
                    if (ready) engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "anbu")
                }
            } else {
                unavailable = true
            }
        }
    }

    fun speak(text: String) {
        if (ready) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "anbu")
        } else {
            waiting = text
        }
    }

    fun stop() {
        waiting = null
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
