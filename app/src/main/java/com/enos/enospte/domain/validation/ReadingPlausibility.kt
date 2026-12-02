package com.enos.enospte.domain.validation

import com.enos.enospte.data.model.Meter
import com.enos.enospte.data.model.Reading
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow

/**
 * Soft plausibility check for a new reading. Returns a warning text or null.
 * The user can always save anyway (e.g. after a meter replacement).
 *
 * Cumulative meters (counters): warn on any drop below the last reading, and on an increase
 * clearly faster than anything seen before for this meter.
 * Other meters (temperature, pressure ...): warn when the value lies well outside the range
 * of the recent readings.
 * With too little history no warning is given.
 */
object ReadingPlausibility {

    /** Readings considered as history. */
    private const val HISTORY_SIZE = 20

    /** Cumulative: increase may be at most this many times the fastest rate seen so far. */
    private const val MAX_RATE_FACTOR = 2.0

    /** Cumulative: intervals shorter than this are ignored when computing rates. */
    private const val MIN_INTERVAL_MS = 60 * 60 * 1000L

    /** Cumulative: minimum number of usable intervals before jumps are checked. */
    private const val MIN_RATES = 2

    /** Non-cumulative: number of recent values that define the usual range. */
    private const val RANGE_SIZE = 10

    /** Non-cumulative: minimum number of recent values before the range is checked. */
    private const val MIN_RANGE_VALUES = 3

    /** Non-cumulative: tolerance outside the range, as share of the value magnitude (if larger than the range width). */
    private const val RANGE_RELATIVE_MARGIN = 0.2

    fun check(meter: Meter, value: Double, nowMs: Long, meterReadings: List<Reading>): String? {
        val history = meterReadings
            .filter { it.meterId == meter.id }
            .sortedBy { it.timestampMs }
            .takeLast(HISTORY_SIZE)
        val last = history.lastOrNull() ?: return null
        return if (meter.cumulative) checkCumulative(meter, value, nowMs, history, last)
        else checkRange(meter, value, history)
    }

    private fun checkCumulative(meter: Meter, value: Double, nowMs: Long, history: List<Reading>, last: Reading): String? {
        if (value < last.value) {
            return "Vrednost ${fmt(meter, value)} je manjša od zadnjega odčitka ${fmt(meter, last.value)}.\n\n" +
                "Števec običajno samo narašča. Če je bil števec zamenjan ali ponastavljen, lahko shraniš vseeno."
        }
        val rates = history.zipWithNext()
            .filter { (a, b) -> b.timestampMs - a.timestampMs >= MIN_INTERVAL_MS && b.value >= a.value }
            .map { (a, b) -> (b.value - a.value) / hours(b.timestampMs - a.timestampMs) }
        if (rates.size < MIN_RATES) return null
        val maxRate = rates.max()
        if (maxRate <= 0.0) return null // device was stopped so far; any start-up is plausible
        val elapsedHours = max(hours(nowMs - last.timestampMs), 1.0)
        val increase = value - last.value
        val allowed = maxRate * MAX_RATE_FACTOR * elapsedHours
        if (increase <= allowed) return null
        return "Porast je nenavadno velik: +${fmt(meter, increase)} v ${durationText(elapsedHours)} od zadnjega odčitka " +
            "(${fmt(meter, last.value)}).\n\nDo zdaj je bil porast v takem času največ približno " +
            "${fmt(meter, maxRate * elapsedHours)}. Preveri vpis."
    }

    private fun checkRange(meter: Meter, value: Double, history: List<Reading>): String? {
        val values = history.takeLast(RANGE_SIZE).map { it.value }
        if (values.size < MIN_RANGE_VALUES) return null
        val min = values.min()
        val maxValue = values.max()
        val step = 10.0.pow(-meter.decimals)
        val margin = maxOf(maxValue - min, RANGE_RELATIVE_MARGIN * max(abs(min), abs(maxValue)), step)
        if (value >= min - margin && value <= maxValue + margin) return null
        val direction = if (value < min) "nižja" else "višja"
        return "Vrednost ${fmt(meter, value)} je precej $direction od običajnih vrednosti " +
            "(zadnjih ${values.size} odčitkov: ${fmt(meter, min)} – ${fmt(meter, maxValue)}).\n\n" +
            "Če je naprava ustavljena ali so razmere drugačne, lahko shraniš vseeno."
    }

    private fun hours(ms: Long): Double = ms / 3_600_000.0

    private fun durationText(hours: Double): String =
        if (hours < 48) "${hours.toInt()} h" else "${(hours / 24).toInt()} dneh"

    private fun fmt(meter: Meter, value: Double): String {
        val number = String.format(Locale.forLanguageTag("sl-SI"), "%.${meter.decimals}f", value)
        return if (meter.unit.isBlank()) number else "$number ${meter.unit}"
    }
}
