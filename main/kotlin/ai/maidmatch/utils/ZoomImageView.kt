package ai.maidmatch.utils

import android.content.Context
import android.graphics.Matrix
import android.graphics.PointF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.appcompat.widget.AppCompatImageView

class ZoomImageView(context: Context, attrs: AttributeSet?) : AppCompatImageView(context, attrs) {

    private val matrix = Matrix()

    private val scaleGestureDetector: ScaleGestureDetector
    private val gestureDetector: GestureDetector

    private var lastTouch = PointF()
    private var scaleFactor = 1f

    init {
        scaleType = ScaleType.MATRIX

        scaleGestureDetector = ScaleGestureDetector(context, ScaleListener())
        gestureDetector = GestureDetector(context, GestureListener())
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleGestureDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        if (event.pointerCount == 1) {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    lastTouch.set(event.x, event.y)
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - lastTouch.x
                    val dy = event.y - lastTouch.y
                    matrix.postTranslate(dx, dy)
                    lastTouch.set(event.x, event.y)
                }
            }
        }

        imageMatrix = matrix
        return true
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            scaleFactor *= detector.scaleFactor
            scaleFactor = scaleFactor.coerceIn(1f, 5f) // Restrict zoom levels

            val focusX = detector.focusX
            val focusY = detector.focusY

            matrix.postScale(detector.scaleFactor, detector.scaleFactor, focusX, focusY)
            imageMatrix = matrix
            return true
        }
    }
    private inner class GestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean { // Correct method signature
            // Reset zoom on double-tap
            matrix.reset()
            scaleFactor = 1f
            imageMatrix = matrix
            return true
        }
    }

}
