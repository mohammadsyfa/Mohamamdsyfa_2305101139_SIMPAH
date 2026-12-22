package com.example.simpah.util

import com.google.android.material.datepicker.MaterialDatePicker
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Tanggal hari ini dalam bentuk milidetik UTC (tengah malam), sama dengan hasil kalender pemilih tanggal. */
fun hariIniUtc(): Long = MaterialDatePicker.todayInUtcMilliseconds()

fun formatTanggal(utcMillis: Long): String {
    val f = SimpleDateFormat("EEEE, d MMM yyyy", Locale.forLanguageTag("id-ID"))
    f.timeZone = TimeZone.getTimeZone("UTC")
    return f.format(Date(utcMillis))
}

/** Hari Sabtu berikutnya (ke = 1 untuk yang terdekat, 2 untuk sesudahnya, dst). */
fun sabtuMendatang(ke: Int): Long {
    val awal = hariIniUtc()
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.timeInMillis = awal
    val hari = cal.get(Calendar.DAY_OF_WEEK)
    var selisih = (Calendar.SATURDAY - hari + 7) % 7
    if (selisih == 0) selisih = 7
    return awal + (selisih + 7L * (ke - 1)) * 86_400_000L
}
