package com.example.chess.audio

import android.content.Context
import android.media.AudioAttributes
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** Turns the words on screen into words that sound right when read out loud. */
object Narration {
    // Pictures, arrows and symbols that a voice would read as "light bulb" or "right arrow".
    private val NOT_SPOKEN = Regex("[\\p{So}\\p{Sk}\\u200D\\uFE0F\\u20E3\\u2190-\\u21FF]")
    private val SPACES = Regex("\\s+")

    fun clean(text: String): String = NOT_SPOKEN.replace(text, " ").replace(SPACES, " ").trim()
}

/** Picks Sir Hops' voice: a British man, if the device has one. The text-to-speech engine doesn't say who is a man, so go by the voice's name. */
object VoiceChoice {
    private val MALE_NAME = Regex("\\b(male|daniel|arthur|oliver|george|ryan|thomas|alfie|reed|rishi|james|david|mark|guy|alex|fred|eric|andrew|brian|christopher|roger)\\b", RegexOption.IGNORE_CASE)
    private val FEMALE_NAME = Regex("\\b(female|hazel|susan|libby|sonia|maisie|kate|serena|martha|stephanie|fiona|samantha|karen|moira|tessa|victoria|emily|zira|jenny|aria|michelle|ava|emma|ana|allison|joanna)\\b", RegexOption.IGNORE_CASE)

    // Google's voices are named like "en-gb-x-rjs-local". The three letters say which voice it is: rjs, gbb and gbd are men,
    // and gba, gbc and fis are women.
    private val CODE = Regex("-x-([a-z]{3})")
    private val MALE_CODES = setOf("rjs", "gbb", "gbd")
    private val FEMALE_CODES = setOf("gba", "gbc", "fis")

    /** How well a voice suits Sir Hops: a British man is best, and a voice that runs on the device beats one on a server. */
    fun score(name: String, languageTag: String, onDevice: Boolean): Int {
        var score = if (languageTag.replace('_', '-').equals("en-GB", ignoreCase = true)) 100 else 0
        val code = CODE.find(name.lowercase())?.groupValues?.get(1)
        val male = code in MALE_CODES || MALE_NAME.containsMatchIn(name)
        val female = code in FEMALE_CODES || FEMALE_NAME.containsMatchIn(name)
        if (male && !female) score += 60
        if (female) score -= 60
        if (onDevice) score += 5
        return score
    }
}

/**
 * Sir Hops' voice: reads lesson instructions aloud with the device's own text-to-speech engine, so the app ships with no
 * recordings and children who can't read yet can still follow along. One instance is shared by every lesson screen.
 */
class Narrator private constructor(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    private var owner: Any? = null
    private val recent = HashMap<String, Long>()

    /** False when this device has no voice we can use, so the screen can hide its "Listen" button. */
    var available by mutableStateOf(true)
        private set

    init {
        tts = try {
            TextToSpeech(context) { status -> onReady(status) }
        } catch (_: Exception) {
            available = false
            null
        }
    }

    private fun onReady(status: Int) {
        val engine = tts
        if (status != TextToSpeech.SUCCESS || engine == null) {
            available = false
            return
        }
        // British English first, then US English, then whatever the device speaks.
        var result = engine.setLanguage(Locale.UK)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            result = engine.setLanguage(Locale.US)
        }
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            result = engine.setLanguage(Locale.getDefault())
        }
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            available = false
            return
        }
        chooseVoice(engine)?.let { voice -> runCatching { engine.voice = voice } }
        engine.setSpeechRate(0.92f)
        engine.setPitch(0.95f) // a little lower, so a man's voice stays warm and doesn't squeak
        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        ready = true
        pending?.let {
            pending = null
            engine.speak(it, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE)
        }
    }

    /** The best English voice on the device for Sir Hops, or null to keep the engine's own choice. */
    private fun chooseVoice(engine: TextToSpeech): Voice? = try {
        engine.voices
            ?.filter { it.locale.language == "en" }
            ?.maxByOrNull { VoiceChoice.score(it.name, it.locale.toLanguageTag(), onDevice = !it.isNetworkConnectionRequired) }
            // A plain American voice would only replace the engine's own American voice, so leave it be.
            ?.takeIf { VoiceChoice.score(it.name, it.locale.toLanguageTag(), onDevice = false) > 0 }
    } catch (_: Exception) {
        null
    }

    /** A lesson screen takes over the voice. Lines read a moment ago are fair game again. */
    fun attach(screen: Any) {
        owner = screen
        recent.clear()
    }

    /** Silences the voice, unless a newer screen has already taken over (screens are swapped, not stacked, between lessons). */
    fun detach(screen: Any) {
        if (owner !== screen) return
        owner = null
        stop()
    }

    /**
     * Reads [text] out loud, interrupting whatever is being said. A line that was just read isn't repeated (the coach says
     * the same instruction again after every ordinary move) unless the child asked for it with [force].
     */
    fun say(text: String, force: Boolean = false) {
        val spoken = Narration.clean(text)
        if (spoken.isEmpty() || !available) return
        val now = SystemClock.elapsedRealtime()
        if (!force && now - (recent[spoken] ?: -REPEAT_GAP_MS) < REPEAT_GAP_MS) return
        recent[spoken] = now
        val engine = tts
        if (!ready || engine == null) {
            pending = spoken
            return
        }
        engine.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE)
    }

    fun stop() {
        pending = null
        if (ready) tts?.stop()
    }

    companion object {
        private const val UTTERANCE = "sir-hops"
        private const val REPEAT_GAP_MS = 25_000L

        @Volatile private var instance: Narrator? = null

        fun get(context: Context): Narrator =
            instance ?: synchronized(this) {
                instance ?: Narrator(context.applicationContext).also { instance = it }
            }
    }
}
