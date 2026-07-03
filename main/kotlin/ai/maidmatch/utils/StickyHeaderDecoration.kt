package ai.maidmatch.utils

import ai.maidmatch.adapters.ChatsAdapter
import android.graphics.Canvas
import android.view.View
import androidx.core.graphics.withTranslation
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class StickyHeaderDecoration(private val adapter: ChatsAdapter) : RecyclerView.ItemDecoration() {

    private var headerViewHolder: RecyclerView.ViewHolder? = null
    private var boundHeaderPos = -1   // DO NOT SHADOW

    override fun onDrawOver(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {

        val lm = parent.layoutManager as? LinearLayoutManager ?: return
        val firstVisible = lm.findFirstVisibleItemPosition()
        if (firstVisible == RecyclerView.NO_POSITION) return

        // ⭐ WhatsApp behaviour — current section header
        val headerPos = when (adapter.getItemViewType(firstVisible)) {
            ChatsAdapter.ViewTypes.DATE_HEADER -> firstVisible
            else -> findPreviousDateHeaderPosition(firstVisible)
        }
        if (headerPos == -1) return

        val headerVH = getHeaderViewHolder(parent, headerPos)
        val header = headerVH.itemView

        // hide only when real header fully replaces sticky
        val realHeaderView = lm.findViewByPosition(headerPos)
        if (realHeaderView != null && realHeaderView.top >= 0) return
// WhatsApp behaviour — instant replace (no push)
        val nextHeaderPos = findNextDateHeaderPosition(headerPos)
        if (nextHeaderPos != -1) {
            val nextHeaderView = lm.findViewByPosition(nextHeaderPos)

            if (nextHeaderView != null && nextHeaderView.top <= header.height) {
                // next section reached → do not draw old header
                return
            }
        }
        c.withTranslation(((parent.width - header.width) / 2f), 0f) {
            header.draw(this)
        }
    }
    private fun getHeaderViewHolder(parent: RecyclerView, headerPosition: Int): RecyclerView.ViewHolder {

        if (headerViewHolder == null) {
            headerViewHolder = adapter.onCreateViewHolder(parent, ChatsAdapter.ViewTypes.DATE_HEADER)
        }

        // Rebind ONLY when position changed
        if (boundHeaderPos != headerPosition) {
            adapter.onBindViewHolder(headerViewHolder!!, headerPosition)

            // VERY IMPORTANT → remeasure after new text
            fixLayoutSize(parent, headerViewHolder!!.itemView)

            boundHeaderPos = headerPosition
        }

        return headerViewHolder!!
    }

    // ---------- HELPERS ----------
    private fun findPreviousDateHeaderPosition(itemPosition: Int): Int {
        for (pos in itemPosition downTo 0) {
            if (adapter.getItemViewType(pos) == ChatsAdapter.ViewTypes.DATE_HEADER) return pos
        }
        return -1
    }

    private fun findNextDateHeaderPosition(fromPos: Int): Int {
        for (i in fromPos + 1 until adapter.itemCount) {
            if (adapter.getItemViewType(i) == ChatsAdapter.ViewTypes.DATE_HEADER) return i
        }
        return -1
    }

    // ---------- CORRECT MEASURE ----------
    private fun fixLayoutSize(parent: RecyclerView, view: View) {
        val widthSpec = View.MeasureSpec.makeMeasureSpec(parent.width, View.MeasureSpec.AT_MOST)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(parent.height, View.MeasureSpec.UNSPECIFIED)
        view.measure(widthSpec, heightSpec)
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
    }
}



