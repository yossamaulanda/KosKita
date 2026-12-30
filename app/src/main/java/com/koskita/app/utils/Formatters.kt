package com.koskita.app.utils

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    val indonesia: Locale = Locale.Builder().setLanguage("id").setRegion("ID").build()

    /** 1450000 → "Rp 1.450.000" */
    fun rupiah(value: Long): String {
        val nf = NumberFormat.getNumberInstance(indonesia)
        return "Rp " + nf.format(value)
    }

    fun shortRupiah(value: Long): String = when {
        value >= 1_000_000 -> {
            val jt = value / 1_000_000.0
            if (jt % 1.0 == 0.0) "${jt.toLong()} jt" else String.format(indonesia, "%.1f jt", jt)
        }
        value >= 1_000 -> "${value / 1_000} rb"
        else -> value.toString()
    }

    private val dateLong = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", indonesia)
    private val dateShort = DateTimeFormatter.ofPattern("d MMM yyyy", indonesia)

    /** "2026-11-22" → "Minggu, 22 Nov 2026" */
    fun surveyDate(isoDate: String): String =
        runCatching { LocalDate.parse(isoDate).format(dateLong) }.getOrDefault(isoDate)

    fun timestamp(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().format(dateShort)

    /** "Yossa Yudhistira Maulanda" → "Yossa Y." (identitas penulis ulasan disamarkan) */
    fun maskName(fullName: String): String {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "Penghuni"
            parts.size == 1 -> parts[0]
            else -> "${parts[0]} ${parts[1].first().uppercaseChar()}."
        }
    }

    fun greeting(hour: Int): String = when (hour) {
        in 4..10 -> "Selamat pagi"
        in 11..14 -> "Selamat siang"
        in 15..17 -> "Selamat sore"
        else -> "Selamat malam"
    }
}
