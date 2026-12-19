package com.example.engine

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat

data class ResolvedContact(
    val displayName: String,
    val phoneNumber: String,
    val whatsAppVoipCallUri: Uri? = null,
    val whatsAppVideoCallUri: Uri? = null
)

object ContactResolver {

    private const val WA_VOIP_MIME = "vnd.android.cursor.item/vnd.com.whatsapp.voip.call"
    private const val WA_VIDEO_MIME = "vnd.android.cursor.item/vnd.com.whatsapp.video.call"

    // Basic Urdu -> Roman Urdu aliases for common family contact names
    private val urduNameAliases = mapOf(
        "امی" to listOf("ammi", "ami", "mama", "mom", "mother", "amma"),
        "ابو" to listOf("abbu", "abu", "baba", "dad", "father", "papa"),
        "بھائی" to listOf("bhai", "brother"),
        "بہن" to listOf("behan", "baji", "sister", "api"),
        "ریحان" to listOf("rehan"),
        "احمد" to listOf("ahmed", "ahmad"),
        "علی" to listOf("ali"),
        "عمر" to listOf("umar", "omar"),
        "بلال" to listOf("bilal"),
        "حمزہ" to listOf("hamza"),
        "عثمان" to listOf("usman")
    )

    fun resolve(context: Context, spokenName: String): ResolvedContact? {
        val cleaned = spokenName.trim()
        if (cleaned.isBlank()) return null

        // Direct phone number spoken ("dial 03001234567")
        val digitsOnly = cleaned.filter { it.isDigit() || it == '+' }
        if (digitsOnly.count { it.isDigit() } >= 7) {
            return ResolvedContact(displayName = cleaned, phoneNumber = digitsOnly)
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }

        val searchTerms = buildSearchTerms(cleaned)
        var bestMatch: Pair<Int, ResolvedContact>? = null

        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)

            while (cursor.moveToNext()) {
                val contactId = cursor.getLong(idIdx)
                val displayName = cursor.getString(nameIdx)?.trim() ?: continue
                val number = cursor.getString(numIdx)?.trim() ?: continue
                val lowerDisplay = displayName.lowercase()

                for (term in searchTerms) {
                    val score = when {
                        lowerDisplay == term -> 100
                        lowerDisplay.split(" ").any { it == term } -> 85
                        lowerDisplay.startsWith(term) -> 75
                        lowerDisplay.contains(term) -> 60
                        term.contains(lowerDisplay) && lowerDisplay.length >= 3 -> 50
                        else -> 0
                    }
                    if (score > (bestMatch?.first ?: 0)) {
                        val voipUri = findWhatsAppCallDataUri(context, contactId, WA_VOIP_MIME)
                        val videoUri = findWhatsAppCallDataUri(context, contactId, WA_VIDEO_MIME)
                        bestMatch = score to ResolvedContact(
                            displayName = displayName,
                            phoneNumber = number,
                            whatsAppVoipCallUri = voipUri,
                            whatsAppVideoCallUri = videoUri
                        )
                    }
                }
            }
        }

        return bestMatch?.second
    }

    private fun buildSearchTerms(spoken: String): List<String> {
        val lower = spoken.lowercase().trim()
        val aliases = urduNameAliases[spoken.trim()] ?: emptyList()
        return (listOf(lower) + aliases).distinct()
    }

    private fun findWhatsAppCallDataUri(context: Context, contactId: Long, mimeType: String): Uri? {
        return try {
            val selection = "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?"
            val selectionArgs = arrayOf(contactId.toString(), mimeType)
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.Data._ID),
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val dataId = cursor.getLong(0)
                    Uri.withAppendedPath(ContactsContract.Data.CONTENT_URI, dataId.toString())
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Normalizes local Pakistani/international numbers into digits-only format
     * suitable for WhatsApp deep links (`api.whatsapp.com/send?phone=...`).
     */
    fun normalizeForWhatsApp(rawNumber: String): String {
        val stripped = rawNumber.replace(Regex("""[^\d+]"""), "")
        return when {
            stripped.startsWith("+") -> stripped.removePrefix("+")
            stripped.startsWith("00") -> stripped.removePrefix("00")
            stripped.startsWith("0") && stripped.length == 11 -> "92${stripped.drop(1)}"
            stripped.startsWith("3") && stripped.length == 10 -> "92$stripped"
            else -> stripped
        }
    }
}
