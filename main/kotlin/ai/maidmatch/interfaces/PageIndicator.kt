package ai.maidmatch.interfaces

import androidx.viewpager.widget.ViewPager

/**
 * A PageIndicator is responsible to show an visual indicator on the total views
 * number and the current visible view.
 */
interface PageIndicator : ViewPager.OnPageChangeListener {
    /**
     * Bind the indicator to a ViewPager.
     */
    fun setViewPager(viewPager: ViewPager?)

    fun setViewPager(view: ViewPager?, initialPosition: Int)

    /**
     * Set the current page of both the ViewPager and indicator.
     *
     * This **must** be used if you need to set the page before the views are
     * drawn on screen (e.g., default start page).
     */
    fun setCurrentItem(item: Int)

    /**
     * Set a page change listener which will receive forwarded events.
     */
    fun setOnPageChangeListener(listener: ViewPager.OnPageChangeListener?)

    /**
     * Notify the indicator that the fragment listMenu has changed.
     */
    fun notifyDataSetChanged()
}
