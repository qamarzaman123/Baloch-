package com.example.engine

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.text.TextUtils
import androidx.core.content.ContextCompat
import com.example.model.ActionResult
import com.example.model.PermissionSnapshot
import com.example.model.VoiceCommand
import com.example.service.VoiceBossAccessibilityService
import java.net.URLEncoder

object ActionExecutor {

    fun execute(context: Context, command: VoiceCommand): ActionResult {
        return when (command) {
            is VoiceCommand.WakeWord -> {
                ActionResult(
                    success = true,
                    summary = "Ji Boss! Sun raha hun, apni command bolein.",
                    category = "Wake"
                )
            }

            is VoiceCommand.OpenApp -> {
                val (ok, msg) = AppLauncher.launchApp(context, command.appName)
                ActionResult(success = ok, summary = msg, category = "App")
            }

            is VoiceCommand.PhoneCall -> executePhoneCall(context, command)

            is VoiceCommand.WhatsAppMessage -> executeWhatsAppMessage(context, command)

            is VoiceCommand.WhatsAppCall -> executeWhatsAppCall(context, command)

            is VoiceCommand.Unknown -> {
                ActionResult(
                    success = false,
                    summary = "Samajh nahi aaya. Try: \"WhatsApp kholo\", \"Rehan ko call karo\", ya \"Rehan ko WhatsApp par message karo, hello\"",
                    category = "Unknown"
                )
            }
        }
    }

    private fun executePhoneCall(context: Context, command: VoiceCommand.PhoneCall): ActionResult {
        val hasContacts = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        val isNumber = command.contactName.count { it.isDigit() } >= 7

        if (!hasContacts && !isNumber) {
            return ActionResult(
                success = false,
                summary = "Contacts permission on karein taake ${command.contactName} ka number dhoondh sakein",
                category = "Call",
                needsSetupHint = true
            )
        }

        val contact = ContactResolver.resolve(context, command.contactName)
            ?: return ActionResult(
                success = false,
                summary = "Contact \"${command.contactName}\" nahi mila",
                category = "Call"
            )

        val hasCallPhone = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val action = if (hasCallPhone) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:${Uri.encode(contact.phoneNumber)}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return try {
            context.startActivity(intent)
            if (hasCallPhone) {
                ActionResult(
                    success = true,
                    summary = "${contact.displayName} ko call laga di (${contact.phoneNumber})",
                    category = "Call"
                )
            } else {
                ActionResult(
                    success = true,
                    summary = "${contact.displayName} ka number dialer me khol diya. Direct call ke liye Phone permission on karein.",
                    category = "Call",
                    needsSetupHint = true
                )
            }
        } catch (e: Exception) {
            ActionResult(
                success = false,
                summary = "Call lagane me masla hua: ${e.message ?: "unknown"}",
                category = "Call"
            )
        }
    }

    private fun executeWhatsAppMessage(
        context: Context,
        command: VoiceCommand.WhatsAppMessage
    ): ActionResult {
        val waPkg = AppLauncher.getInstalledWhatsAppPackage(context)
            ?: return ActionResult(
                success = false,
                summary = "Phone me WhatsApp install nahi mila",
                category = "WhatsApp"
            )

        val hasContacts = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        val isNumber = command.contactName.count { it.isDigit() } >= 7

        if (!hasContacts && !isNumber) {
            return ActionResult(
                success = false,
                summary = "Contacts permission on karein taake ${command.contactName} ko WhatsApp message bhej sakein",
                category = "WhatsApp",
                needsSetupHint = true
            )
        }

        val contact = ContactResolver.resolve(context, command.contactName)
            ?: return ActionResult(
                success = false,
                summary = "Contact \"${command.contactName}\" nahi mila",
                category = "WhatsApp"
            )

        val waNumber = ContactResolver.normalizeForWhatsApp(contact.phoneNumber)
        val encodedText = URLEncoder.encode(command.message, "UTF-8")
        val chatUri = Uri.parse("https://api.whatsapp.com/send?phone=$waNumber&text=$encodedText")

        val a11yReady = isAccessibilityEnabled(context)
        if (a11yReady) {
            AutomationCoordinator.queueWhatsAppSend(
                contactName = contact.displayName,
                message = command.message
            )
        }

        val intent = Intent(Intent.ACTION_VIEW, chatUri)
            .setPackage(waPkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        return try {
            context.startActivity(intent)
            if (a11yReady) {
                ActionResult(
                    success = true,
                    summary = "${contact.displayName} ko WhatsApp message bhej raha hun: \"${command.message}\"",
                    category = "WhatsApp"
                )
            } else {
                ActionResult(
                    success = true,
                    summary = "${contact.displayName} ka chat aur message tayar hai. Khud Send ke liye Setup me Accessibility on karein.",
                    category = "WhatsApp",
                    needsSetupHint = true
                )
            }
        } catch (_: Exception) {
            AutomationCoordinator.clearPendingAutomation()
            ActionResult(
                success = false,
                summary = "WhatsApp chat kholne me masla hua",
                category = "WhatsApp"
            )
        }
    }

    private fun executeWhatsAppCall(
        context: Context,
        command: VoiceCommand.WhatsAppCall
    ): ActionResult {
        val waPkg = AppLauncher.getInstalledWhatsAppPackage(context)
            ?: return ActionResult(
                success = false,
                summary = "Phone me WhatsApp install nahi mila",
                category = "WhatsApp Call"
            )

        val hasContacts = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasContacts) {
            return ActionResult(
                success = false,
                summary = "Contacts permission on karein taake ${command.contactName} ko WhatsApp call laga sakein",
                category = "WhatsApp Call",
                needsSetupHint = true
            )
        }

        val contact = ContactResolver.resolve(context, command.contactName)
            ?: return ActionResult(
                success = false,
                summary = "Contact \"${command.contactName}\" nahi mila",
                category = "WhatsApp Call"
            )

        val callLabel = if (command.isVideo) "WhatsApp video call" else "WhatsApp call"

        // 1. Best path: direct WhatsApp VoIP/Video call URI from ContactsProvider
        val directUri = if (command.isVideo) contact.whatsAppVideoCallUri else contact.whatsAppVoipCallUri
        if (directUri != null) {
            val directMime = if (command.isVideo) {
                "vnd.android.cursor.item/vnd.com.whatsapp.video.call"
            } else {
                "vnd.android.cursor.item/vnd.com.whatsapp.voip.call"
            }
            val directIntent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(directUri, directMime)
                .setPackage(waPkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(directIntent)
                return ActionResult(
                    success = true,
                    summary = "${contact.displayName} ko $callLabel laga di",
                    category = "WhatsApp Call"
                )
            } catch (_: Exception) {
                // Fall through to chat + Accessibility tap
            }
        }

        // 2. Fallback path: open WhatsApp chat and let Accessibility tap Call icon
        val waNumber = ContactResolver.normalizeForWhatsApp(contact.phoneNumber)
        val chatUri = Uri.parse("https://api.whatsapp.com/send?phone=$waNumber")
        val a11yReady = isAccessibilityEnabled(context)
        if (a11yReady) {
            AutomationCoordinator.queueWhatsAppCall(
                contactName = contact.displayName,
                isVideo = command.isVideo
            )
        }

        val intent = Intent(Intent.ACTION_VIEW, chatUri)
            .setPackage(waPkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        return try {
            context.startActivity(intent)
            if (a11yReady) {
                ActionResult(
                    success = true,
                    summary = "${contact.displayName} ko $callLabel laga raha hun…",
                    category = "WhatsApp Call"
                )
            } else {
                ActionResult(
                    success = true,
                    summary = "${contact.displayName} ka chat khol diya. Auto call button ke liye Accessibility on karein.",
                    category = "WhatsApp Call",
                    needsSetupHint = true
                )
            }
        } catch (_: Exception) {
            AutomationCoordinator.clearPendingAutomation()
            ActionResult(
                success = false,
                summary = "WhatsApp call start nahi ho saki",
                category = "WhatsApp Call"
            )
        }
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        if (AutomationCoordinator.accessibilityConnected.value) return true
        val expected = "${context.packageName}/${VoiceBossAccessibilityService::class.java.canonicalName}"
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    fun readPermissionSnapshot(context: Context): PermissionSnapshot {
        val notifGranted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return PermissionSnapshot(
            recordAudio = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED,
            readContacts = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED,
            callPhone = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CALL_PHONE
            ) == PackageManager.PERMISSION_GRANTED,
            postNotifications = notifGranted,
            accessibilityEnabled = isAccessibilityEnabled(context)
        )
    }
}
