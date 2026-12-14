package com.heimdall.app.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.telephony.PhoneNumberUtils
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Fail-open contact protection: if contacts cannot be verified, do not classify
 * the message as spam. Contact numbers are cached briefly to avoid querying the
 * Contacts Provider for every incoming or historical SMS.
 */
object ContactsProtectionHelper {
    private const val TAG = "ContactsProtection"
    private const val CACHE_TTL_MS = 5 * 60 * 1000L

    @Volatile private var cachedNumbers: Set<String>? = null
    @Volatile private var cachedAt: Long = 0L

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun isContactOrCannotVerify(context: Context, sender: String?): Boolean {
        if (!hasPermission(context)) return true
        val numbers = loadNumbers(context) ?: return true
        val candidate = sender?.trim().orEmpty()
        if (candidate.isBlank()) return true
        return numbers.any { PhoneNumberUtils.compare(candidate, it) }
    }

    private fun loadNumbers(context: Context): Set<String>? {
        val now = System.currentTimeMillis()
        cachedNumbers?.let { if (now - cachedAt < CACHE_TTL_MS) return it }

        return try {
            val result = HashSet<String>()
            val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER)
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection, null, null, null
            )?.use { cursor ->
                val index = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (index >= 0) {
                    while (cursor.moveToNext()) {
                        cursor.getString(index)?.trim()?.takeIf { it.isNotEmpty() }?.let(result::add)
                    }
                }
            } ?: return null

            cachedNumbers = result
            cachedAt = now
            result
        } catch (e: SecurityException) {
            Log.w(TAG, "Contacts permission unavailable; bypassing SMS filtering", e)
            null
        } catch (e: Exception) {
            Log.e(TAG, "Could not verify contacts; bypassing SMS filtering", e)
            null
        }
    }

    fun invalidateCache() {
        cachedNumbers = null
        cachedAt = 0L
    }
}
