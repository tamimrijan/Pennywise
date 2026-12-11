package com.tamimrijan.pennywise.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceContact(
    val name: String,
    val phone: String
)

object ContactsHelper {

    fun hasReadContactsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun searchContacts(
        context: Context,
        query: String,
        limit: Int = 6
    ): List<DeviceContact> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty() || !hasReadContactsPermission(context)) return@withContext emptyList()

        val results = LinkedHashMap<String, DeviceContact>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} LIKE ?"
        val selectionArgs = arrayOf("%$clean%")
        val sortOrder = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC"

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && results.size < limit) {
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                    val phone = if (phoneIdx >= 0) cursor.getString(phoneIdx)?.trim().orEmpty() else ""
                    if (name.isNotEmpty()) {
                        val dedupeKey = "${name.lowercase()}|${phone.replace(Regex("[\\s-]"), "")}"
                        results.putIfAbsent(dedupeKey, DeviceContact(name = name, phone = phone))
                    }
                }
            }
        }
        results.values.toList()
    }

    suspend fun resolvePickedContact(
        context: Context,
        contactUri: Uri
    ): DeviceContact? = withContext(Dispatchers.IO) {
        if (!hasReadContactsPermission(context)) return@withContext null
        runCatching {
            var contactId: String? = null
            var displayName = ""

            context.contentResolver.query(
                contactUri,
                arrayOf(
                    ContactsContract.Contacts._ID,
                    ContactsContract.Contacts.DISPLAY_NAME_PRIMARY
                ),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val idIdx = c.getColumnIndex(ContactsContract.Contacts._ID)
                    val nameIdx = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                    if (idIdx >= 0) contactId = c.getString(idIdx)
                    if (nameIdx >= 0) displayName = c.getString(nameIdx)?.trim().orEmpty()
                }
            }

            if (displayName.isEmpty()) return@runCatching null

            var phoneNumber = ""
            val cid = contactId
            if (cid != null) {
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                    "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                    arrayOf(cid),
                    null
                )?.use { pc ->
                    if (pc.moveToFirst()) {
                        val pIdx = pc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        if (pIdx >= 0) phoneNumber = pc.getString(pIdx)?.trim().orEmpty()
                    }
                }
            }
            DeviceContact(name = displayName, phone = phoneNumber)
        }.getOrNull()
    }
}
