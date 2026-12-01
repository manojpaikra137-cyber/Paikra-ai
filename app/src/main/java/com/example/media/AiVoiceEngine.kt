package com.example.media

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.ai.NarratorVoiceProfile
import com.example.ai.VoicePersona
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import java.util.UUID

private const val TAG = "AiVoiceEngine"

class AiVoiceEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var initDeferred: CompletableDeferred<Boolean>? = null
    private val completionCallbacks = mutableMapOf<String, () -> Unit>()

    suspend fun ensureInitialized(): Boolean = withContext(Dispatchers.Main) {
        if (tts != null && initDeferred?.isCompleted == true) {
            return@withContext initDeferred?.await() == true
        }
        val deferred = CompletableDeferred<Boolean>()
        initDeferred = deferred
        tts = TextToSpeech(context.applicationContext) { status ->
            val ok = status == TextToSpeech.SUCCESS
            if (!ok) {
                Log.e(TAG, "TextToSpeech init failed with status=$status")
            }
            deferred.complete(ok)
        }.apply {
            setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    utteranceId?.let { id ->
                        completionCallbacks.remove(id)?.invoke()
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    utteranceId?.let { id ->
                        completionCallbacks.remove(id)?.invoke()
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    Log.e(TAG, "TTS utterance error code=$errorCode for $utteranceId")
                    utteranceId?.let { id ->
                        completionCallbacks.remove(id)?.invoke()
                    }
                }
            })
        }
        deferred.await()
    }

    fun isHindiSupported(): Boolean {
        val engine = tts ?: return false
        val res = engine.isLanguageAvailable(Locale("hi", "IN"))
        return res >= TextToSpeech.LANG_AVAILABLE
    }

    private fun configureVoice(
        languageCode: String,
        pitch: Float,
        rate: Float,
        voiceProfile: NarratorVoiceProfile = NarratorVoiceProfile.FEMALE
    ) {
        val engine = tts ?: return
        val targetLocale = if (languageCode == "hi") {
            Locale("hi", "IN")
        } else {
            Locale("en", "US")
        }
        val availability = engine.isLanguageAvailable(targetLocale)
        val activeLocale = if (availability >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = targetLocale
            targetLocale
        } else {
            if (languageCode == "hi") {
                engine.language = Locale.US
            }
            Locale.US
        }

        // Attempt to match an installed system Voice matching the requested gender/profile
        runCatching {
            val voices = engine.voices.orEmpty().filter { v ->
                v.locale.language == activeLocale.language && !v.isNetworkConnectionRequired
            }
            if (voices.isNotEmpty()) {
                val keywords = when (voiceProfile) {
                    NarratorVoiceProfile.MALE, NarratorVoiceProfile.ELDER -> listOf("male", "man", "guy", "daniel", "david", "rishi", "iol", "sfg", "tpd")
                    NarratorVoiceProfile.FEMALE -> listOf("female", "woman", "girl", "samantha", "karen", "neerja", "sfg", "hia", "hid")
                    NarratorVoiceProfile.CHILD -> listOf("child", "kid", "girl", "female")
                }
                val matched = voices.firstOrNull { v ->
                    val nameLower = v.name.lowercase(Locale.ROOT)
                    val featLower = v.features.joinToString(" ").lowercase(Locale.ROOT)
                    keywords.any { kw ->
                        if (voiceProfile == NarratorVoiceProfile.MALE || voiceProfile == NarratorVoiceProfile.ELDER) {
                            (nameLower.contains(kw) || featLower.contains(kw)) && !nameLower.contains("female") && !featLower.contains("female")
                        } else {
                            nameLower.contains(kw) || featLower.contains(kw)
                        }
                    }
                }
                if (matched != null) {
                    engine.voice = matched
                }
            }
        }

        engine.setPitch(pitch.coerceIn(0.6f, 1.5f))
        engine.setSpeechRate(rate.coerceIn(0.6f, 1.5f))
    }

    suspend fun speak(
        text: String,
        languageCode: String,
        pitch: Float = NarratorVoiceProfile.FEMALE.defaultPitch,
        rate: Float = NarratorVoiceProfile.FEMALE.defaultRate,
        voiceProfile: NarratorVoiceProfile = NarratorVoiceProfile.FEMALE,
        onComplete: (() -> Unit)? = null
    ) {
        if (text.isBlank()) {
            onComplete?.invoke()
            return
        }
        val ready = ensureInitialized()
        if (!ready) {
            onComplete?.invoke()
            return
        }
        withContext(Dispatchers.Main) {
            configureVoice(languageCode, pitch, rate, voiceProfile)
            val utteranceId = UUID.randomUUID().toString()
            if (onComplete != null) {
                completionCallbacks[utteranceId] = onComplete
            }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    fun stop() {
        completionCallbacks.clear()
        tts?.stop()
    }

    suspend fun synthesizeToWav(
        text: String,
        languageCode: String,
        pitch: Float,
        rate: Float,
        outputFile: File,
        voiceProfile: NarratorVoiceProfile = NarratorVoiceProfile.FEMALE
    ): Boolean {
        if (text.isBlank()) return false
        val ready = ensureInitialized()
        if (!ready) return false

        outputFile.parentFile?.mkdirs()
        if (outputFile.exists()) outputFile.delete()

        val doneDeferred = CompletableDeferred<Boolean>()
        val utteranceId = "synth_${UUID.randomUUID()}"

        withContext(Dispatchers.Main) {
            configureVoice(languageCode, pitch, rate, voiceProfile)
            completionCallbacks[utteranceId] = {
                doneDeferred.complete(outputFile.exists() && outputFile.length() > 44L)
            }
            val params = Bundle()
            val result = tts?.synthesizeToFile(text, params, outputFile, utteranceId)
            if (result != TextToSpeech.SUCCESS) {
                completionCallbacks.remove(utteranceId)
                doneDeferred.complete(false)
            }
        }

        return withTimeoutOrNull(20_000L) {
            doneDeferred.await()
        } ?: false
    }

    fun shutdown() {
        completionCallbacks.clear()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
