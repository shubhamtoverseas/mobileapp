package ai.maidmatch.`object`

import ai.maidmatch.R
import android.content.Context
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import java.util.Locale

object FontManager {

    private var cooperLight: Typeface? = null
    private var cooperMedium: Typeface? = null

    private fun getExcludedFonts(context: Context): Set<Typeface> {
        if (cooperLight == null) cooperLight = ResourcesCompat.getFont(context, R.font.cooper_light)
        if (cooperMedium == null) cooperMedium = ResourcesCompat.getFont(context, R.font.cooper_medium)
        return setOfNotNull(cooperLight, cooperMedium)
    }

    fun applyLocalizedFont(rootView: View?, context: Context) {
        if (rootView == null) return

        if (rootView is ViewGroup) {
            for (i in 0 until rootView.childCount) {
                applyLocalizedFont(rootView.getChildAt(i), context)
            }
        } else if (rootView is TextView) {
            applyFontToTextView(rootView, context)
        }
    }
    private fun applyFontToTextView(textView: TextView, context: Context) {
        val lang = Locale.getDefault().language
        val (typeface, _) = when {
            lang == "zh"  ->
                ResourcesCompat.getFont(context, R.font.noto_sans_subset_tc) to "Noto Sans TC"
            else -> null to null
        }

        // Don't override cooper fonts (used for names/titles that should keep original styling)
        val excludedFonts = getExcludedFonts(context)
        if (textView.typeface in excludedFonts) {
            return
        }

        typeface?.let {
            textView.typeface = it
        }
    }
}
