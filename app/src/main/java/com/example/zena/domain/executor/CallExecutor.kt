package com.example.zena.domain.executor

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.zena.data.model.ZenaIntent
import com.example.zena.data.model.ZenaResult
import com.example.zena.data.repository.ContactsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class CallExecutor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val contactsRepository: ContactsRepository
) {
    suspend fun execute(intent: ZenaIntent): ZenaResult<String> {
        val contact = intent.contact ?: return ZenaResult.Error(
            message = "No contact",
            spokenError = "I didn't catch who to call. Please try again."
        )

        val resolved = contactsRepository.resolveContact(contact)
        if (resolved is ZenaResult.Error) return resolved

        val phoneNumber = (resolved as ZenaResult.Success).data.phoneNumber
        val name = resolved.data.name

        return try {
            context.startActivity(
                Intent(Intent.ACTION_CALL).apply {
                    data = Uri.parse("tel:$phoneNumber")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            )
            ZenaResult.Success("Calling $name now")
        } catch (e: Exception) {
            ZenaResult.Error(
                message = e.message ?: "Call failed",
                spokenError = "Calling $name failed. Please try again."
            )
        }
    }
}
