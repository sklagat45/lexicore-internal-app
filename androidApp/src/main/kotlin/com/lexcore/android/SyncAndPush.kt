package com.lexcore.android

import android.content.Context
import androidx.work.*
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.lexcore.domain.repository.CaseRepository
import com.lexcore.domain.repository.ClientRepository
import com.lexcore.domain.repository.AppointmentRepository
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

// ─── Background Sync Manager ──────────────────────────────────────────────────

class SyncManager(private val context: Context) {

    fun schedulePeriodicSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest = PeriodicWorkRequestBuilder<LexCoreSyncWorker>(
            repeatInterval = 15,
            repeatIntervalTimeUnit = TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag("lexcore_sync")
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "lexcore_periodic_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            syncRequest
        )
    }

    fun cancelSync() {
        WorkManager.getInstance(context).cancelAllWorkByTag("lexcore_sync")
    }

    fun syncNow() {
        val request = OneTimeWorkRequestBuilder<LexCoreSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .addTag("lexcore_sync_now")
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }
}

// ─── Sync Worker ──────────────────────────────────────────────────────────────

class LexCoreSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val caseRepo: CaseRepository by inject()
    private val clientRepo: ClientRepository by inject()
    private val appointmentRepo: AppointmentRepository by inject()

    override suspend fun doWork(): Result {
        return try {
            // Run all syncs in parallel via coroutines
            val caseSync        = caseRepo.syncCases()
            val clientSync      = clientRepo.syncClients()
            val appointmentSync = appointmentRepo.syncAppointments()

            val failed = listOf(caseSync, clientSync, appointmentSync)
                .any { it.isFailure }

            if (failed && runAttemptCount < 3) Result.retry()
            else Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}

// ─── Firebase Cloud Messaging Service ────────────────────────────────────────

class LexCoreFirebaseMessagingService : FirebaseMessagingService(), KoinComponent {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Register new FCM token with LexCore backend
        // notificationApi.registerPushToken(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val data      = remoteMessage.data
        val eventType = data["eventType"] ?: return

        when (eventType) {
            "message.sent"        -> handleNewMessage(data)
            "case.assigned"       -> handleCaseAssigned(data)
            "appointment.booked"  -> handleAppointmentBooked(data)
            "invoice.created"     -> handleInvoiceCreated(data)
            "document.uploaded"   -> handleDocumentUploaded(data)
            else                  -> showGenericNotification(remoteMessage)
        }
    }

    private fun handleNewMessage(data: Map<String, String>) {
        val caseId    = data["caseId"]    ?: return
        val senderName = data["senderName"] ?: "Someone"
        val preview   = data["preview"]   ?: "New message"
        showNotification(
            id       = caseId.hashCode(),
            title    = "New message from $senderName",
            body     = preview,
            deepLink = "lexcore://cases/$caseId/chat"
        )
    }

    private fun handleCaseAssigned(data: Map<String, String>) {
        val caseId     = data["caseId"]     ?: return
        val caseNumber = data["caseNumber"] ?: ""
        showNotification(
            id       = ("assign_$caseId").hashCode(),
            title    = "Case assigned to you",
            body     = "You have been assigned to $caseNumber",
            deepLink = "lexcore://cases/$caseId"
        )
    }

    private fun handleAppointmentBooked(data: Map<String, String>) {
        val appointmentId = data["appointmentId"] ?: return
        val clientName    = data["clientName"]    ?: "A client"
        showNotification(
            id       = appointmentId.hashCode(),
            title    = "New appointment",
            body     = "$clientName booked a consultation",
            deepLink = "lexcore://appointments/$appointmentId"
        )
    }

    private fun handleInvoiceCreated(data: Map<String, String>) {
        val invoiceId = data["invoiceId"] ?: return
        val amount    = data["amount"]    ?: ""
        showNotification(
            id    = invoiceId.hashCode(),
            title = "Invoice created",
            body  = "Invoice for $amount is ready",
            deepLink = "lexcore://billing/invoices/$invoiceId"
        )
    }

    private fun handleDocumentUploaded(data: Map<String, String>) {
        val docName = data["documentName"] ?: "A document"
        val caseId  = data["caseId"]       ?: return
        showNotification(
            id    = (caseId + docName).hashCode(),
            title = "Document uploaded",
            body  = "$docName was added to your case",
            deepLink = "lexcore://cases/$caseId/documents"
        )
    }

    private fun showGenericNotification(message: RemoteMessage) {
        val notification = message.notification ?: return
        showNotification(
            id    = System.currentTimeMillis().toInt(),
            title = notification.title ?: "LexCore",
            body  = notification.body  ?: "",
            deepLink = null
        )
    }

    private fun showNotification(id: Int, title: String, body: String, deepLink: String?) {
        val channelId = "lexcore_notifications"
        val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId, "LexCore Notifications",
                android.app.NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "LexCore case and message notifications" }
            manager.createNotificationChannel(channel)
        }

        val intent = android.content.Intent(this, MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
            deepLink?.let { putExtra("deepLink", it) }
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            this, id, intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val notification = androidx.core.app.NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(id, notification)
    }
}
