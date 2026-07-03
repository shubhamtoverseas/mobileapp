package ai.maidmatch.adapters

import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.interfaces.OnItemClickListenerWithTag
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.MyExtraData
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.databinding.ViewDataBinding
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView

/**
 * Generic Paging 3 adapter (AN-19) for any data-bound list row. Inflates [layout] and binds it via
 * [RecyclerViewAdapter.bind] — the exact same binding the non-paged [RecyclerViewAdapter] uses — so
 * rows render identically whether they come from a plain list or a `PagingData`. This means each
 * remaining list migration needs only a `PagingSource` + a ViewModel `Flow<PagingData>` (no new
 * adapter). Diffing uses the model's [BaseModel.areItemsTheSame] / [BaseModel.areContentsTheSame].
 *
 * NOTE: PagingDataAdapter forbids setHasStableIds (it manages keys itself) — do not call it.
 */
class PagingRecyclerAdapter<T : BaseModel>(
    private val layout: Int,
    private val onItemClickListener: OnItemClickListener<*>?,
    private val extraData: MyExtraData? = null,
    private val tag: Int? = null,
    private val onItemClickListenerWithTag: OnItemClickListenerWithTag<*>? = null,
) : PagingDataAdapter<T, PagingRecyclerAdapter.VH>(diffCallback<T>()) {

    class VH(val binding: ViewDataBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = DataBindingUtil.inflate<ViewDataBinding>(
            LayoutInflater.from(parent.context), layout, parent, false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position) ?: return
        RecyclerViewAdapter.bind(
            holder.binding,
            item,
            position,
            onItemClickListener,
            onItemClickListenerWithTag,
            tag,
            extraData,
        )
        holder.binding.executePendingBindings()
    }

    companion object {
        private fun <T : BaseModel> diffCallback(): DiffUtil.ItemCallback<T> =
            object : DiffUtil.ItemCallback<T>() {
                override fun areItemsTheSame(oldItem: T, newItem: T) = oldItem.areItemsTheSame(newItem)
                override fun areContentsTheSame(oldItem: T, newItem: T) = oldItem.areContentsTheSame(newItem)
            }
    }
}
