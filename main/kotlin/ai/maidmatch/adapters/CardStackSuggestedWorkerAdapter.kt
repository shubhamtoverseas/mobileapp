package ai.maidmatch.adapters

import ai.maidmatch.BR
import ai.maidmatch.R
import ai.maidmatch.databinding.ItemSuggestedWorkerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.DataChild
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.databinding.ViewDataBinding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.TransitionManager

class CardStackSuggestedWorkerAdapter(
    private var list: ArrayList<DataChild> = arrayListOf(),
    private val onItemClickListener: OnItemClickListener<BaseModel>?,
    var extraData: MyExtraData? = null
) : RecyclerView.Adapter<CardStackSuggestedWorkerAdapter.ViewHolder>() {
    private lateinit var childCareItemList: ArrayList<RolesResponse>
    private lateinit var childAgeItemList: ArrayList<RolesResponse>
    private lateinit var elderlyCareItemList: ArrayList<RolesResponse>
    private lateinit var houseHoldChoresItemList: ArrayList<RolesResponse>
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding: ViewDataBinding =
            DataBindingUtil.inflate(
                LayoutInflater.from(parent.context),
                R.layout.item_suggested_worker,
                 parent,
                false
            )
        return ViewHolder(binding)
    }
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.binding.apply {
            setVariable(BR.item, item)
            setVariable(BR.extraData, extraData)
            setVariable(BR.itemClickListener, onItemClickListener)
        }
        if (holder.binding is ItemSuggestedWorkerBinding)
            setupWorkerData(holder.binding as ItemSuggestedWorkerBinding, item)
        holder.itemView.setOnClickListener { }
    }

    private fun setupWorkerData(binding: ItemSuggestedWorkerBinding, item: DataChild) {
        with(item.workerItem) {
            childAgeItemList = ArrayList(this!!.childAge ?: emptyList())
            childCareItemList = ArrayList(childCare ?: emptyList())
            elderlyCareItemList = ArrayList(elderlyCare ?: emptyList())
            houseHoldChoresItemList = ArrayList(houseHoldChores ?: emptyList())
        }
        // Setup all recycler views in one go
        listOf(
            Pair(binding.rvChildAge, childAgeItemList),
            Pair(binding.rvChildCare, childCareItemList),
            Pair(binding.rvElderlyCare, elderlyCareItemList),
            Pair(binding.rvHouseholdCare, houseHoldChoresItemList)
        ).forEach { (rv, list) ->
            rv.apply {
                visibility = if (list.isNotEmpty()) View.GONE else View.VISIBLE
                itemAnimator = null
                layoutManager = LinearLayoutManager(context)
                adapter = RecyclerViewAdapter(list, null, R.layout.item_expanded_list)
            }
        }
        // Setup visibility and click listeners
        binding.apply {
            expandedProfileDash.visibility =  if (houseHoldChoresItemList.isNotEmpty()) View.VISIBLE else View.GONE
            expandedProfileText.visibility =  if (houseHoldChoresItemList.isNotEmpty()) View.VISIBLE else View.GONE
            txtBabyAge.visibility = if (childAgeItemList.isNotEmpty()) View.VISIBLE else View.GONE
            txtElderlyCare.visibility = if (elderlyCareItemList.isNotEmpty()) View.VISIBLE else View.GONE
            elderlyDash.visibility = txtElderlyCare.visibility
            txtHouseHoldChores.visibility = if (houseHoldChoresItemList.isNotEmpty()) View.VISIBLE else View.GONE
            if (childCareItemList.isNotEmpty()) {
                expandedProfileText.visibility = View.VISIBLE
                expandedProfileDiv.visibility = View.VISIBLE
                txtBabyAge.visibility = View.VISIBLE
            } else txtBabyAge.visibility = View.GONE

            txtBabyAge.setOnClickListener {
                toggleVisibility(txtBabyAge, rvChildAge, rvChildCare, hasCaredBabyCareTxt, expChildCareTxt)
            }
            txtElderlyCare.setOnClickListener {
                toggleVisibility(txtElderlyCare, rvElderlyCare, ageTxtElderly, hasCaredElderly, expTxtElderly)
            }
            txtHouseHoldChores.setOnClickListener {
                toggleVisibility(txtHouseHoldChores, rvHouseholdCare, expHouseHoldChores)
            }
//            imvBg.background = ContextCompat.getDrawable(
//                imvBg.context, when (item.workerItem?.background_color_code) {
//                    1 -> R.drawable.ic_bg_pattern_one
//                    2 -> R.drawable.ic_bg_pattern_two
//                    3 -> R.drawable.ic_bg_pattern_three
//                    4 -> R.drawable.ic_bg_pattern_four
//                    else -> R.drawable.ic_bg_pattern_one
//                }
//            )
        }
    }

    private fun toggleVisibility(view: TextView, recyclerView: RecyclerView, vararg extraViews: View) {
        TransitionManager.beginDelayedTransition(view.rootView as ViewGroup)
        val isVisible = recyclerView.isVisible
        val icon = ContextCompat.getDrawable(view.context, if (isVisible) R.drawable.ic_arrow_down else R.drawable.ic_arrow_cal_down)
        view.setCompoundDrawablesWithIntrinsicBounds(null, null, icon, null)
        recyclerView.visibility = if (isVisible) View.GONE else View.VISIBLE
        extraViews.forEach { it.visibility = recyclerView.visibility }
    }


    override fun getItemCount(): Int {
        return list.size
    }

    class ViewHolder(binding: ViewDataBinding) : RecyclerView.ViewHolder(binding.root) {
        var binding: ViewDataBinding
            internal set

        init {
            this.binding = binding
            this.binding.executePendingBindings()
        }
    }

}