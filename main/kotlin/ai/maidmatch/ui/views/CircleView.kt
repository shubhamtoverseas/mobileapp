package ai.maidmatch.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

class CircleView : View {
    private var paint: Paint? = null

    constructor(context: Context?) : super(context) {
        init()
    }

    constructor(context: Context?, attrs: AttributeSet?) : super(context, attrs) {
        init()
    }

    private fun init() {
        paint = Paint()
        paint!!.isAntiAlias = true
    }


    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width
        val h = height

        val pl = getPaddingLeft()
        val pr = getPaddingRight()
        val pt = paddingTop
        val pb = paddingBottom

        val usableWidth = w - (pl + pr)
        val usableHeight = h - (pt + pb)

        val radius: Double = min(usableWidth.toDouble(), usableHeight.toDouble()) / 2
        val cx = pl + (usableWidth / 2)
        val cy = pt + (usableHeight / 2)

        paint!!.setColor(DEFAULT_CIRCLE_COLOR)
        canvas.drawCircle(cx.toFloat(), cy.toFloat(), radius.toFloat(), paint!!)
    }

    companion object {
        private const val DEFAULT_CIRCLE_COLOR = Color.RED
    }
}