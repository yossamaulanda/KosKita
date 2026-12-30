package com.koskita.app.utils

import com.koskita.app.data.model.SurveyStatus
import java.time.LocalDate

object SurveyRules {
    /** Jam kunjungan yang tersedia. */
    val TIME_SLOTS = listOf("09:00", "10:30", "13:00", "15:00", "16:30")

    /** Survei dapat dijadwalkan mulai besok hingga 30 hari ke depan. */
    const val MAX_DAYS_AHEAD = 30L

    fun validateDate(date: String, today: LocalDate = LocalDate.now()): String? {
        val d = runCatching { LocalDate.parse(date) }.getOrNull() ?: return "Pilih tanggal survei"
        return when {
            !d.isAfter(today) -> "Tanggal survei minimal besok"
            d.isAfter(today.plusDays(MAX_DAYS_AHEAD)) -> "Tanggal survei maksimal $MAX_DAYS_AHEAD hari ke depan"
            else -> null
        }
    }

    fun validateTime(time: String): String? =
        if (time !in TIME_SLOTS) "Pilih jam kunjungan" else null

    /** Transisi status yang diizinkan untuk pemilik. */
    fun canTransition(from: SurveyStatus, to: SurveyStatus): Boolean = when (from) {
        SurveyStatus.PENDING -> to == SurveyStatus.ACCEPTED || to == SurveyStatus.REJECTED
        SurveyStatus.ACCEPTED -> to == SurveyStatus.COMPLETED || to == SurveyStatus.REJECTED
        SurveyStatus.REJECTED, SurveyStatus.COMPLETED -> false
    }
}
