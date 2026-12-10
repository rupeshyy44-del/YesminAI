package com.yesmin.ai.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.yesmin.ai.data.local.SecurityManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

class VoiceEngine(
    private val context: Context,
    private val securityManager: SecurityManager
) {
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking

    private val _availableFemaleVoices = MutableStateFlow<List<Voice>>(emptyList())
    val availableFemaleVoices: StateFlow<List<Voice>> = _availableFemaleVoices

    var continuousMode: Boolean = false
    private var onSpeechResultCallback: ((String) -> Unit)? = null

    init { initTts() }

    private fun initTts() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale("hi", "IN"))
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.US)
                }
                val voices = tts?.voices?.filter {
                    (it.locale.language == "hi" || it.locale.language == "en") &&
                    (it.name.contains("female", true) || it.name.contains("-hie-", true) ||
                     it.name.contains("-hi-", true) || it.name.contains("sfg", true))
                }?.sortedBy { it.name } ?: emptyList()

                _availableFemaleVoices.value = voices
                val chosen = voices.find { it.name == securityManager.selectedVoiceName } ?: voices.firstOrNull()
                if (chosen != null) tts?.voice = chosen
                applyVoiceSettings()
            }
        }

        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { _isSpeaking.value = true }
            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                if (continuousMode) {
                    android.os.Handler(context.mainLooper).postDelayed({
                        onSpeechResultCallback?.let { startListening(it) }
                    }, 400)
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { _isSpeaking.value = false }
        })
    }

    fun applyVoiceSettings() {
        tts?.setPitch(securityManager.voicePitch)
        tts?.setSpeechRate(securityManager.voiceSpeed)
        val saved = securityManager.selectedVoiceName
        if (saved.isNotBlank()) tts?.voices?.find { it.name == saved }?.let { tts?.voice = it }
    }

    fun speak(text: String) {
        val clean = text.replace(Regex("```[\\s\(\S\)]*?```"), " मैंने कोड स्क्रीन पर लिख दिया है। ")
            .replace(Regex("[*#`_]"), "").trim()
        if (clean.isBlank()) return
        applyVoiceSettings()
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, Bundle(), "YESMIN_TTS")
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun startListening(onResult: (String) -> Unit) {
        onSpeechResultCallback = onResult
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { _isListening.value = true }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { _isListening.value = false }
                override fun onError(error: Int) { _isListening.value = false }
                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) onResult(spoken)
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        }
        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        _isListening.value = false
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        speechRecognizer?.destroy()
    }
}
