package com.example.services

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

class JarvisNotificationListener : NotificationListenerService() {
    companion object {
        var isConnected = false
        private var lastActiveReplyAction: Notification.Action? = null

        fun replyToLastNotification(context: Context, replyText: String): Boolean {
            val action = lastActiveReplyAction ?: return false
            val remoteInputs = action.remoteInputs ?: return false
            for (remoteInput in remoteInputs) {
                val bundle = Bundle().apply {
                    putCharSequence(remoteInput.resultKey, replyText)
                }
                val intent = Intent().apply {
                    putExtras(bundle)
                }
                try {
                    android.app.RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
                    action.actionIntent.send(context, 0, intent)
                    lastActiveReplyAction = null
                    return true
                } catch (e: Exception) {
                    Log.e("JarvisNotification", "Error replying: ${e.message}")
                }
            }
            return false
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isConnected = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        val sbnNonNull = sbn ?: return
        val packageName = sbnNonNull.packageName

        val extras = sbnNonNull.notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""

        if (title.isEmpty() || text.isEmpty()) return

        val actions = sbnNonNull.notification.actions
        if (actions != null) {
            for (action in actions) {
                if (action.remoteInputs != null) {
                    lastActiveReplyAction = action
                    break
                }
            }
        }

        val intent = Intent("com.example.NOTIFICATION_RECEIVED").apply {
            putExtra("packageName", packageName)
            putExtra("title", title)
            putExtra("text", text)
        }
        sendBroadcast(intent)
    }
}
