package ai.maidmatch.calendar

import java.util.Calendar

fun interface OnDateSelectListener {
    fun onDateSelected(date: Calendar?)
}
