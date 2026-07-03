package ai.maidmatch.utils

import ai.maidmatch.models.RolesResponse
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

/**
 * Pure date-range helpers extracted from [ai.maidmatch.base.BaseActivity] (AN-27 god-class
 * reduction). They build the month/year option lists for the experience/contract date pickers and
 * parse stored dates. Localized month names are passed in (the resource lookup stays on the
 * Activity) so these stay pure and unit-testable; BaseActivity keeps thin delegating methods.
 */
object DateRangeUtils {

    private const val EARLIEST_YEAR = 1990
    private const val FUTURE_MONTHS = 35

    /** Month options 1..12 built from the given localized month names. */
    fun monthOptions(localizedMonths: List<String>): List<RolesResponse> =
        localizedMonths.mapIndexed { i, m ->
            RolesResponse().apply { id = i + 1; name = m }
        }

    /** Start-date years: current year down to [EARLIEST_YEAR]. */
    fun startYearOptions(): List<RolesResponse> {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        return (currentYear downTo EARLIEST_YEAR).map { y ->
            RolesResponse().apply { id = y; name = y.toString() }
        }
    }

    /** End-date years: the next 36 months' years (desc), then current (if not already), then past. */
    fun endYearOptions(): List<RolesResponse> {
        val result = ArrayList<RolesResponse>()
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)

        val futureSet = mutableSetOf<Int>()
        val futureCal = Calendar.getInstance()
        repeat(FUTURE_MONTHS) {
            futureCal.add(Calendar.MONTH, 1)
            futureSet.add(futureCal.get(Calendar.YEAR))
        }

        futureSet.sortedDescending().forEach { y ->
            result.add(RolesResponse().apply { id = y; name = y.toString() })
        }
        if (!futureSet.contains(currentYear)) {
            result.add(RolesResponse().apply { id = currentYear; name = currentYear.toString() })
        }
        for (y in currentYear - 1 downTo EARLIEST_YEAR) {
            result.add(RolesResponse().apply { id = y; name = y.toString() })
        }
        return result
    }

    /** Months selectable for a start date in [selectedYear] (capped at the current month this year). */
    fun startAllowedMonths(selectedYear: Int, localizedMonths: List<String>): List<RolesResponse> {
        val today = Calendar.getInstance()
        val currentYear = today.get(Calendar.YEAR)
        val currentMonth = today.get(Calendar.MONTH) + 1
        val endMonth = if (selectedYear == currentYear) currentMonth else 12
        return (1..endMonth).map {
            RolesResponse().apply { id = it; name = localizedMonths[it - 1] }
        }
    }

    /** Months selectable for an end date in [selectedYear] (capped at the +35-month horizon). */
    fun endAllowedMonths(selectedYear: Int, localizedMonths: List<String>): List<RolesResponse> {
        val maxCal = Calendar.getInstance().apply { add(Calendar.MONTH, FUTURE_MONTHS) }
        val maxYear = maxCal.get(Calendar.YEAR)
        val maxMonth = maxCal.get(Calendar.MONTH) + 1
        val endMonth = if (selectedYear == maxYear) maxMonth else 12
        return (1..endMonth).map {
            RolesResponse().apply { id = it; name = localizedMonths[it - 1] }
        }
    }

    /** Parses "yyyy-MM" or "yyyy-MM-dd" into (year, month); null on any other shape / parse error. */
    fun extractYearMonth(dateString: String): Pair<Int, Int>? {
        return try {
            when (dateString.length) {
                // yyyy-MM
                7 -> {
                    val yearMonth = YearMonth.parse(
                        dateString,
                        DateTimeFormatter.ofPattern("yyyy-MM", Locale.ENGLISH)
                    )
                    Pair(yearMonth.year, yearMonth.monthValue)
                }
                // yyyy-MM-dd
                10 -> {
                    val localDate = LocalDate.parse(
                        dateString,
                        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)
                    )
                    Pair(localDate.year, localDate.monthValue)
                }
                else -> null
            }
        } catch (e: Exception) {
            e.reportNonFatal()
            null
        }
    }
}
