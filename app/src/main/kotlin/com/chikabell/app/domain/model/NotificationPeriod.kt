package com.chikabell.app.domain.model

import java.time.LocalDate
import java.time.ZoneId

/** The chosen dates are inclusive, in the timezone selected at registration. */
data class NotificationPeriod(val first: LocalDate, val last: LocalDate, val zone: ZoneId) {
    init { require(first <= last && first.year in 1900..9999 && last.year in 1900..9999) }
    val start: Long get() = first.atStartOfDay(zone).toInstant().toEpochMilli()
    val endExclusive: Long get() = last.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    operator fun contains(at: Long): Boolean = at >= start && at < endExclusive
    fun encode(): String = "$first|$last|$zone"
    companion object {
        fun parse(value: String?): NotificationPeriod? = value?.let {
            runCatching {
                val parts = it.split('|')
                require(parts.size == 3)
                NotificationPeriod(LocalDate.parse(parts[0]), LocalDate.parse(parts[1]), ZoneId.of(parts[2]))
            }.getOrNull()
        }
    }
}

fun SavedLocation.isWithinNotificationPeriod(at: Long): Boolean =
    periodSpec == null || NotificationPeriod.parse(periodSpec)?.let { at in it } == true

fun SavedLocation.hasExpired(at: Long): Boolean =
    periodSpec != null && NotificationPeriod.parse(periodSpec)?.let { at >= it.endExclusive } != false
