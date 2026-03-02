package com.example.zena.domain.followup

import com.example.zena.data.model.ActionType
import com.example.zena.data.model.ConversationContext
import com.example.zena.data.model.FollowUpStep
import com.example.zena.data.model.ZenaIntent
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Result of processing a follow-up user response.
 */
sealed class FollowUpResult {
    /** Need more info — ask another question, then auto-listen again. */
    data class AskMore(
        val question: String,
        val updatedContext: ConversationContext
    ) : FollowUpResult()

    /** All info gathered — present the intent for confirmation. */
    data class ReadyToConfirm(val intent: ZenaIntent) : FollowUpResult()

    /** User wants to stop ("no", "done", "nothing"). Go IDLE. */
    data class Exit(val message: String) : FollowUpResult()

    /** Not a follow-up answer — treat as a brand-new command. */
    data class NewCommand(val transcript: String) : FollowUpResult()
}

/**
 * Manages the multi-turn follow-up conversation logic.
 *
 * After Zena executes an action (e.g. "Open WhatsApp"), the FollowUpManager
 * determines what question to ask next and processes each user response
 * until we have a complete intent or the user exits.
 *
 * Example flow for WhatsApp:
 *   open WhatsApp → "What would you like to do?"
 *   → "send message" → "Who should I send it to?"
 *   → "John" → "What's the message?"
 *   → "hello" → "Send 'hello' to John on WhatsApp? Confirm?"
 */
@Singleton
class FollowUpManager @Inject constructor() {

    // ── After opening an app, determine the first follow-up ──────────

    /**
     * Returns (question, initial ConversationContext) for apps that support
     * multi-turn flows. Returns null for generic apps (use "anything else?").
     */
    fun getAppFollowUp(appName: String): Pair<String, ConversationContext>? {
        val lower = appName.lowercase()
        return when {
            lower.contains("whatsapp") -> {
                "Would you like to send a message or make a call?" to
                    ConversationContext(
                        activeApp = "WhatsApp",
                        step = FollowUpStep.AWAITING_ACTION
                    )
            }
            lower.contains("message") || lower.contains("sms") -> {
                "Who would you like to message?" to
                    ConversationContext(
                        activeApp = "Messages",
                        pendingAction = ActionType.SEND_SMS,
                        step = FollowUpStep.AWAITING_CONTACT
                    )
            }
            lower.contains("phone") || lower.contains("dial") -> {
                "Who would you like to call?" to
                    ConversationContext(
                        activeApp = "Phone",
                        pendingAction = ActionType.MAKE_CALL,
                        step = FollowUpStep.AWAITING_CONTACT
                    )
            }
            lower.contains("youtube") -> {
                "What would you like to watch?" to
                    ConversationContext(
                        activeApp = "YouTube",
                        pendingAction = ActionType.OPEN_APP,
                        step = FollowUpStep.AWAITING_SEARCH
                    )
            }
            lower.contains("chrome") || lower.contains("browser") -> {
                "What would you like to search for?" to
                    ConversationContext(
                        activeApp = "Browser",
                        pendingAction = ActionType.OPEN_APP,
                        step = FollowUpStep.AWAITING_SEARCH
                    )
            }
            else -> null
        }
    }

    // ── Process a user response during multi-turn flow ───────────────

    fun processResponse(context: ConversationContext, transcript: String): FollowUpResult {
        val text = transcript.lowercase().trim()

        // Check exit phrases at any step
        if (isExitPhrase(text)) {
            return FollowUpResult.Exit("Alright! Let me know if you need anything.")
        }

        return when (context.step) {
            FollowUpStep.AWAITING_ACTION -> handleActionResponse(context, text, transcript)
            FollowUpStep.AWAITING_CONTACT -> handleContactResponse(context, transcript)
            FollowUpStep.AWAITING_MESSAGE -> handleMessageResponse(context, transcript)
            FollowUpStep.AWAITING_SEARCH -> handleSearchResponse(context, transcript)
            FollowUpStep.ANYTHING_ELSE -> handleAnythingElse(text, transcript)
            FollowUpStep.NONE -> FollowUpResult.NewCommand(transcript)
        }
    }

    // ── Step handlers ────────────────────────────────────────────────

    /**
     * AWAITING_ACTION: User said what they want to do (e.g. "send message", "call").
     */
    private fun handleActionResponse(
        ctx: ConversationContext,
        text: String,
        raw: String
    ): FollowUpResult {
        return when {
            text.containsAny("message", "send", "text", "chat", "write") -> {
                val action = if (ctx.activeApp == "WhatsApp") ActionType.SEND_WHATSAPP else ActionType.SEND_SMS
                FollowUpResult.AskMore(
                    question = "Who should I send it to?",
                    updatedContext = ctx.copy(
                        pendingAction = action,
                        step = FollowUpStep.AWAITING_CONTACT
                    )
                )
            }
            text.containsAny("call", "ring", "phone", "dial") -> {
                FollowUpResult.AskMore(
                    question = "Who should I call?",
                    updatedContext = ctx.copy(
                        pendingAction = ActionType.MAKE_CALL,
                        step = FollowUpStep.AWAITING_CONTACT
                    )
                )
            }
            text.containsAny("video", "video call") -> {
                FollowUpResult.AskMore(
                    question = "Who should I video call?",
                    updatedContext = ctx.copy(
                        pendingAction = ActionType.MAKE_CALL,
                        step = FollowUpStep.AWAITING_CONTACT
                    )
                )
            }
            text.containsAny("status", "story", "stories") -> {
                FollowUpResult.Exit("Opening ${ctx.activeApp} statuses. Check your screen!")
            }
            else -> {
                // Can't understand the action — treat as new command
                FollowUpResult.NewCommand(raw)
            }
        }
    }

    /**
     * AWAITING_CONTACT: User said who — e.g. "John", "my mom", "Sarah".
     */
    private fun handleContactResponse(
        ctx: ConversationContext,
        raw: String
    ): FollowUpResult {
        val contact = raw.trim().cap()

        return when (ctx.pendingAction) {
            ActionType.SEND_SMS, ActionType.SEND_WHATSAPP -> {
                // Need the message content next
                FollowUpResult.AskMore(
                    question = "What's the message?",
                    updatedContext = ctx.copy(
                        contact = contact,
                        step = FollowUpStep.AWAITING_MESSAGE
                    )
                )
            }
            ActionType.MAKE_CALL -> {
                // We have everything — build the intent
                val via = if (ctx.activeApp == "WhatsApp") " on WhatsApp" else ""
                FollowUpResult.ReadyToConfirm(
                    ZenaIntent(
                        action = if (ctx.activeApp == "WhatsApp") ActionType.SEND_WHATSAPP else ActionType.MAKE_CALL,
                        contact = contact,
                        rawTranscript = raw,
                        confirmationPrompt = "Call $contact$via. Confirm?"
                    )
                )
            }
            else -> {
                // Unknown action for this contact — ask what to do
                FollowUpResult.AskMore(
                    question = "What would you like to do with $contact?",
                    updatedContext = ctx.copy(
                        contact = contact,
                        step = FollowUpStep.AWAITING_ACTION
                    )
                )
            }
        }
    }

    /**
     * AWAITING_MESSAGE: User dictated the message content.
     */
    private fun handleMessageResponse(
        ctx: ConversationContext,
        raw: String
    ): FollowUpResult {
        val contact = ctx.contact ?: "someone"
        val action = if (ctx.activeApp == "WhatsApp") ActionType.SEND_WHATSAPP else ActionType.SEND_SMS
        val via = if (ctx.activeApp == "WhatsApp") " on WhatsApp" else " via SMS"
        val messageBody = raw.trim()

        return FollowUpResult.ReadyToConfirm(
            ZenaIntent(
                action = action,
                contact = contact,
                message = messageBody,
                rawTranscript = raw,
                confirmationPrompt = "Send \"$messageBody\" to $contact$via. Confirm?"
            )
        )
    }

    /**
     * AWAITING_SEARCH: User said what to search/watch.
     */
    private fun handleSearchResponse(
        ctx: ConversationContext,
        raw: String
    ): FollowUpResult {
        val app = ctx.activeApp ?: "app"
        val query = raw.trim()
        return FollowUpResult.ReadyToConfirm(
            ZenaIntent(
                action = ActionType.OPEN_APP,
                message = "${ctx.activeApp?.lowercase()} $query",
                rawTranscript = raw,
                confirmationPrompt = "Search for \"$query\" on $app. Confirm?"
            )
        )
    }

    /**
     * ANYTHING_ELSE: After every action, we ask "anything else?"
     * User's response is either an exit phrase or a new command.
     */
    private fun handleAnythingElse(text: String, raw: String): FollowUpResult {
        return if (isExitPhrase(text)) {
            FollowUpResult.Exit("Alright! Let me know if you need anything.")
        } else {
            FollowUpResult.NewCommand(raw)
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────

    private fun isExitPhrase(text: String): Boolean {
        val exits = listOf(
            "no", "nope", "no thanks", "nothing", "that's all", "that's it",
            "i'm done", "im done", "done", "exit", "stop", "never mind",
            "not now", "all good", "good", "thanks", "thank you", "bye"
        )
        return exits.any { text == it || text.startsWith("$it ") || text.startsWith("$it.") }
    }

    private fun String.containsAny(vararg keywords: String) =
        keywords.any { this.contains(it) }

    private fun String.cap(): String =
        replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}
