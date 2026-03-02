package com.example.zena.domain.executor

import android.content.Context
import android.os.Build
import android.telephony.SmsManager
import com.example.zena.data.model.ZenaIntent
import com.example.zena.data.model.ZenaResult
import com.example.zena.data.repository.ContactsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class SmsExecutor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val contactsRepository: ContactsRepository
) {
    suspend fun execute(intent: ZenaIntent): ZenaResult<String> {
        val contact = intent.contact ?: return ZenaResult.Error(
            message = "No contact",
            spokenError = "I didn't catch who to message. Please try again."
        )
        val message = intent.message ?: return ZenaResult.Error(
            message = "No message body",
            spokenError = "No message to send. Please try again."
        )

        val resolved = contactsRepository.resolveContact(contact)
        if (resolved is ZenaResult.Error) return resolved

        val phoneNumber = (resolved as ZenaResult.Success).data.phoneNumber
        val name = resolved.data.name

        return try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            ZenaResult.Success("Message sent to $name successfully")
        } catch (e: Exception) {
            ZenaResult.Error(
                message = e.message ?: "SMS failed",
                spokenError = "Sending message to $name failed. Please try again."
            )
        }
    }
}
