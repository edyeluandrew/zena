package com.example.zena.ui.main

import com.example.zena.data.model.ConversationState

data class MainUiState(
    val conversationState: ConversationState = ConversationState.IDLE,
    val statusMessage: String = "Hold to speak",
    val confirmationPrompt: String = "",
    val followUpQuestion: String = "",     // current follow-up question being asked
    val lastResponse: String = "",
    val partialTranscript: String = "",    // live display of what Zena hears
    val isLoading: Boolean = false,
    val error: String? = null
)
