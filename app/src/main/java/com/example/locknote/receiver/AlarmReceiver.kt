package com.example.locknote.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.locknote.notification.NotificationManager

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TASK_TITLE = "extra_task_title"
        const val EXTRA_NOTE_ID = "extra_note_id"

        const val EXTRA_NOTE_TITLE = "extra_note_title"
        private const val TAG = "AlarmReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "onReceive called with intent: $intent")
        val taskId = intent.getIntExtra(EXTRA_TASK_ID, -1)
        val noteId = intent.getIntExtra(EXTRA_NOTE_ID, -1)
        Log.d(TAG, "Extracted IDs: taskId=$taskId, noteId=$noteId")

        val notificationManager = NotificationManager(context)

        if (taskId != -1) {
            notificationManager.showTaskReminderNotification(taskId)
        }

        if (noteId != -1) {
            notificationManager.showNoteReminderNotification(noteId)
        }
    }
}
