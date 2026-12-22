package com.example.simpah.util

import android.content.Context
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val localeId: Locale = Locale.forLanguageTag("id-ID")

fun formatRupiah(angka: Int): String =
    "Rp " + NumberFormat.getNumberInstance(localeId).format(angka)

fun formatBerat(kg: Double): String =
    if (kg % 1.0 == 0.0) "${kg.toInt()} kg" else "$kg kg"

fun tanggalSekarang(): String =
    SimpleDateFormat("d MMM yyyy", localeId).format(Date())

fun Context.toast(pesan: String) {
    Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show()
}

fun buatInput(context: Context, hint: String, inputType: Int, isi: String = ""): EditText {
    val et = EditText(context)
    et.hint = hint
    et.inputType = inputType
    et.setText(isi)
    return et
}

fun buatFormDialogView(context: Context, vararg fields: EditText): LinearLayout {
    val box = LinearLayout(context)
    box.orientation = LinearLayout.VERTICAL
    val pad = (20 * context.resources.displayMetrics.density).toInt()
    box.setPadding(pad, pad / 2, pad, 0)
    for (f in fields) box.addView(f)
    return box
}
