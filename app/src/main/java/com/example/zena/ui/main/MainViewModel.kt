package com.example.zena.ui.main

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.zena.data.model.ActionType
import com.example.zena.data.model.ConversationContext
import com.example.zena.data.model.ConversationState
import com.example.zena.data.model.FollowUpStep
import com.example.zena.data.model.ZenaIntent
import com.example.zena.data.model.ZenaResult
import com.example.zena.data.repository.ZenaRepository
import com.example.zena.domain.executor.ActionRouter
import com.example.zena.domain.followup.FollowUpManager
import com.example.zena.domain.followup.FollowUpResult
import com.example.zena.service.AndroidSttEngine
import com.example.zena.service.SttResult
import com.example.zena.service.ZenaTtsPlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: ZenaRepository,
    private val actionRouter: ActionRouter,
    private val ttsPlayer: ZenaTtsPlayer,
    private val sttEngine: AndroidSttEngine,
    private val followUpManager: FollowUpManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var lastIntent: ZenaIntent? = null
    private var conversationContext: ConversationContext? = null

    // Lifecycle awareness — SpeechRecognizer only works in foreground
    private var isInForeground = false
    private var pendingAutoListen = false
    private var followUpRetryCount = 0
    private val maxFollowUpRetries = 5

    companion object {
        private const val TAG = "MainViewModel"
    }

    init {
        ttsPlayer.initialize()

        // When TTS finishes speaking, decide what to do next
        viewModelScope.launch {
            ttsPlayer.isSpeaking.collect { speaking ->
                if (!speaking && _uiState.value.conversationState == ConversationState.SPEAKING) {
                    delay(400)
                    val ctx = conversationContext
                    if (ctx != null) {
                        // We're in a follow-up flow — auto-start listening
                        tryAutoListen()
                    } else {
                        resetToIdle()
                    }
                }
            }
        }

        // Observe real STT results
        viewModelScope.launch {
            sttEngine.result.collect { sttResult ->
                when (sttResult) {
                    is SttResult.Partial -> {
                        _uiState.update {
                            it.copy(
                                partialTranscript = sttResult.text,
                                statusMessage = "\"${sttResult.text}\""
                            )
                        }
                    }
                    is SttResult.Final -> {
                        followUpRetryCount = 0 // reset on success
                        val ctx = conversationContext
                        if (ctx != null) {
                            processFollowUp(ctx, sttResult.text)
                        } else {
                            processTranscript(sttResult.text)
                        }
                    }
                    is SttResult.Error -> {
                        handleSttError(sttResult.message)
                    }
                    is SttResult.Idle -> { /* no-op */ }
                }
            }
        }
    }

    // ── Lifecycle callbacks (called by MainActivity) ─────────────────

    fun onAppResumed() {
        Log.d(TAG, "onAppResumed — pendingAutoListen=$pendingAutoListen, context=${conversationContext?.step}")
        isInForeground = true
        if (pendingAutoListen && conversationContext != null) {
            pendingAutoListen = false
            Log.d(TAG, "Resuming auto-listen after returning to foreground")
            // Small delay to let the UI settle
            viewModelScope.launch {
                delay(600)
                autoListen()
            }
        }
    }

    fun onAppPaused() {
        Log.d(TAG, "onAppPaused")
        isInForeground = false
        // If we're currently listening during a follow-up, cancel and defer
        if (conversationContext != null &&
            (_uiState.value.conversationState == ConversationState.AWAITING_INFO ||
             _uiState.value.conversationState == ConversationState.LISTENING)) {
            Log.d(TAG, "Pausing follow-up — will resume on return")
            sttEngine.cancel()
            pendingAutoListen = true
            // Show a waiting state
            _uiState.update {
                it.copy(
                    conversationState = ConversationState.AWAITING_INFO,
                    statusMessage = it.followUpQuestion.ifEmpty { "Come back to continue..." },
                    partialTranscript = ""
                )
            }
        }
    }

    // ── Mic button actions ───────────────────────────────────────────

    fun onMicPressed() {
        ttsPlayer.stop()
        sttEngine.reset()
        pendingAutoListen = false
        followUpRetryCount = 0
        // If user taps mic during follow-up, keep the context but restart STT
        _uiState.update {
            it.copy(
                conversationState = ConversationState.LISTENING,
                statusMessage = "Listening...",
                partialTranscript = "",
                error = null
            )
        }
        sttEngine.startListening("en-US")
    }

    fun onMicReleased() {
        // Let the recognizer auto-finish on silence
    }

    // ── Process a fresh voice command (no follow-up context) ─────────

    private fun processTranscript(transcript: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    conversationState = ConversationState.PROCESSING,
                    statusMessage = "\"$transcript\"",
                    partialTranscript = transcript
                )
            }

            val result = repository.parseIntent(transcript, "en")

            when (result) {
                is ZenaResult.Success -> {
                    val intent = result.data
                    lastIntent = intent

                    if (intent.confirmationPrompt.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                conversationState = ConversationState.ERROR,
                                statusMessage = "I didn't understand that",
                                error = "Unknown command: $transcript"
                            )
                        }
                        ttsPlayer.speak("I didn't understand that. Please try again.")
                        delay(2500)
                        resetToIdle()
                        return@launch
                    }

                    _uiState.update {
                        it.copy(
                            conversationState = ConversationState.CONFIRMING,
                            statusMessage = "Confirm?",
                            confirmationPrompt = intent.confirmationPrompt,
                            partialTranscript = ""
                        )
                    }
                    ttsPlayer.speak(intent.confirmationPrompt)
                }

                is ZenaResult.Error -> {
                    _uiState.update {
                        it.copy(
                            conversationState = ConversationState.ERROR,
                            statusMessage = result.spokenError,
                            error = result.message
                        )
                    }
                    ttsPlayer.speak(result.spokenError)
                    delay(2500)
                    resetToIdle()
                }

                is ZenaResult.Loading -> { /* no-op */ }
            }
        }
    }

    // ── Process a response during multi-turn follow-up ───────────────

    private fun processFollowUp(ctx: ConversationContext, transcript: String) {
        viewModelScope.launch {
            Log.d(TAG, "processFollowUp: step=${ctx.step}, transcript=$transcript")

            _uiState.update {
                it.copy(
                    conversationState = ConversationState.PROCESSING,
                    statusMessage = "\"$transcript\"",
                    partialTranscript = transcript
                )
            }

            when (val result = followUpManager.processResponse(ctx, transcript)) {
                is FollowUpResult.AskMore -> {
                    Log.d(TAG, "AskMore: ${result.question}")
                    conversationContext = result.updatedContext
                    speakFollowUp(result.question)
                }

                is FollowUpResult.ReadyToConfirm -> {
                    Log.d(TAG, "ReadyToConfirm: ${result.intent.confirmationPrompt}")
                    lastIntent = result.intent
                    _uiState.update {
                        it.copy(
                            conversationState = ConversationState.CONFIRMING,
                            statusMessage = "Confirm?",
                            confirmationPrompt = result.intent.confirmationPrompt,
                            followUpQuestion = "",
                            partialTranscript = ""
                        )
                    }
                    ttsPlayer.speak(result.intent.confirmationPrompt)
                }

                is FollowUpResult.Exit -> {
                    Log.d(TAG, "Exit: ${result.message}")
                    conversationContext = null
                    _uiState.update {
                        it.copy(
                            conversationState = ConversationState.SPEAKING,
                            statusMessage = "Zena speaking...",
                            lastResponse = result.message,
                            followUpQuestion = "",
                            partialTranscript = ""
                        )
                    }
                    ttsPlayer.speak(result.message)
                }

                is FollowUpResult.NewCommand -> {
                    Log.d(TAG, "NewCommand: ${result.transcript}")
                    conversationContext = null
                    processTranscript(result.transcript)
                }
            }
        }
    }

    // ── Confirm + Execute ────────────────────────────────────────────

    fun onConfirm() {
        val intent = lastIntent ?: run { resetToIdle(); return }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    conversationState = ConversationState.EXECUTING,
                    statusMessage = "Executing...",
                    confirmationPrompt = ""
                )
            }

            when (val result = actionRouter.route(intent)) {
                is ZenaResult.Success -> {
                    handleExecutionSuccess(intent, result.data)
                }

                is ZenaResult.Error -> {
                    conversationContext = null
                    _uiState.update {
                        it.copy(
                            conversationState = ConversationState.ERROR,
                            statusMessage = result.spokenError,
                            error = result.message
                        )
                    }
                    ttsPlayer.speak(result.spokenError)
                    delay(2500)
                    resetToIdle()
                }

                is ZenaResult.Loading -> { /* no-op */ }
            }
        }
    }

    /**
     * After successful execution, check for app-specific follow-ups
     * or fall back to "Anything else?"
     */
    private fun handleExecutionSuccess(intent: ZenaIntent, responseText: String) {
        followUpRetryCount = 0

        val followUp = if (intent.action == ActionType.OPEN_APP) {
            followUpManager.getAppFollowUp(intent.message ?: "")
        } else {
            null
        }

        if (followUp != null) {
            val (question, ctx) = followUp
            conversationContext = ctx
            val fullResponse = "$responseText. $question"
            _uiState.update {
                it.copy(
                    conversationState = ConversationState.SPEAKING,
                    statusMessage = "Zena speaking...",
                    lastResponse = fullResponse,
                    followUpQuestion = question,
                    partialTranscript = ""
                )
            }
            ttsPlayer.speak(fullResponse)
            Log.d(TAG, "App follow-up: $question")
        } else {
            // Generic "Anything else?" after every action
            conversationContext = ConversationContext(step = FollowUpStep.ANYTHING_ELSE)
            val fullResponse = "$responseText. Anything else?"
            _uiState.update {
                it.copy(
                    conversationState = ConversationState.SPEAKING,
                    statusMessage = "Zena speaking...",
                    lastResponse = fullResponse,
                    followUpQuestion = "Anything else?",
                    partialTranscript = ""
                )
            }
            ttsPlayer.speak(fullResponse)
            Log.d(TAG, "Generic follow-up: Anything else?")
        }
    }

    fun onCancel() {
        ttsPlayer.stop()
        sttEngine.cancel()
        sttEngine.reset()
        conversationContext = null
        pendingAutoListen = false
        followUpRetryCount = 0
        _uiState.update {
            MainUiState(
                lastResponse = it.lastResponse
            )
        }
    }

    // ── Auto-listen (for follow-up flow) ─────────────────────────────

    /**
     * Tries to auto-listen. If the app is in the background (e.g. after
     * opening WhatsApp), defers listening until the user comes back.
     */
    private fun tryAutoListen() {
        if (isInForeground) {
            autoListen()
        } else {
            Log.d(TAG, "App in background — deferring auto-listen until resume")
            pendingAutoListen = true
            _uiState.update {
                it.copy(
                    conversationState = ConversationState.AWAITING_INFO,
                    statusMessage = it.followUpQuestion.ifEmpty { "Come back to Zena to continue..." },
                    partialTranscript = ""
                )
            }
        }
    }

    private fun autoListen() {
        Log.d(TAG, "autoListen: entering AWAITING_INFO, foreground=$isInForeground")
        sttEngine.reset()
        _uiState.update {
            it.copy(
                conversationState = ConversationState.AWAITING_INFO,
                statusMessage = it.followUpQuestion.ifEmpty { "Listening..." },
                partialTranscript = "",
                error = null
            )
        }
        sttEngine.startListening("en-US")
    }

    /**
     * Speak a follow-up question. When TTS finishes, the isSpeaking
     * collector will call tryAutoListen() because conversationContext != null.
     */
    private fun speakFollowUp(question: String) {
        _uiState.update {
            it.copy(
                conversationState = ConversationState.SPEAKING,
                statusMessage = "Zena speaking...",
                lastResponse = question,
                followUpQuestion = question,
                partialTranscript = ""
            )
        }
        ttsPlayer.speak(question)
    }

    // ── Handle STT errors with context awareness ─────────────────────

    private fun handleSttError(errorMessage: String) {
        viewModelScope.launch {
            val ctx = conversationContext
            val isInFollowUp = ctx != null &&
                (_uiState.value.conversationState == ConversationState.AWAITING_INFO ||
                 _uiState.value.conversationState == ConversationState.LISTENING)

            val isTimeoutError = errorMessage.contains("Try again", ignoreCase = true) ||
                errorMessage.contains("No speech", ignoreCase = true) ||
                errorMessage.contains("Didn't catch", ignoreCase = true)

            if (isInFollowUp && isTimeoutError && followUpRetryCount < maxFollowUpRetries) {
                followUpRetryCount++
                Log.d(TAG, "STT timeout during follow-up — retry $followUpRetryCount/$maxFollowUpRetries")
                delay(300)
                tryAutoListen()
            } else if (isInFollowUp && !isInForeground) {
                // Background — just defer, don't count as error
                Log.d(TAG, "STT error in background during follow-up — deferring")
                pendingAutoListen = true
            } else {
                // Normal error handling — too many retries or non-timeout error
                conversationContext = null
                followUpRetryCount = 0
                _uiState.update {
                    it.copy(
                        conversationState = ConversationState.ERROR,
                        statusMessage = errorMessage,
                        error = errorMessage,
                        partialTranscript = "",
                        followUpQuestion = ""
                    )
                }
                ttsPlayer.speak(errorMessage)
                delay(2500)
                resetToIdle()
            }
        }
    }

    // ── Reset ────────────────────────────────────────────────────────

    private fun resetToIdle() {
        conversationContext = null
        pendingAutoListen = false
        followUpRetryCount = 0
        _uiState.update {
            it.copy(
                conversationState = ConversationState.IDLE,
                statusMessage = "Hold to speak",
                confirmationPrompt = "",
                followUpQuestion = "",
                partialTranscript = "",
                error = null
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsPlayer.shutdown()
        sttEngine.destroy()
    }
}
