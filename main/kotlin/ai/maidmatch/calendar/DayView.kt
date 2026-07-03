package ai.maidmatch.calendar

import ai.maidmatch.R
import android.content.Context
import android.util.AttributeSet
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class DayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr) {

    var date: Calendar? = null
    private val dateFormat = SimpleDateFormat("d", Locale.US)

    internal fun bind(date: Calendar) {
        this.date = date
        text = dateFormat.format(date.time)
    }

    internal fun decorate(
        @ColorInt textColor: Int,
        @DrawableRes drawableRes: Int,
        workerAvailableDay: Boolean,
        isInterview: Boolean,
        futureDays: Boolean
    ) {
        // Default style
        isClickable = false
        typeface = ResourcesCompat.getFont(context, R.font.mabry_pro)
        background = null

        when {
            isInterview -> {
                // Interview day
                setTextColor(textColor)
            }
            workerAvailableDay -> {
                // Available worker day
                isClickable = true
                typeface = ResourcesCompat.getFont(context, R.font.mabry_pro_bold)
                background = if (drawableRes != DayDecorator.NO_ICON) {
                    ContextCompat.getDrawable(context, drawableRes)
                } else {
                    null
                }
                setTextColor(textColor)
            }
            futureDays -> {
                // Future day
                isClickable = true
                background = if (drawableRes != DayDecorator.NO_ICON) {
                    ContextCompat.getDrawable(context, drawableRes)
                } else {
                    null
                }
                setTextColor(textColor)
            }
            else -> {
                // Fallback (past days or disabled)
                setTextColor(textColor)
            }
        }
    }
}
