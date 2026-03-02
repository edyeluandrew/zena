package com.example.zena.data.model

/**
 * Tracks state during multi-turn conversations.
 * e.g. After opening WhatsApp → asking who to message → asking what to say → confirm → execute.
 */
data class ConversationContext(
    val activeApp: String? = null,
    val pendingAction: ActionType? = null,
    val step: FollowUpStep = FollowUpStep.NONE,
    val contact: String? = null,
    val message: String? = null,
    val searchQuery: String? = null
)

enum class FollowUpStep {
    NONE,              // No follow-up in progress
    AWAITING_ACTION,   // "What would you like to do?" (WhatsApp, etc.)
    AWAITING_CONTACT,  // "Who to?"
    AWAITING_MESSAGE,  // "What's the message?"
    AWAITING_SEARCH,   // "What to search for?"
    ANYTHING_ELSE      // "Anything else?" (after every execution)
}
