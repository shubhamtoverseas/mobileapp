package ai.maidmatch.utils

import android.view.View
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat

/**
 * Sets the view's background from a drawable resource using the view's own context.
 * Replaces the repeated 5-line `view.background = ContextCompat.getDrawable(this, res)`
 * boilerplate that dominates the form/dialog screens.
 */
fun View.setBackgroundRes(@DrawableRes resId: Int) {
    background = ContextCompat.getDrawable(context, resId)
}
