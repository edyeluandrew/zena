package com.example.zena.data.repository

import android.content.Context
import android.provider.ContactsContract
import com.example.zena.data.model.ZenaResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class Contact(
    val name: String,
    val phoneNumber: String
)

@Singleton
class ContactsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun resolveContact(name: String): ZenaResult<Contact> =
        withContext(Dispatchers.IO) {
            try {
                val contacts = searchContacts(name)
                when {
                    contacts.isEmpty() -> ZenaResult.Error(
                        message = "Contact not found: $name",
                        spokenError = "I can't find $name in your contacts."
                    )
                    else -> ZenaResult.Success(contacts.first())
                }
            } catch (e: Exception) {
                ZenaResult.Error(
                    message = e.message ?: "Contacts error",
                    spokenError = "There was a problem reading your contacts. Please try again."
                )
            }
        }

    private fun searchContacts(name: String): List<Contact> {
        val results = mutableListOf<Contact>()
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("%$name%")

        context.contentResolver.query(uri, projection, selection, selectionArgs, null)
            ?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    results.add(
                        Contact(
                            name = cursor.getString(nameIdx),
                            phoneNumber = cursor.getString(numIdx).replace(" ", "")
                        )
                    )
                }
            }
        return results
    }
}
