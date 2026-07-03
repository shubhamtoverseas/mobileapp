package ai.maidmatch.adapters

import ai.maidmatch.BR
import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.binding.DataBindingAdapter
import ai.maidmatch.databinding.ItemActiveJobsBinding
import ai.maidmatch.databinding.ItemApplicantsBinding
import ai.maidmatch.databinding.ItemChipBinding
import ai.maidmatch.databinding.ItemDialogAgeListCardBinding
import ai.maidmatch.databinding.ItemDialogContractListCardBinding
import ai.maidmatch.databinding.ItemDialogListCardBinding
import ai.maidmatch.databinding.ItemFilterDutiesBinding
import ai.maidmatch.databinding.ItemFilterLocationBinding
import ai.maidmatch.databinding.ItemFindJobsBinding
import ai.maidmatch.databinding.ItemInterviewEmployerBinding
import ai.maidmatch.databinding.ItemLikesToBinding
import ai.maidmatch.databinding.ItemMoreSkillsBinding
import ai.maidmatch.databinding.ItemMyJobOffersBinding
import ai.maidmatch.databinding.ItemMyJobsBinding
import ai.maidmatch.databinding.ItemNationalityBinding
import ai.maidmatch.databinding.ItemOfficeLocationsBinding
import ai.maidmatch.databinding.ItemRolesBinding
import ai.maidmatch.databinding.ItemSearchBinding
import ai.maidmatch.databinding.ItemSelectInterviewTimeBinding
import ai.maidmatch.databinding.ItemSkillsBinding
import ai.maidmatch.databinding.ItemSkillsEmployerBinding
import ai.maidmatch.databinding.ItemUpcomingInterviewsEmployerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.interfaces.OnItemClickListenerWithTag
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.InterviewItem
import ai.maidmatch.models.InterviewRequestResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.WorkerItems
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.text.HtmlCompat
import androidx.databinding.DataBindingUtil
import androidx.databinding.ViewDataBinding
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import com.google.android.material.card.MaterialCardView


class RecyclerViewAdapter<T : BaseModel>(
    var list: List<T>,
    private val onItemClickListener: OnItemClickListener<T>?,
    var layout: Int) : RecyclerView.Adapter<RecyclerViewAdapter.MyViewHolder>() {
    init {
        setHasStableIds(true)
    }
    private var onItemClickListenerWithTag: OnItemClickListenerWithTag<T>? = null

    var tag: Int? = null

    private var emptyTextView: TextView? = null
    private var emptyViewText = R.string.no_data_found
    var extraData: MyExtraData? = null
    fun setItemClickListenerWithTag(
        onItemClickListenerWithTag: OnItemClickListenerWithTag<T>,
        tag: Int
    ) {
        this.onItemClickListenerWithTag = onItemClickListenerWithTag
        this.tag = tag
    }

    override fun onBindViewHolder(holder: MyViewHolder, position: Int) {
        bindItem(
            holder.binding,
            getItem(position),
            position,
            onItemClickListener,
            onItemClickListenerWithTag,
            tag,
            extraData,
        )
    }

    override fun getItemCount(): Int {
        if (emptyTextView != null) {
            if (list.isEmpty()) {
                emptyTextView!!.visibility = View.VISIBLE
                emptyTextView!!.setText(emptyViewText)
            } else {
                emptyTextView!!.visibility = View.INVISIBLE
            }
        }

        return list.size
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyViewHolder {
        val binding: ViewDataBinding =
            DataBindingUtil.inflate(
                LayoutInflater.from(parent.context),
                viewType,
                parent,
                false
            )
        return MyViewHolder(binding)
    }

    class MyViewHolder(binding: ViewDataBinding) : RecyclerView.ViewHolder(binding.root) {

        var binding: ViewDataBinding
            internal set

        init {
            this.binding = binding
            this.binding.executePendingBindings()
        }
    }

    private fun getItem(position: Int): BaseModel {
        return list[position]
    }

    override fun getItemId(position: Int): Long {
        return position.toLong()
    }

    override fun getItemViewType(position: Int): Int {
        return layout
    }

    fun resetListSelection() {
        Utils.resetListSelection(list)
    }

    /**
     * Replaces the data using a [DiffUtil] diff, so only changed rows rebind (animated, scroll
     * position preserved) instead of `notifyDataSetChanged()` rebinding the whole list.
     *
     * IMPORTANT: pass a NEW list instance (e.g. `ArrayList(serverData)`). Diffing compares the
     * current items against [newList]; if callers mutate the existing backing list in place, the
     * "old" and "new" items are the same objects and no change is detected. Item identity / content
     * come from [BaseModel.areItemsTheSame] / [BaseModel.areContentsTheSame] — override those on the
     * item model to get the diff benefit (the default falls back to full-refresh behaviour).
     */
    fun submitList(newList: List<T>) {
        val old = list
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = old.size
            override fun getNewListSize() = newList.size
            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                old[oldItemPosition].areItemsTheSame(newList[newItemPosition])
            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                old[oldItemPosition].areContentsTheSame(newList[newItemPosition])
        })
        list = newList
        diff.dispatchUpdatesTo(this)
        emptyTextView?.let { it.visibility = if (newList.isEmpty()) View.VISIBLE else View.INVISIBLE }
    }

    companion object {

        /**
         * Shared row binding used by both [RecyclerViewAdapter] and the Paging 3
         * [PagingRecyclerAdapter] (AN-19), so a list row renders identically whether it comes from a
         * plain list or a `PagingData`. Moved here verbatim from the old `onBindViewHolder` body —
         * the only change is sourcing [item]/[position] and the listeners/[tag]/[extraData] from
         * parameters instead of adapter fields.
         */
        fun bind(
            binding: ViewDataBinding,
            item: BaseModel,
            position: Int,
            onItemClickListener: OnItemClickListener<*>?,
            onItemClickListenerWithTag: OnItemClickListenerWithTag<*>?,
            tag: Int?,
            extraData: MyExtraData?,
        ) {
            // 👇 Apply localized font to the entire item view
            FontManager.applyLocalizedFont(binding.root, binding.root.context)

            if (binding is ItemRolesBinding && item is RolesResponse) {
                val roleBinding = binding
                val context = roleBinding.ivHelper.context
                val (selectedDrawable, unselectedDrawable) = when (item.id) {
                    4 -> R.drawable.ic_helper_select to R.drawable.ic_helper_unselect
                    3 -> R.drawable.ic_employe_select to R.drawable.ic_employe_unselect
                    else -> null to null
                }

                selectedDrawable?.let {
                    val drawableRes = if (item.isSelect) it else unselectedDrawable!!
                    roleBinding.ivHelper.background = ContextCompat.getDrawable(context, drawableRes)

                    val fontRes = if (item.isSelect) R.font.cooper_medium else R.font.cooper_light
                    roleBinding.txtHelper.typeface = ResourcesCompat.getFont(context, fontRes)

                    roleBinding.card1.strokeColor = ContextCompat.getColor(
                        context,
                        if (item.isSelect) R.color._009AFA else R.color.border_color
                    )
                }

                setStrokeForCardView(item.isSelect, roleBinding.card1)
            }
            else if (binding is ItemDialogListCardBinding && item is RolesResponse) {
                binding.txtFindEmp.text = HtmlCompat.fromHtml(
                    item.name,
                    HtmlCompat.FROM_HTML_MODE_LEGACY
                )
                val dialogBinding = binding
                val context = dialogBinding.containerMain.context
                val backgroundRes = if (item.isSelect) {
                    R.drawable.drawable_border_primary_white_bg
                } else {
                    R.drawable.drawable_edittext_white_round
                }
                dialogBinding.containerMain.background = ContextCompat.getDrawable(context, backgroundRes)
            }

            if (binding is ItemFindJobsBinding) {
                val jobItem = item as? FindJobResponseItem ?: return
                val dutiesList = HashSet<RolesResponse>()
                if (!jobItem.skill.isNullOrEmpty()) {
                    for (duties in jobItem.skill) {
                        dutiesList.add(duties)
                    }
                }
                val adapter = RecyclerViewAdapter(dutiesList.toList(), null, R.layout.item_find_job_duties)
                binding.recyclerViewDuties.adapter = adapter
                val layoutManager1 = FlexboxLayoutManager(MaidMatchApp.getInstance())
                layoutManager1.flexWrap = FlexWrap.WRAP
                layoutManager1.flexDirection = FlexDirection.ROW
                layoutManager1.justifyContent = JustifyContent.FLEX_START
                layoutManager1.alignItems = AlignItems.FLEX_START
                binding.recyclerViewDuties.layoutManager = layoutManager1
            }

            if (binding is ItemMyJobsBinding) {
                val jobItem = item as? FindJobResponseItem ?: return
                val dutiesList = HashSet<RolesResponse>()
                if (!jobItem.skill.isNullOrEmpty()) {
                    for (duties in jobItem.skill) {
                        dutiesList.add(duties)
                    }
                }
                val adapter = RecyclerViewAdapter(dutiesList.toList(), null, R.layout.item_find_job_duties)
                binding.recyclerViewDuties.adapter = adapter
                val layoutManager1 = FlexboxLayoutManager(MaidMatchApp.getInstance())
                layoutManager1.flexWrap = FlexWrap.WRAP
                layoutManager1.flexDirection = FlexDirection.ROW
                layoutManager1.justifyContent = JustifyContent.FLEX_START
                layoutManager1.alignItems = AlignItems.FLEX_START
                binding.recyclerViewDuties.layoutManager = layoutManager1
            }

            if (binding is ItemSkillsBinding) {
                val roleItem = item as? RolesResponse
                val context = binding.cardView.context
                roleItem?.let { roleItm ->
                    val url = roleItm.color_image ?: ""

                    DataBindingAdapter.loadImageWithProgress(
                        binding.imvImage,
                        url
                    )

                    val strokeRes = if (roleItm.isSelect || roleItm.selectedId2 == 5) {
                        R.dimen.card_stroke_selected
                    } else {
                        R.dimen.card_stroke_unselected
                    }

                    binding.cardView.strokeWidth = context.resources.getDimension(strokeRes).toInt()

                    val matrix = ColorMatrix()
                    if (roleItm.itemsSelected == true) {
                        matrix.setSaturation(0f)
                        binding.imvImage.alpha = 0.5f
                    } else {
                        matrix.setSaturation(1f)
                        binding.imvImage.alpha = 1f
                    }
                    binding.imvImage.colorFilter = ColorMatrixColorFilter(matrix)
                }
            }
            if (binding is ItemFilterDutiesBinding) {
                val roleItem = item as? RolesResponse
                binding.bindRoleImage(roleItem)
            }
            if (binding is ItemSkillsEmployerBinding) {
                val roleItem = item as? RolesResponse
                binding.bindRoleImage(roleItem)
            }
            if (binding is ItemApplicantsBinding) {
                val applicantItem = item as? ApplicantsItem
                binding.bindApplicantImage(applicantItem)
            }
            if (binding is ItemInterviewEmployerBinding) {
                val interviewItem = item as? InterviewRequestResponse
                binding.bindInterviewImage(interviewItem)
            }

            if (binding is ItemUpcomingInterviewsEmployerBinding) {
                val upcomingItem = item as? InterviewItem
                binding.bindUpcomingInterviewImage(upcomingItem)
            }
            if (binding is ItemSearchBinding) {
                val searchItem = item as? WorkerItems
                binding.bindSearchItemImage(searchItem)
            }
            binding.setVariable(BR.item, item)
            binding.setVariable(BR.itemClickListener, onItemClickListener)
            binding.setVariable(BR.tag, tag)
            binding.setVariable(BR.itemClickListenerWithTag, onItemClickListenerWithTag)
            binding.setVariable(BR.extraData, extraData)

            if (binding is ItemMyJobOffersBinding || binding is ItemActiveJobsBinding) {
                binding.setVariable(BR.position, position + 1)
            }
            if (binding is ItemChipBinding) {
                if (!item.isAll) {
                    val paddingInDp = 12
                    val paddingInPixels =
                        (paddingInDp * binding.txtFilter.context.resources
                            .displayMetrics.density).toInt()
                    val paddingEndInDp = 15
                    val paddingEndInPixels =
                        (paddingEndInDp * binding.txtFilter.context.resources
                            .displayMetrics.density).toInt()
                    binding.txtFilter.setPadding(
                        paddingInPixels,
                        0,
                        paddingEndInPixels,
                        0
                    )
                } else {
                    var paddingInDp = 1
                    if (MaidMatchApp.LANGUAGE_CODE == Constants.TRADITIONAL_CHINESE_CODE || MaidMatchApp.LANGUAGE_CODE == Constants.SIMPLIFIED_CHINESE_API_CODE) {
                        paddingInDp = 13
                    }
                    val paddingInPixels =
                        (paddingInDp * binding.txtFilter.context.resources
                            .displayMetrics.density).toInt()
                    binding.txtFilter.setPadding(
                        paddingInPixels,
                        0,
                        paddingInPixels,
                        0
                    )
                }
            }
            if (binding is ItemDialogListCardBinding) {
                setStrokeForCardView(item.isSelect, binding.containerMain)
            }
            if (binding is ItemFilterDutiesBinding) {
                setStrokeForCardView(item.isSelect, binding.cardView)
            }
            if (binding is ItemMoreSkillsBinding) {
                setStrokeForCardView(item.isSelect, binding.cardView)
            }
            if (binding is ItemFilterLocationBinding) {
                setStrokeForCardView(item.isSelect, binding.containerMain1)
            }
            if (binding is ItemDialogContractListCardBinding) {
                setStrokeForCardView(item.isSelect, binding.containerMain)
            }
            if (binding is ItemNationalityBinding) {
                setStrokeForCardView(item.isSelect, binding.card1)
            }
            if (binding is ItemLikesToBinding) {
                setStrokeForCardView(item.isSelect, binding.card1)
            }
            if (binding is ItemDialogAgeListCardBinding) {
                setStrokeForCardView(item.isSelect, binding.containerMain2)
            }
            if (binding is ItemSelectInterviewTimeBinding) {
                setStrokeForCardView(item.isSelect, binding.card1)
            }
            if (binding is ItemOfficeLocationsBinding) {
                setStrokeForCardView(item.isSelect, binding.card1)
            }
            if (binding is ItemActiveJobsBinding) {
                setStrokeForCardView(item.isSelect, binding.cardView)
            }
            binding.root.alpha = 1.0f // Prevent fading issues

            // Reset any animations or transitions
            binding.root.translationX = 0f
            binding.root.translationY = 0f
        }

        private fun setStrokeForCardView(isSelected: Boolean, cardView: MaterialCardView) {
            if (isSelected) {
                cardView.strokeWidth = cardView.context.resources.getDimension(R.dimen.card_stroke_selected).toInt()
            } else {
                cardView.strokeWidth = cardView.context.resources.getDimension(R.dimen.card_stroke_unselected).toInt()
            }
        }

        private fun ItemFilterDutiesBinding.bindRoleImage(item: RolesResponse?) {
            item?.color_image?.let { url ->
                DataBindingAdapter.loadImageWithProgress(imvImage, url)
            }
        }

        private fun ItemSkillsEmployerBinding.bindRoleImage(item: RolesResponse?) {
            item?.color_image?.let { url ->
                DataBindingAdapter.loadImageWithProgress(imvImage, url)
            }
        }

        private fun ItemApplicantsBinding.bindApplicantImage(item: ApplicantsItem?) {
            item?.workerItems?.image?.let { url ->
                DataBindingAdapter.loadImageWithProgress(ivProfile, url)
            }
        }

        private fun ItemInterviewEmployerBinding.bindInterviewImage(item: InterviewRequestResponse?) {
            item?.workerItems?.image?.let { imageUrl ->
                DataBindingAdapter.loadImageWithProgress(ivProfile, imageUrl)
            }
        }

        private fun ItemUpcomingInterviewsEmployerBinding.bindUpcomingInterviewImage(item: InterviewItem?) {
            item?.workerItems?.image?.let { imageUrl ->
                DataBindingAdapter.loadImageWithProgress(ivProfile, imageUrl)
            }
        }

        private fun ItemSearchBinding.bindSearchItemImage(item: WorkerItems?) {
            item?.image?.let { imageUrl ->
                DataBindingAdapter.loadImageWithProgress(ivProfile, imageUrl)
            }
        }
    }
}

/** Convenience top-level alias so call sites can use `RecyclerViewAdapter.bind(...)` indirectly. */
private fun bindItem(
    binding: ViewDataBinding,
    item: BaseModel,
    position: Int,
    onItemClickListener: OnItemClickListener<*>?,
    onItemClickListenerWithTag: OnItemClickListenerWithTag<*>?,
    tag: Int?,
    extraData: MyExtraData?,
) = RecyclerViewAdapter.bind(
    binding, item, position, onItemClickListener, onItemClickListenerWithTag, tag, extraData
)
