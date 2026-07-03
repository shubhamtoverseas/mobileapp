package ai.maidmatch.ui.views

import ai.maidmatch.R
import ai.maidmatch.interfaces.PageIndicator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Paint.ANTI_ALIAS_FLAG
import android.graphics.Paint.Style
import android.os.Parcel
import android.os.Parcelable
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import androidx.core.content.ContextCompat
import androidx.core.content.withStyledAttributes
import androidx.viewpager.widget.ViewPager
import kotlin.math.abs

class CirclePageIndicator @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = R.attr.vpiCirclePageIndicatorStyle
) : View(context, attrs, defStyle), PageIndicator {

    private var spacing: Float = 0f
    private var mRadius: Float = 0f
    private val mPaintPageFill = Paint(ANTI_ALIAS_FLAG)
    private val mPaintStroke = Paint(ANTI_ALIAS_FLAG)
    private val mPaintFill = Paint(ANTI_ALIAS_FLAG)
    private var mViewPager: ViewPager? = null
    private var mListener: ViewPager.OnPageChangeListener? = null
    private var mCurrentPage: Int = 0
    private var mSnapPage: Int = 0
    private var mPageOffset: Float = 0f
    private var mScrollState: Int = 0
    private var mOrientation: Int = 0
    private var mCentered: Boolean = false
    private var mSnap: Boolean = false

    private var mTouchSlop: Int = 0
    private var mLastMotionX = -1f
    private var mActivePointerId = INVALID_POINTER
    private var mIsDragging: Boolean = false

    var fillColor: Int
        get() = mPaintFill.color
        set(value) {
            mPaintFill.color = value
            invalidate()
        }

    var orientation: Int
        get() = mOrientation
        set(value) {
            if (value != HORIZONTAL && value != VERTICAL) {
                throw IllegalArgumentException("Orientation must be either HORIZONTAL or VERTICAL.")
            }
            mOrientation = value
            requestLayout()
        }

    var strokeColor: Int
        get() = mPaintStroke.color
        set(value) {
            mPaintStroke.color = value
            invalidate()
        }

    var strokeWidth: Float
        get() = mPaintStroke.strokeWidth
        set(value) {
            mPaintStroke.strokeWidth = value
            invalidate()
        }

    var radius: Float
        get() = mRadius
        set(value) {
            mRadius = value
            invalidate()
        }

    init {
        val res = resources
        val defaultPageColor = ContextCompat.getColor(context, R.color.default_circle_indicator_page_color)
        val defaultFillColor = ContextCompat.getColor(context, R.color.default_circle_indicator_fill_color)
        val defaultOrientation = context.resources.getInteger(R.integer.default_circle_indicator_orientation)
        val defaultStrokeColor = ContextCompat.getColor(context, R.color.default_circle_indicator_stroke_color)

        val defaultStrokeWidth = res.getDimension(R.dimen.default_circle_indicator_stroke_width)
        val defaultRadius = res.getDimension(R.dimen.default_circle_indicator_radius)
        val defaultCentered = res.getBoolean(R.bool.default_circle_indicator_centered)
        val defaultSnap = res.getBoolean(R.bool.default_circle_indicator_snap)

        context.withStyledAttributes(attrs, R.styleable.CirclePageIndicator, defStyle, 0) {
            spacing = getDimension(R.styleable.CirclePageIndicator_spacing, radius * 2)
            mCentered = getBoolean(R.styleable.CirclePageIndicator_centered, defaultCentered)
            mOrientation = getInt(R.styleable.CirclePageIndicator_android_orientation, defaultOrientation)
            mPaintPageFill.style = Style.FILL
            mPaintPageFill.color = getColor(R.styleable.CirclePageIndicator_pageColor, defaultPageColor)
            mPaintStroke.style = Style.STROKE
            mPaintStroke.color = getColor(R.styleable.CirclePageIndicator_strokeColor, defaultStrokeColor)
            mPaintStroke.strokeWidth = getDimension(R.styleable.CirclePageIndicator_strokeWidth, defaultStrokeWidth)
            mPaintFill.style = Style.FILL
            mPaintFill.color = getColor(R.styleable.CirclePageIndicator_fillColor, defaultFillColor)
            mRadius = getDimension(R.styleable.CirclePageIndicator_radius, defaultRadius)
            mSnap = getBoolean(R.styleable.CirclePageIndicator_snap, defaultSnap)

            val bgDrawable = getDrawable(R.styleable.CirclePageIndicator_android_background)
            if (bgDrawable != null) {
                background = bgDrawable
            }
        }

        val configuration = ViewConfiguration.get(context)
        mTouchSlop = configuration.scaledPagingTouchSlop
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val viewPager = mViewPager ?: return
        val count = viewPager.adapter?.count ?: 0
        if (count == 0) return
        if (mCurrentPage >= count) {
            setCurrentItem(count - 1)
            return
        }

        val longSize: Int
        val longPaddingBefore: Int
        val longPaddingAfter: Int
        val shortPaddingBefore: Int

        if (mOrientation == HORIZONTAL) {
            longSize = width
            longPaddingBefore = paddingLeft
            longPaddingAfter = paddingRight
            shortPaddingBefore = paddingTop
        } else {
            longSize = height
            longPaddingBefore = paddingTop
            longPaddingAfter = paddingBottom
            shortPaddingBefore = paddingLeft
        }

        val threeRadius = mRadius * 3
        val shortOffset = shortPaddingBefore + mRadius
        var longOffset = longPaddingBefore + mRadius
        if (mCentered) {
            longOffset += (longSize - longPaddingBefore - longPaddingAfter) / 2f - count * threeRadius / 2f
        }

        var dX: Float
        var dY: Float

        var pageFillRadius = mRadius
        if (mPaintStroke.strokeWidth > 0) {
            pageFillRadius -= mPaintStroke.strokeWidth / 2f
        }

        for (i in 0 until count) {
            val drawLong = longOffset + i * threeRadius
            if (mOrientation == HORIZONTAL) {
                dX = drawLong
                dY = shortOffset
            } else {
                dX = shortOffset
                dY = drawLong
            }

            if (mPaintPageFill.alpha > 0) {
                canvas.drawCircle(dX, dY, pageFillRadius, mPaintPageFill)
            }
            if (pageFillRadius != mRadius) {
                canvas.drawCircle(dX, dY, mRadius, mPaintStroke)
            }
        }

        val cx = if (mSnap) mSnapPage * threeRadius else mCurrentPage * threeRadius + mPageOffset * threeRadius

        if (mOrientation == HORIZONTAL) {
            dX = longOffset + cx
            dY = shortOffset
        } else {
            dX = shortOffset
            dY = longOffset + cx
        }
        canvas.drawCircle(dX, dY, mRadius, mPaintFill)
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (super.onTouchEvent(ev)) return true
        val viewPager = mViewPager ?: return false
        val count = viewPager.adapter?.count ?: return false
        if (count == 0) return false

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                mActivePointerId = ev.getPointerId(0)
                mLastMotionX = ev.x
            }

            MotionEvent.ACTION_MOVE -> {
                val pointerIndex = ev.findPointerIndex(mActivePointerId)
                if (pointerIndex == -1) return false
                val x = ev.getX(pointerIndex)
                val deltaX = x - mLastMotionX

                if (!mIsDragging && abs(deltaX) > mTouchSlop) {
                    mIsDragging = true
                }

                if (mIsDragging) {
                    mLastMotionX = x
                    if (viewPager.isFakeDragging || viewPager.beginFakeDrag()) {
                        viewPager.fakeDragBy(deltaX)
                    }
                }
            }

            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> {
                if (!mIsDragging) {
                    val width = width.toFloat()
                    val halfWidth = width / 2f
                    val sixthWidth = width / 6f

                    if (mCurrentPage > 0 && ev.x < halfWidth - sixthWidth) {
                        if (ev.action != MotionEvent.ACTION_CANCEL) {
                            viewPager.currentItem = mCurrentPage - 1
                        }
                        return true
                    } else if (mCurrentPage < count - 1 && ev.x > halfWidth + sixthWidth) {
                        if (ev.action != MotionEvent.ACTION_CANCEL) {
                            viewPager.currentItem = mCurrentPage + 1
                        }
                        return true
                    }
                }
                mIsDragging = false
                mActivePointerId = INVALID_POINTER
                if (viewPager.isFakeDragging) viewPager.endFakeDrag()
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                val index = ev.actionIndex
                mLastMotionX = ev.getX(index)
                mActivePointerId = ev.getPointerId(index)
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val pointerIndex = ev.actionIndex
                val pointerId = ev.getPointerId(pointerIndex)
                if (pointerId == mActivePointerId) {
                    val newPointerIndex = if (pointerIndex == 0) 1 else 0
                    mActivePointerId = ev.getPointerId(newPointerIndex)
                    mLastMotionX = ev.getX(newPointerIndex)
                }
            }
        }
        return true
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (mOrientation == HORIZONTAL) {
            val height = (paddingTop + paddingBottom + mRadius * 2).toInt()
            val width = resolveSizeAndState(
                (paddingLeft + paddingRight + mRadius * 2 * (mViewPager?.adapter?.count ?: 0) + spacing * ((mViewPager?.adapter?.count
                    ?: 0) - 1)).toInt(),
                widthMeasureSpec, 0
            )
            setMeasuredDimension(width, height)
        } else {
            val width = (paddingLeft + paddingRight + mRadius * 2).toInt()
            val height = resolveSizeAndState(
                (paddingTop + paddingBottom + mRadius * 2 * (mViewPager?.adapter?.count ?: 0) + spacing * ((mViewPager?.adapter?.count
                    ?: 0) - 1)).toInt(),
                heightMeasureSpec, 0
            )
            setMeasuredDimension(width, height)
        }
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is SavedState) {
            super.onRestoreInstanceState(state)
            return
        }

        super.onRestoreInstanceState(state.superState)
        mCurrentPage = state.currentPage
        requestLayout()
    }

    override fun onSaveInstanceState(): Parcelable {
        val superState = super.onSaveInstanceState()
        val ss = SavedState(superState)
        ss.currentPage = mCurrentPage
        return ss
    }

    override fun setViewPager(viewPager: ViewPager?) {
        if (mViewPager === viewPager) {
            return
        }
        mViewPager?.removeOnPageChangeListener(mInternalPageChangeListener)
        mViewPager = viewPager
        mViewPager?.addOnPageChangeListener(mInternalPageChangeListener)
        invalidate()
    }

    override fun setViewPager(
        view: ViewPager?,
        initialPosition: Int
    ) {
        TODO("Not yet implemented")
    }

    override fun setCurrentItem(item: Int) {
        mViewPager?.currentItem = item
        mCurrentPage = item
        invalidate()
    }

    override fun setOnPageChangeListener(listener: ViewPager.OnPageChangeListener?) {
        mListener = listener
    }

    override fun notifyDataSetChanged() {
        invalidate()
    }

    private val mInternalPageChangeListener = object : ViewPager.OnPageChangeListener {
        override fun onPageScrollStateChanged(state: Int) {
            mScrollState = state
            mListener?.onPageScrollStateChanged(state)
        }

        override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
            mCurrentPage = position
            mPageOffset = positionOffset
            invalidate()
            mListener?.onPageScrolled(position, positionOffset, positionOffsetPixels)
        }

        override fun onPageSelected(position: Int) {
            if (mSnap || mScrollState == ViewPager.SCROLL_STATE_IDLE) {
                mCurrentPage = position
                mSnapPage = position
                invalidate()
            }
            mListener?.onPageSelected(position)
        }
    }

    override fun onPageScrolled(
        position: Int,
        positionOffset: Float,
        positionOffsetPixels: Int
    ) {
        TODO("Not yet implemented")
    }

    override fun onPageSelected(position: Int) {
        TODO("Not yet implemented")
    }

    override fun onPageScrollStateChanged(state: Int) {
        TODO("Not yet implemented")
    }

    private class SavedState : BaseSavedState {
        var currentPage = 0

        constructor(superState: Parcelable?) : super(superState)

        override fun writeToParcel(out: Parcel, flags: Int) {
            super.writeToParcel(out, flags)
            out.writeInt(currentPage)
        }
    }

    companion object {
        private const val INVALID_POINTER = -1
    }
}
