package com.fayza.assistant.automation

import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.SmsManager
import android.util.Log

class CallAutomation(private val context: Context) {

    companion object {
        private const val TAG = "CallAutomation"
        private const val WHATSAPP_PACKAGE = "com.whatsapp"
    }

    // ─── Phone Call ───────────────────────────────────────────────────────────

    /**
     * কন্টাক্ট নাম দিয়ে ফোন নম্বর খুঁজে সরাসরি কল করে।
     */
    fun makeCall(contact: String): Boolean {
        return try {
            val number = resolveContact(contact)
                ?: run {
                    Log.w(TAG, "কন্টাক্ট পাওয়া যায়নি: $contact")
                    return false
                }
            val intent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$number")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Log.d(TAG, "কল শুরু: $number")
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "CALL_PHONE permission নেই: ${e.message}")
            false
        } catch (e: Exception) {
            Log.e(TAG, "makeCall ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── WhatsApp Message ─────────────────────────────────────────────────────

    /**
     * WhatsApp এ বার্তা পাঠায়।
     * কন্টাক্ট নাম থেকে নম্বর resolve করে।
     */
    fun sendWhatsApp(contact: String, message: String): Boolean {
        return try {
            val number = resolveContact(contact)?.filter { it.isDigit() }
                ?: run {
                    Log.w(TAG, "WhatsApp কন্টাক্ট পাওয়া যায়নি: $contact")
                    return false
                }
            // আন্তর্জাতিক ফরম্যাটে রূপান্তর (বাংলাদেশের ক্ষেত্রে +88)
            val intlNumber = formatInternational(number)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://api.whatsapp.com/send?phone=$intlNumber&text=${Uri.encode(message)}")
                `package` = WHATSAPP_PACKAGE
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "sendWhatsApp ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── WhatsApp Call ────────────────────────────────────────────────────────

    /**
     * WhatsApp voice/video call করে।
     */
    fun whatsappCall(contact: String): Boolean {
        return try {
            val number = resolveContact(contact)?.filter { it.isDigit() }
                ?: run {
                    Log.w(TAG, "WhatsApp কল কন্টাক্ট পাওয়া যায়নি: $contact")
                    return false
                }
            val intlNumber = formatInternational(number)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://api.whatsapp.com/send?phone=$intlNumber")
                `package` = WHATSAPP_PACKAGE
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Log.d(TAG, "WhatsApp কল শুরু: $intlNumber")
            true
        } catch (e: Exception) {
            Log.e(TAG, "whatsappCall ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── SMS ──────────────────────────────────────────────────────────────────

    /**
     * SmsManager দিয়ে SMS পাঠায়।
     */
    fun sendSMS(contact: String, message: String): Boolean {
        return try {
            val number = resolveContact(contact)
                ?: run {
                    Log.w(TAG, "SMS কন্টাক্ট পাওয়া যায়নি: $contact")
                    return false
                }
            val smsManager: SmsManager = context.getSystemService(SmsManager::class.java)
            // দীর্ঘ বার্তা ভাগ করে পাঠায়
            val parts = smsManager.divideMessage(message)
            smsManager.sendMultipartTextMessage(number, null, parts, null, null)
            Log.d(TAG, "SMS পাঠানো হয়েছে: $number")
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "SEND_SMS permission নেই: ${e.message}")
            false
        } catch (e: Exception) {
            Log.e(TAG, "sendSMS ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── Contact Resolver ─────────────────────────────────────────────────────

    /**
     * ContactsContract দিয়ে কন্টাক্ট নাম থেকে ফোন নম্বর বের করে।
     * আংশিক নামেও কাজ করে।
     */
    fun resolveContact(name: String): String? {
        val trimmedName = name.trim()
        var cursor: Cursor? = null
        return try {
            // প্রথমে exact match চেষ্টা করে
            cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$trimmedName%"),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
            )
            if (cursor != null && cursor.moveToFirst()) {
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val number = cursor.getString(numberIndex)
                Log.d(TAG, "কন্টাক্ট পাওয়া গেছে: $name → $number")
                number
            } else {
                Log.w(TAG, "কন্টাক্ট পাওয়া যায়নি: $name")
                null
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "READ_CONTACTS permission নেই: ${e.message}")
            null
        } catch (e: Exception) {
            Log.e(TAG, "resolveContact ত্রুটি: ${e.message}")
            null
        } finally {
            cursor?.close()
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    /**
     * বাংলাদেশের নম্বরকে আন্তর্জাতিক ফরম্যাটে রূপান্তর করে।
     * উদাহরণ: 01711... → 8801711...
     */
    private fun formatInternational(number: String): String {
        val digits = number.filter { it.isDigit() }
        return when {
            digits.startsWith("880") -> digits
            digits.startsWith("0") -> "88${digits}"
            else -> "88$digits"
        }
    }
}
