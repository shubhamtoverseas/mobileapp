package ai.maidmatch.`object`


import java.util.Calendar
import java.util.Locale

/**
 * Checks if both dates fall under same month
 *
 * @param other date to compare against
 *
 * @return true if both are in same month, false otherwise
 */
internal fun Calendar.isSameMonth(other: Calendar): Boolean {
    return ((this.get(Calendar.ERA) == other.get(Calendar.ERA))
            && (this.get(Calendar.YEAR) == other.get(Calendar.YEAR))
            && (this.get(Calendar.MONTH) == other.get(Calendar.MONTH)))
}

/**
 * Checks if both dates are for same day
 *
 * @param other date to compare against
 *
 * @return true if both are for same date, false otherwise
 */
internal fun Calendar.isSameDay(other: Calendar): Boolean {
    return this.isSameMonth(other) && (this.get(Calendar.DAY_OF_MONTH) == other.get(Calendar.DAY_OF_MONTH))
}


internal fun Calendar.getFullNameOfMonth(): String {
    return this.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.US)
        ?: throw IllegalStateException()
}

internal fun Calendar.isThisCalendarOfPreviousMonthFrom(reference: Calendar): Boolean {
    val temp = (reference.clone() as Calendar).apply {
        add(Calendar.MONTH, -1)
    }
    return (temp.get(Calendar.MONTH) == this.get(Calendar.MONTH))
}

internal fun Calendar.isThisCalendarOfNextMonthFrom(reference: Calendar): Boolean {
    val temp = (reference.clone() as Calendar).apply {
        add(Calendar.MONTH, 1)
    }
    return (temp.get(Calendar.MONTH) == this.get(Calendar.MONTH))
}

internal fun Calendar.removeTime(): Calendar {
    return this.apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
