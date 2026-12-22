package ir.hesabkhane.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateDisplay {
    @Volatile var usePersianCalendar:Boolean = true

    fun format(timestamp:Long):String {
        if(usePersianCalendar) return runCatching {
            val locale=Locale.forLanguageTag("fa-IR-u-ca-persian")
            val formatter=android.icu.text.SimpleDateFormat("d MMMM yyyy",locale)
            formatter.calendar=android.icu.util.Calendar.getInstance(locale)
            formatter.format(Date(timestamp))
        }.getOrDefault("")
        return SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(Date(timestamp))
    }
}
