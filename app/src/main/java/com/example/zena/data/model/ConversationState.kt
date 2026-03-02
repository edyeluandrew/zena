package com.example.zena.data.model

enum class ConversationState {
    IDLE,           // Waiting. Mic button is available.
    LISTENING,      // User is holding mic. Recording audio.
    PROCESSING,     // Audio sent to STT + intent API. Awaiting response.
    AWAITING_INFO,  // Intent incomplete. Zena is asking a follow-up question.
    CONFIRMING,     // Intent complete. Zena reads back action. Waiting for "Yee".
    EXECUTING,      // Confirmed. Running the action (call, USSD, SMS, etc.)
    SPEAKING,       // TTS audio is playing back to user.
    ERROR           // Something failed. Spoken error delivered. Returning to IDLE.
}
