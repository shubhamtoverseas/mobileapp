package ai.maidmatch.calendar

import ai.maidmatch.`object`.isSameDay
import ai.maidmatch.`object`.removeTime
import androidx.annotation.ColorInt
import java.util.Calendar

class DayDecorator(
    date: Calendar,
    @param:ColorInt val textColor: Int,
    val drawableRes: Int,
    val workerDay:Boolean,
    val isInterview:Boolean,
    val isFutureDays:Boolean
) {
    companion object {
        const val NO_ICON = -1
    }

    val date: Calendar = (date.clone() as Calendar).removeTime()

    fun clone(): DayDecorator {
        return DayDecorator(
            date = (this.date.clone() as Calendar),
            textColor = this.textColor,
            drawableRes = this.drawableRes,
            workerDay = this.workerDay,
            isInterview = this.isInterview,
            isFutureDays = this.isFutureDays
        )
    }

    override fun equals(other: Any?): Boolean {
        return if ((other != null) && (other is DayDecorator)) {
            this.date.isSameDay(other.date)
                    && (this.textColor == other.textColor)
                    && (this.drawableRes == other.drawableRes)
                    && (this.isInterview == other.isInterview)
                    && (this.isFutureDays == other.isFutureDays)
                    && (this.workerDay == other.workerDay)
        } else {
            false
        }
    }

    override fun hashCode(): Int {
        return (this.date.timeInMillis + this.textColor).toInt()
    }
}
