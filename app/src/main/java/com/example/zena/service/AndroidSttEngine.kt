package com.example.zena.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

sealed class SttResult {
    object Idle : SttResult()
    data class Partial(val text: String) : SttResult()
    data class Final(val text: String) : SttResult()
    data class Error(val message: String) : SttResult()
}

@Singleton
class AndroidSttEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var recognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _result = MutableStateFlow<SttResult>(SttResult.Idle)
    val result: StateFlow<SttResult> = _result

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening

    private var lastLanguage: String = "en-US"
    private var retryCount = 0
    private val maxRetries = 2

    companion object {
        // ERROR_SERVER_DISCONNECTED = 11 (API 31+), not defined in older SDKs
        private const val ERROR_SERVER_DISCONNECTED = 11
    }

    fun startListening(language: String = "en-US") {
        lastLanguage = language
        // SpeechRecognizer MUST be created and used on the main thread
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _result.value = SttResult.Error("Speech recognition not available on this device")
                return@post
            }

            // Destroy previous instance if any
            recognizer?.destroy()
            recognizer = null

            recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer?.setRecognitionListener(object : RecognitionListener {

                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _result.value = SttResult.Idle
                    Log.d("AndroidSttEngine", "Ready for speech")
                }

                override fun onBeginningOfSpeech() {
                    Log.d("AndroidSttEngine", "User started speaking")
                }

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _isListening.value = false
                    Log.d("AndroidSttEngine", "User stopped speaking")
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Try again."
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_CLIENT -> "Recognizer was cancelled"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission needed"
                        SpeechRecognizer.ERROR_NETWORK -> "Network error"
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                        SpeechRecognizer.ERROR_SERVER -> "Server error"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy. Try again."
                        ERROR_SERVER_DISCONNECTED -> "Service disconnected"
                        else -> "Speech error ($error)"
                    }
                    Log.e("AndroidSttEngine", "Error: $msg (code=$error)")

                    // Transient errors that should be silently retried
                    val isTransient = error == SpeechRecognizer.ERROR_CLIENT
                            || error == ERROR_SERVER_DISCONNECTED
                            || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY

                    if (isTransient && retryCount < maxRetries) {
                        retryCount++
                        Log.d("AndroidSttEngine", "Transient error $error — auto-retry $retryCount/$maxRetries")
                        // Small delay then restart
                        mainHandler.postDelayed({ startListening(lastLanguage) }, 300)
                        return
                    }

                    // Don't surface CLIENT cancel to UI (normal when we destroy/restart)
                    if (error != SpeechRecognizer.ERROR_CLIENT) {
                        _result.value = SttResult.Error(msg)
                    }
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    retryCount = 0
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val transcript = matches?.firstOrNull()
                    if (!transcript.isNullOrBlank()) {
                        _result.value = SttResult.Final(transcript)
                        Log.d("AndroidSttEngine", "Final: $transcript")
                    } else {
                        _result.value = SttResult.Error("No speech recognized. Try again.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull()
                    if (!partial.isNullOrBlank()) {
                        _result.value = SttResult.Partial(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                // Generous silence windows — let the user pause between words
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1000L)
            }

            _result.value = SttResult.Idle
            recognizer?.startListening(intent)
        }
    }

    fun stopListening() {
        mainHandler.post {
            recognizer?.stopListening()
        }
    }

    fun cancel() {
        mainHandler.post {
            recognizer?.cancel()
            _isListening.value = false
        }
    }

    fun reset() {
        _result.value = SttResult.Idle
        _isListening.value = false
    }

    fun destroy() {
        mainHandler.post {
            recognizer?.destroy()
            recognizer = null
        }
        _isListening.value = false
        _result.value = SttResult.Idle
    }
}
