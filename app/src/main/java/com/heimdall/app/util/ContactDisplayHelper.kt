package com.heimdall.app.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.PhoneNumberUtils
import android.util.Log
import androidx.core.content.ContextCompat
import java.util.concurrent.ConcurrentHashMap

data class ContactDisplay(val conversationKey: String, val displayName: String?, val photo: Bitmap?)

/** Local-only sender lookup with a process cache. */
object ContactDisplayHelper {
    private const val TAG = "ContactDisplay"
    private val cache = ConcurrentHashMap<String, ContactDisplay>()

    fun resolve(context: Context, sender: String): ContactDisplay {
        val normalized = PhoneNumberUtils.normalizeNumber(sender).ifBlank { sender.trim().lowercase() }
        if (normalized.isBlank()) return ContactDisplay("number:$sender", null, null)
        cache[normalized]?.let { return it }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return ContactDisplay("number:$normalized", null, null)
        }
        val result = try {
            val lookupUri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(sender))
            val projection = arrayOf(
                ContactsContract.PhoneLookup.CONTACT_ID,
                ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI
            )
            context.contentResolver.query(lookupUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getColumnIndex(ContactsContract.PhoneLookup.CONTACT_ID).let { if (it >= 0) cursor.getString(it) else null }
                    val name = cursor.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME).let { if (it >= 0) cursor.getString(it) else null }
                    val photoUri = cursor.getColumnIndex(ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI).let { if (it >= 0) cursor.getString(it) else null }
                    ContactDisplay(
                        id?.let { "contact:$it" } ?: "number:$normalized",
                        name?.takeIf { it.isNotBlank() },
                        photoUri?.let { loadThumbnail(context, Uri.parse(it)) }
                    )
                } else ContactDisplay("number:$normalized", null, null)
            } ?: ContactDisplay("number:$normalized", null, null)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to resolve sender contact", e)
            ContactDisplay("number:$normalized", null, null)
        }
        if (cache.size >= 256) cache.clear()
        cache[normalized] = result
        return result
    }

    private fun loadThumbnail(context: Context, uri: Uri): Bitmap? = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    } catch (e: Exception) {
        Log.w(TAG, "Unable to load contact thumbnail", e)
        null
    }

    fun invalidateCache() = cache.clear()
}
