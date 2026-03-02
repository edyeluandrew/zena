package com.example.zena.data.repository

import com.example.zena.data.model.ActionType
import com.example.zena.data.model.ZenaIntent
import com.example.zena.data.model.ZenaResult
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MockZenaRepository @Inject constructor() : ZenaRepository {

    override suspend fun transcribeAudio(audioFilePath: String): ZenaResult<String> {
        // Simulate network latency for STT
        delay(1000)

        // Rotate through realistic Luganda/English transcripts for demo
        val mockTranscripts = listOf(
            "Ntumya ssente ku Mukasa shs 50,000",
            "Gamba balance yange",
            "Call Sarah",
            "Sms John nkuggya",
            "Nnina okumanya embeera yange"
        )
        val transcript = mockTranscripts.random()
        return ZenaResult.Success(transcript)
    }

    override suspend fun parseIntent(transcript: String, language: String): ZenaResult<ZenaIntent> {
        delay(900)
        val text = transcript.lowercase().trim()
        val words = text.split(" ")

        return ZenaResult.Success(when {

            // MAKE CALL — "call mukasa", "yita sarah", "ring john"
            text.containsAny("call", "yita", "ring") -> {
                val contact = words.wordAfter("call", "yita", "ring") ?: "someone"
                ZenaIntent(
                    action = ActionType.MAKE_CALL,
                    contact = contact.cap(),
                    language = language,
                    rawTranscript = transcript,
                    confirmationPrompt = "Call $contact. Confirm?"
                )
            }

            // SEND SMS — "sms john hey", "message sarah how are you"
            text.containsAny("sms", "message", "bubaka", "send") -> {
                val contactWord = words.wordAfter("sms", "message", "send", "bubaka") ?: "someone"
                val msgStart = words.indexOf(contactWord) + 1
                val messageBody = if (msgStart < words.size)
                    words.drop(msgStart).joinToString(" ")
                else "How are you?"
                ZenaIntent(
                    action = ActionType.SEND_SMS,
                    contact = contactWord.cap(),
                    message = messageBody,
                    language = language,
                    rawTranscript = transcript,
                    confirmationPrompt = "Send message to $contactWord. Confirm?"
                )
            }

            // OPEN APP — "open whatsapp", "ggula youtube", "start camera"
            text.containsAny("open", "ggula", "start", "launch") -> {
                val appName = words.wordAfter("open", "ggula", "start", "launch") ?: "app"
                ZenaIntent(
                    action = ActionType.OPEN_APP,
                    message = appName,
                    language = language,
                    rawTranscript = transcript,
                    confirmationPrompt = "Open $appName. Confirm?"
                )
            }

            // CHECK BALANCE
            text.containsAny("balance", "balansi") -> ZenaIntent(
                action = ActionType.CHECK_BALANCE,
                language = language,
                rawTranscript = transcript,
                confirmationPrompt = "Check your balance? Confirm?"
            )

            // SEND MONEY
            text.containsAny("ssente", "money", "tumya", "send money") -> ZenaIntent(
                action = ActionType.SEND_MONEY,
                language = language,
                rawTranscript = transcript,
                confirmationPrompt = "Send money? Confirm?"
            )

            // UNKNOWN
            else -> ZenaIntent(
                action = ActionType.UNKNOWN,
                language = language,
                rawTranscript = transcript,
                confirmationPrompt = ""
            )
        })
    }

    // Helper extensions
    private fun String.containsAny(vararg keywords: String) =
        keywords.any { this.contains(it) }

    private fun List<String>.wordAfter(vararg keywords: String): String? {
        for (keyword in keywords) {
            val idx = this.indexOf(keyword)
            if (idx != -1 && idx + 1 < this.size) return this[idx + 1]
        }
        return null
    }

    private fun String.cap(): String =
        replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    override suspend fun synthesizeSpeech(text: String, language: String): ZenaResult<ByteArray> {
        delay(600)
        return ZenaResult.Success(ByteArray(0))
    }

    override suspend fun detectLanguage(audioFilePath: String): ZenaResult<String> {
        delay(300)
        return ZenaResult.Success("lug")
    }
}
