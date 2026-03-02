package com.example.zena.domain.executor

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.zena.data.model.ZenaIntent
import com.example.zena.data.model.ZenaResult
import com.example.zena.data.repository.ContactsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Sends a WhatsApp message via deep link.
 * Opens the WhatsApp chat with the message pre-filled — user just taps send.
 */
class WhatsAppExecutor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val contactsRepository: ContactsRepository
) {
    suspend fun execute(intent: ZenaIntent): ZenaResult<String> {
        val contact = intent.contact ?: return ZenaResult.Error(
            message = "No contact for WhatsApp",
            spokenError = "I didn't catch who to message on WhatsApp."
        )
        val message = intent.message ?: ""

        val resolved = contactsRepository.resolveContact(contact)
        if (resolved is ZenaResult.Error) return resolved

        val phoneNumber = (resolved as ZenaResult.Success).data.phoneNumber
        val name = resolved.data.name

        // WhatsApp requires country code without +, no spaces or dashes
        val cleanNumber = phoneNumber
            .replace("+", "")
            .replace(" ", "")
            .replace("-", "")

        return try {
            val encodedMsg = Uri.encode(message)
            val waUri = if (message.isNotBlank()) {
                "https://api.whatsapp.com/send?phone=$cleanNumber&text=$encodedMsg"
            } else {
                "https://api.whatsapp.com/send?phone=$cleanNumber"
            }

            val waIntent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse(waUri)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(waIntent)

            if (message.isNotBlank()) {
                ZenaResult.Success("Opening WhatsApp chat with $name. Message is ready — just tap send.")
            } else {
                ZenaResult.Success("Opening WhatsApp chat with $name.")
            }
        } catch (e: Exception) {
            ZenaResult.Error(
                message = e.message ?: "WhatsApp failed",
                spokenError = "Couldn't open WhatsApp for $name. Please try again."
            )
        }
    }
}
