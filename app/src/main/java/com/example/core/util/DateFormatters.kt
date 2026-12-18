package com.example.core.util

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

fun Int.toBengaliDigits(): String = this.toString().toBengaliDigits()

fun Long.toBengaliDigits(): String = this.toString().toBengaliDigits()

fun String.toBengaliDigits(): String = buildString(length) {
    for (ch in this@toBengaliDigits) {
        if (ch in '0'..'9') {
            append(bengaliDigits[ch - '0'])
        } else {
            append(ch)
        }
    }
}

fun formatTimestampBengali(timestamp: Timestamp?): String {
    val date = (timestamp ?: Timestamp.now()).toDate()
    val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("bn", "BD"))
    return formatter.format(date).toBengaliDigits()
}
