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
import ir.hesabkhane.app.data.BillReminder
import ir.hesabkhane.app.data.LocalFinanceStore

object BillReminderScheduler {
    private const val CHANNEL_ID="bill_due"

    fun schedule(context:Context,bill:BillReminder) {
        if(bill.paid) return
        val triggerAt=if(bill.snoozedUntil>System.currentTimeMillis()) bill.snoozedUntil else bill.dueAt
        val intent=Intent(context,BillReminderReceiver::class.java).apply {
            putExtra("billId",bill.id)
        }
        val pending=PendingIntent.getBroadcast(context,bill.id.hashCode(),intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val manager=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,triggerAt,pending)
    }

    fun cancel(context:Context,billId:String) {
        val intent=Intent(context,BillReminderReceiver::class.java)
        val pending=PendingIntent.getBroadcast(context,billId.hashCode(),intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        pending?.let {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(it)
            it.cancel()
        }
    }

    fun showNotification(context:Context,bill:BillReminder) {
        if(Build.VERSION.SDK_INT>=33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) return
        val manager=context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.O) manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID,"یادآور قبض و بدهی",NotificationManager.IMPORTANCE_DEFAULT).apply {
                description="یادآوری سررسید قبض‌ها و بدهی‌های ثبت‌شده"
            }
        )
        val open=PendingIntent.getActivity(context,2301,Intent(context,MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification=Notification.Builder(context,CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("یادآور قبض یا بدهی")
            .setContentText(bill.title)
            .setStyle(Notification.BigTextStyle().bigText("سررسید «${bill.title}» رسیده است. برای ثبت پرداخت یا تعویق، حساب‌خانه را باز کن."))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(bill.id.hashCode(),notification)
    }
}

class BillReminderReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val id=intent.getStringExtra("billId").orEmpty()
        if(id.isBlank()) return
        val bill=LocalFinanceStore.loadBillReminders(context).firstOrNull{it.id==id} ?: return
        if(bill.paid) return
        val nextTrigger=if(bill.snoozedUntil>System.currentTimeMillis())bill.snoozedUntil else bill.dueAt
        if(nextTrigger>System.currentTimeMillis()) {
            BillReminderScheduler.schedule(context,bill)
            return
        }
        BillReminderScheduler.showNotification(context,bill)
    }
}
