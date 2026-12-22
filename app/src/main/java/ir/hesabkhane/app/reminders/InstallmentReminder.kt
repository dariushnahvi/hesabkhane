package ir.hesabkhane.app.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import ir.hesabkhane.app.MainActivity
import ir.hesabkhane.app.data.InstallmentPlan
import ir.hesabkhane.app.data.LocalFinanceStore

object InstallmentReminder {
    private const val CHANNEL_ID = "installment_due"

    fun schedule(context: Context, plan: InstallmentPlan) {
        if (plan.paidPeriods >= plan.totalPeriods || plan.nextDueAt <= 0L) return
        val intent = Intent(context, InstallmentReminderReceiver::class.java).apply {
            putExtra("planId", plan.id)
            putExtra("title", plan.title)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            plan.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, plan.nextDueAt, pendingIntent)
    }

    fun cancel(context: Context, planId: String) {
        val intent = Intent(context, InstallmentReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            planId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(it)
            it.cancel()
        }
    }

    fun showNotification(context: Context, planId: String, title: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "یادآور اقساط",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "یادآوری سررسید قسط‌های ثبت‌شده" }
            )
        }
        val openApp = PendingIntent.getActivity(
            context,
            2001,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("یادآور سررسید قسط")
            .setContentText(title)
            .setStyle(Notification.BigTextStyle().bigText("سررسید قسط «$title» رسیده است. برای ثبت پرداخت، حساب‌خانه را باز کن."))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(planId.hashCode(), notification)
    }
}

class InstallmentReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val planId = intent.getStringExtra("planId").orEmpty()
        val title = intent.getStringExtra("title").orEmpty()
        if (planId.isBlank() || title.isBlank()) return
        val plan = LocalFinanceStore.loadInstallments(context).firstOrNull { it.id == planId } ?: return
        if (plan.paidPeriods < plan.totalPeriods) {
            InstallmentReminder.showNotification(context, planId, title)
        }
    }
}

class RestoreInstallmentRemindersReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val optedIn = context.getSharedPreferences("hesabkhane_local", Context.MODE_PRIVATE)
            .getBoolean("remindersEnabled", false)
        if (!optedIn) return
        LocalFinanceStore.loadInstallments(context)
            .filter { it.paidPeriods < it.totalPeriods && it.nextDueAt > System.currentTimeMillis() }
            .forEach { InstallmentReminder.schedule(context, it) }
        LocalFinanceStore.loadBillReminders(context)
            .filter { !it.paid }
            .forEach { BillReminderScheduler.schedule(context, it) }
    }
}
