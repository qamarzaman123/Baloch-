package com.example.service

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.engine.AutomationCoordinator
import com.example.model.PendingAutomation

/**
 * Scoped Accessibility Service for WhatsApp and WhatsApp Business.
 * Only executes actions when Voice Boss has an active, non-expired pending automation.
 */
class VoiceBossAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var lastActionTimeMs = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        AutomationCoordinator.setAccessibilityConnected(true)
    }

    override fun onDestroy() {
        AutomationCoordinator.setAccessibilityConnected(false)
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onInterrupt() {
        // No ongoing speech interruption needed
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg != WHATSAPP_PKG && pkg != WHATSAPP_BUSINESS_PKG) return

        val pending = AutomationCoordinator.activePendingAutomation() ?: return
        val now = System.currentTimeMillis()
        if (now - lastActionTimeMs < ACTION_DEBOUNCE_MS) return

        val root = rootInActiveWindow ?: return

        when (pending) {
            is PendingAutomation.SendWhatsAppMessage -> {
                handleWhatsAppAutoSend(root, pkg, pending)
            }

            is PendingAutomation.ClickWhatsAppCall -> {
                handleWhatsAppAutoCall(root, pkg, pending)
            }
        }
    }

    private fun handleWhatsAppAutoSend(
        root: AccessibilityNodeInfo,
        pkg: String,
        pending: PendingAutomation.SendWhatsAppMessage
    ) {
        // Ensure message input contains the requested text
        val entryNodes = root.findAccessibilityNodeInfosByViewId("$pkg:id/entry")
        val entryNode = entryNodes?.firstOrNull()
        if (entryNode != null) {
            val currentText = entryNode.text?.toString().orEmpty()
            if (currentText.isBlank() && pending.message.isNotBlank()) {
                val args = Bundle().apply {
                    putCharSequence(
                        AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                        pending.message
                    )
                }
                entryNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                lastActionTimeMs = System.currentTimeMillis()
                // Wait briefly for WhatsApp to reveal Send button instead of mic button
                handler.postDelayed({
                    val refreshedRoot = rootInActiveWindow ?: return@postDelayed
                    tryClickSendButton(refreshedRoot, pkg, pending)
                }, 420L)
                return
            }
        }

        tryClickSendButton(root, pkg, pending)
    }

    private fun tryClickSendButton(
        root: AccessibilityNodeInfo,
        pkg: String,
        pending: PendingAutomation.SendWhatsAppMessage
    ) {
        // Check Send button by official view ID first
        val sendById = root.findAccessibilityNodeInfosByViewId("$pkg:id/send")
            ?.firstOrNull { it.isVisibleToUser && it.isEnabled }

        val target = sendById ?: findNodeByDescriptions(
            root = root,
            descriptions = SEND_CONTENT_DESCRIPTIONS,
            clickableOnly = true
        )

        if (target != null) {
            // Do NOT click the Voice note button by mistake!
            val desc = target.contentDescription?.toString()?.lowercase().orEmpty()
            if (desc.contains("voice") || desc.contains("record") || desc.contains("mic") || desc.contains("آواز")) {
                return
            }

            if (performSafeClick(target)) {
                lastActionTimeMs = System.currentTimeMillis()
                AutomationCoordinator.consumePendingAutomation()
                AutomationCoordinator.recordActionResult(
                    spokenText = "",
                    actionText = "${pending.contactName} ko WhatsApp message send ho gaya: \"${pending.message}\"",
                    category = "WhatsApp",
                    success = true
                )
            }
        }
    }

    private fun handleWhatsAppAutoCall(
        root: AccessibilityNodeInfo,
        pkg: String,
        pending: PendingAutomation.ClickWhatsAppCall
    ) {
        // First handle confirmation dialog ("Start voice/video call?") if visible
        val confirmButton = root.findAccessibilityNodeInfosByViewId("android:id/button1")
            ?.firstOrNull { node ->
                val text = node.text?.toString()?.lowercase().orEmpty()
                text.contains("call") || text.contains("کال")
            }
        if (confirmButton != null && performSafeClick(confirmButton)) {
            lastActionTimeMs = System.currentTimeMillis()
            AutomationCoordinator.consumePendingAutomation()
            AutomationCoordinator.recordActionResult(
                spokenText = "",
                actionText = "${pending.contactName} ko WhatsApp call lag rahi hai",
                category = "WhatsApp Call",
                success = true
            )
            return
        }

        val viewId = if (pending.isVideo) {
            "$pkg:id/menuitem_video_call"
        } else {
            "$pkg:id/menuitem_call"
        }

        val callById = root.findAccessibilityNodeInfosByViewId(viewId)
            ?.firstOrNull { it.isVisibleToUser && it.isEnabled }

        val target = callById ?: findNodeByDescriptions(
            root = root,
            descriptions = if (pending.isVideo) VIDEO_CALL_DESCRIPTIONS else VOICE_CALL_DESCRIPTIONS,
            clickableOnly = true
        )

        if (target != null && performSafeClick(target)) {
            lastActionTimeMs = System.currentTimeMillis()
            // Keep brief confirmation window or consume after tapping call button
            handler.postDelayed({
                val refreshed = rootInActiveWindow
                val dialogBtn = refreshed?.findAccessibilityNodeInfosByViewId("android:id/button1")
                    ?.firstOrNull { node ->
                        val text = node.text?.toString()?.lowercase().orEmpty()
                        text.contains("call") || text.contains("کال")
                    }
                if (dialogBtn != null) {
                    performSafeClick(dialogBtn)
                }
            }, 500L)
            AutomationCoordinator.consumePendingAutomation()
            val label = if (pending.isVideo) "video call" else "voice call"
            AutomationCoordinator.recordActionResult(
                spokenText = "",
                actionText = "${pending.contactName} ko WhatsApp $label laga di",
                category = "WhatsApp Call",
                success = true
            )
        }
    }

    private fun findNodeByDescriptions(
        root: AccessibilityNodeInfo,
        descriptions: Set<String>,
        clickableOnly: Boolean
    ): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.isVisibleToUser) {
                val desc = node.contentDescription?.toString()?.trim()?.lowercase()
                if (desc != null && descriptions.any { desc == it || desc.startsWith(it) }) {
                    if (!clickableOnly || node.isClickable || node.parent?.isClickable == true) {
                        return node
                    }
                }
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun performSafeClick(node: AccessibilityNodeInfo): Boolean {
        if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return true
        }
        var parent = node.parent
        var depth = 0
        while (parent != null && depth < 3) {
            if (parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
            parent = parent.parent
            depth++
        }
        return false
    }

    companion object {
        private const val WHATSAPP_PKG = "com.whatsapp"
        private const val WHATSAPP_BUSINESS_PKG = "com.whatsapp.w4b"
        private const val ACTION_DEBOUNCE_MS = 350L

        private val SEND_CONTENT_DESCRIPTIONS = setOf(
            "send", "bhejen", "بھیجیں", "send message"
        )
        private val VOICE_CALL_DESCRIPTIONS = setOf(
            "voice call", "audio call", "call", "وائس کال", "آڈیو کال", "کال"
        )
        private val VIDEO_CALL_DESCRIPTIONS = setOf(
            "video call", "ویڈیو کال"
        )
    }
}
