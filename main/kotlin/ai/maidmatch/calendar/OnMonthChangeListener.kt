package ai.maidmatch.calendar

import java.util.Calendar

fun interface OnMonthChangeListener {
    fun onMonthChanged(oldMonth: Calendar?, newMonth: Calendar?)
}
