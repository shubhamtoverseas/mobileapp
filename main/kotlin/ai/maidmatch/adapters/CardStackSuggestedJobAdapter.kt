package ai.maidmatch.adapters

import ai.maidmatch.R
import ai.maidmatch.databinding.ItemSuggestedJobsBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.RolesResponse
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent

class CardStackSuggestedJobAdapter(
    private var list: List<FindJobResponseItem> = emptyList(),
    private val onItemClickListener: OnItemClickListener<BaseModel>?)
    : RecyclerView.Adapter<CardStackSuggestedJobAdapter.ViewHolder>() {
    private var dutiesList: ArrayList<RolesResponse> = ArrayList()
    private var responsibilityList: ArrayList<RolesResponse> = ArrayList()
    lateinit var adapter: RecyclerViewAdapter<RolesResponse>
    private lateinit var adapter1: RecyclerViewAdapter<RolesResponse>

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSuggestedJobsBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.binding.item = item
        holder.binding.itemClickListener = onItemClickListener
        setUpRecyclerView(holder, position)
        holder.itemView.setOnClickListener { }
    }

    override fun getItemCount(): Int {
        return list.size
    }

    private fun setUpRecyclerView(holder: ViewHolder, pos: Int) {
        val item = list[pos]
        dutiesList = item.skill ?: ArrayList()
        adapter = RecyclerViewAdapter(dutiesList, null, R.layout.item_suggested_duties)
        
        holder.binding.recyclerViewMainDuties.apply {
            adapter = this@CardStackSuggestedJobAdapter.adapter
            layoutManager = FlexboxLayoutManager(context).apply {
                flexWrap = FlexWrap.WRAP
                flexDirection = FlexDirection.ROW
                justifyContent = JustifyContent.FLEX_START
                alignItems = AlignItems.FLEX_START
            }
        }

        responsibilityList = item.responsibilities ?: ArrayList()
        adapter1 = RecyclerViewAdapter(responsibilityList, null, R.layout.item_duty)
        
        holder.binding.recyclerViewOtherRes.apply {
            adapter = this@CardStackSuggestedJobAdapter.adapter1
            layoutManager = FlexboxLayoutManager(context).apply {
                flexWrap = FlexWrap.WRAP
                flexDirection = FlexDirection.ROW
                justifyContent = JustifyContent.FLEX_START
                alignItems = AlignItems.FLEX_START
            }
        }
    }

    class ViewHolder(val binding: ItemSuggestedJobsBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.executePendingBindings()
        }
    }
}
