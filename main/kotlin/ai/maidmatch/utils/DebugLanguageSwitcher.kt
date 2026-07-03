package ai.maidmatch.utils

import ai.maidmatch.BuildConfig
import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.`object`.Constants
import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import kotlin.math.hypot

private const val DEBUG_LANG_TAG = "debug_language_switcher"

/**
 * QA-only floating language switcher.
 *
 * Adds a small draggable pill (default: top-right) to the current screen with one segment per
 * language available to the signed-in user's role:
 *   - Employer role -> E (English) | SC (Simplified Chinese) | TC (Traditional Chinese)
 *   - Helper/worker -> E (English) | I (Indonesian)
 *
 * Tapping a segment persists the language and `recreate()`s the activity, which re-runs
 * [BaseActivity.attachBaseContext] and applies the new locale in place — the exact same mechanism
 * the Language settings screen uses. This lets a tester flip language on whatever screen they are
 * on to verify translation strings without navigating away.
 *
 * Shown ONLY on non-production builds (staging/debug) so it can never reach real users.
 */
@SuppressLint("ClickableViewAccessibility")
internal fun BaseActivity.attachDebugLanguageSwitcher() {
    // Never on the production flavor. Staging (debug + release) is what QA installs.
    if (BuildConfig.HOST_TYPE == "production") return

    // Only after a role has been chosen (hidden on splash / language / role-select for a fresh user,
    // where the role is still unset). The role decides which languages to offer.
    val role = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
    if (role <= 0) return

    val content = findViewById<FrameLayout>(android.R.id.content) ?: return
    // Already attached to this activity instance (onResume can fire repeatedly) — keep it (and its
    // dragged position). After a switch we recreate(), so the fresh instance rebuilds with the new
    // highlight.
    if (content.findViewWithTag<View>(DEBUG_LANG_TAG) != null) return

    val isEmployer = role == Constants.EMPLOYEE || role == Constants.EMPLOYER
    val languages: List<Pair<String, String>> = if (isEmployer) {
        listOf(
            "E" to Constants.ENGLISH_CODE,
            "SC" to Constants.SIMPLIFIED_CHINESE_CODE,
            "TC" to Constants.TRADITIONAL_CHINESE_CODE,
        )
    } else {
        listOf(
            "E" to Constants.ENGLISH_CODE,
            "I" to Constants.INDONESIAN_API_CODE,
        )
    }
    var current = MaidMatchApp.LANGUAGE_CODE

    // Self-heal the language↔role rule WITHOUT recreate(): if a language is set that this role can't
    // use (e.g. Indonesian carried into an employer flow), silently reset the persisted language to
    // English so the following screens render correctly. We must NOT recreate() from this onResume
    // attach path — doing so left the pill missing after a storage clear (the activity recreates
    // before the pill ever attaches). A blank/unset language (fresh storage, no language chosen yet)
    // is left alone — it isn't "wrong for the role", so the pill still appears.
    if (current.isNotBlank() && languages.none { it.second == current }) {
        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_LANGUAGE_CODE, Constants.ENGLISH_CODE)
        MaidMatchApp.LANGUAGE_CODE = Constants.ENGLISH_CODE
        current = Constants.ENGLISH_CODE
    }

    // App primary colour (the same blue as the selected bottom-nav tab). Active segment uses it at
    // full opacity; inactive uses a light tint so the current language still stands out.
    val primary = ContextCompat.getColor(this, R.color.colorPrimary)
    val primaryTint = (primary and 0x00FFFFFF) or (0x33 shl 24) // ~20% alpha

    val density = resources.displayMetrics.density
    fun dp(value: Int) = (value * density).toInt()

    // No background / padding / elevation on the container — only the coloured text pills are
    // visible (the previous dark container box and its drop-shadow are intentionally gone).
    val container = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        tag = DEBUG_LANG_TAG
    }

    languages.forEach { (label, code) ->
        val active = code == current
        val seg = TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(if (active) Color.WHITE else primary)
            textSize = 13f
            typeface = if (active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            minWidth = dp(34)
            val h = dp(9)
            val v = dp(6)
            setPadding(h, v, h, v)
            // Both buttons are primary-coloured; active is the solid fill, inactive a light tint.
            background = GradientDrawable().apply {
                cornerRadius = dp(6).toFloat()
                setColor(if (active) primary else primaryTint)
            }
        }
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        if (container.childCount > 0) lp.marginStart = dp(6)
        container.addView(seg, lp)
    }

    val params = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.WRAP_CONTENT,
        FrameLayout.LayoutParams.WRAP_CONTENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.END
        topMargin = dp(96)
        marginEnd = dp(10)
    }

    // Drag the whole pill; a tap (no drag) on a segment switches to that language.
    val slop = dp(8).toFloat()
    var downRawX = 0f
    var downRawY = 0f
    var startTx = 0f
    var startTy = 0f
    var dragging = false
    container.setOnTouchListener { v, e ->
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = e.rawX
                downRawY = e.rawY
                startTx = v.translationX
                startTy = v.translationY
                dragging = false
                true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.rawX - downRawX
                val dy = e.rawY - downRawY
                if (!dragging && hypot(dx, dy) > slop) dragging = true
                if (dragging) {
                    v.translationX = startTx + dx
                    v.translationY = startTy + dy
                }
                true           }
            MotionEvent.ACTION_UP -> {
                if (!dragging) {
                    val idx = segmentIndexAt(container, e.x)
                    if (idx in languages.indices) {
                        val code = languages[idx].second
                        if (code != current) switchDebugLanguage(code)
                    }
                }
                true
            }
            else -> false
        }
    }

    content.addView(container, params)
}

/** Maps a touch x (in [container] coords) to the index of the segment under it, or -1. */
private fun segmentIndexAt(container: LinearLayout, x: Float): Int {
    for (i in 0 until container.childCount) {
        val child = container.getChildAt(i)
        if (x >= child.left && x <= child.right) return i
    }
    return -1
}

private fun BaseActivity.switchDebugLanguage(code: String) {
    putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_LANGUAGE_CODE, code)
    MaidMatchApp.LANGUAGE_CODE = code
    recreate()
}

