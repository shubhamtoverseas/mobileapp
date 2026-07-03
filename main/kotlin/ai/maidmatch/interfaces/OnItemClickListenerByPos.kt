package ai.maidmatch.interfaces

import android.view.View

interface OnItemClickListenerByPos<T> {
    fun onItemClickByPos(view: View, `object`: T, pos:Int)
}