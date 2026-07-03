package ai.maidmatch.binding

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.enums.MessageStatus
import ai.maidmatch.models.DutyItem
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.StringUtility
import android.app.Activity
import android.content.Context
import android.graphics.drawable.Drawable
import android.text.Html
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.content.res.ResourcesCompat
import androidx.databinding.BindingAdapter
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy

object DataBindingAdapter {

    // Show a fast, low-res (1/4-size) decode first while the full image loads, so list/profile/chat
    // images render progressively instead of popping in only after the full decode completes (AN-18).
    private const val THUMBNAIL_SIZE_MULTIPLIER = 0.25f

        @JvmStatic
        @BindingAdapter("fontFamilyBasedOnRead")
        fun setFontFamilyBasedOnRead(textView: TextView, isRead: Int) {
            val fontRes = if (isRead == 0) R.font.cooper_medium else R.font.cooper_light
            val typeface = ResourcesCompat.getFont(textView.context, fontRes)
            textView.typeface = typeface
        }
        @JvmStatic
        @BindingAdapter("url")
        fun urlPlaceholder(view: ImageView, url: String?) {
            loadImageInto(view, url, R.drawable.ic_profile)
        }
    @JvmStatic
    @BindingAdapter("imageAlpha")
    fun setImageAlpha(view: ImageView, alpha: Float) {
        view.alpha = alpha
    }
    @JvmStatic
    @BindingAdapter("imageRes")
    fun setImageResource(view: ImageView, resName: String?) {

        if (resName.isNullOrEmpty()) return

        // Map the known background-pattern names to direct R.drawable ids rather than resolving by
        // name via Resources.getIdentifier() — reflection (DiscouragedApi) blocks resource-shrinking
        // and compile-time verification. showImageBackground() only ever returns these names.
        val resId = when (resName) {
            "ic_bg_pattern_one" -> R.drawable.ic_bg_pattern_one
            "ic_bg_pattern_two" -> R.drawable.ic_bg_pattern_two
            "ic_bg_pattern_three" -> R.drawable.ic_bg_pattern_three
            "ic_bg_pattern_four" -> R.drawable.ic_bg_pattern_four
            else -> 0
        }

        if (resId != 0) {
            view.setImageResource(resId)
        }
    }

        @JvmStatic
        @BindingAdapter("urlImage")
        fun customUrlImage(view: ImageView, url: String?) {
            loadImageInto(view, url, R.drawable.ic_placeholder_chat)
        }
        @JvmStatic
        @BindingAdapter("profileImage")
        fun profileImage(view: ImageView, url: String?) {
            loadImageInto(view, url, R.drawable.ic_profile)
        }


        @JvmStatic
        @BindingAdapter("url", "placeholder")
        fun loadImage(view: ImageView, url: String?, drawable: Drawable) {
            loadImageInto(view, url, drawable)
        }

        /**
         * Single Glide entry point shared by every image binding adapter so they all apply the
         * same caching, context-safety and empty-URL handling. Only the placeholder/error
         * drawable varies per adapter.
         */
        private fun loadImageInto(view: ImageView, url: String?, @DrawableRes placeholder: Int) {
            if (!isValidContextForGlide(view.context)) return
            if (!url.isNullOrBlank() && StringUtility.validateString(url)) {
                Glide.with(view.context)
                    .load(url)
                    .placeholder(placeholder)
                    .error(placeholder)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .skipMemoryCache(false)
                    // Glide already downsamples the full image to the target ImageView's size; the
                    // thumbnail just gives a faster first paint. (No blanket .override() here — these
                    // adapters feed fixed-size thumbnails, so a forced size would over-decode them.)
                    // thumbnail(Float) is deprecated, so pass a low-res thumbnail request via
                    // sizeMultiplier instead.
                    .thumbnail(
                        Glide.with(view.context)
                            .load(url)
                            .sizeMultiplier(THUMBNAIL_SIZE_MULTIPLIER)
                    )
                    .into(view)
            } else {
                view.setImageResource(placeholder)
            }
        }

        private fun loadImageInto(view: ImageView, url: String?, placeholder: Drawable) {
            if (!isValidContextForGlide(view.context)) return
            if (!url.isNullOrBlank() && StringUtility.validateString(url)) {
                Glide.with(view.context)
                    .load(url)
                    .placeholder(placeholder)
                    .error(placeholder)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .skipMemoryCache(false)
                    .thumbnail(
                        Glide.with(view.context)
                            .load(url)
                            .sizeMultiplier(THUMBNAIL_SIZE_MULTIPLIER)
                    )
                    .into(view)
            } else {
                view.setImageResource(R.drawable.ic_profile)
            }
        }

        @JvmStatic
        @BindingAdapter("loadImageResource")
        fun loadImageResource(imageView: ImageView?, imageId: Int) {
            imageView?.setImageResource(imageId)
        }

        @JvmStatic
        @BindingAdapter("skill_list", "extraData")
        fun setSkillRecyclerViewAdapter(
            recyclerView: RecyclerView,
            list: ArrayList<RolesResponse>?,
            extraData: MyExtraData?
        ) {
            if (list != null) {
                val adapter: RecyclerViewAdapter<RolesResponse> = RecyclerViewAdapter(
                    list, null,
                    extraData!!.layout,
                )
                recyclerView.adapter = adapter
                recyclerView.layoutManager = GridLayoutManager(
                    recyclerView.context,
                    3
                )
            }
        }

        @JvmStatic
        @BindingAdapter("profile_exp_list", "extraData")
        fun setProfileExpRecyclerViewAdapter(
            recyclerView: RecyclerView,
            list: ArrayList<ExperienceItem>?,
            extraData: MyExtraData?
        ) {
            if (list != null) {
                val adapter: RecyclerViewAdapter<ExperienceItem> = RecyclerViewAdapter(
                    list, null,
                    extraData!!.layout1,
                )
                val item = MyExtraData()
                item.layout = R.layout.item_other_responsbility

                adapter.extraData = item
                recyclerView.adapter = adapter
                recyclerView.layoutManager = LinearLayoutManager(
                    recyclerView.context,
                    extraData.orientation1,
                    false
                )
            }
        }

        @JvmStatic
        @BindingAdapter("exp_skill_list", "extraData")
        fun setExpSkillRecyclerViewAdapter(
            recyclerView: RecyclerView,
            list: ArrayList<DutyItem>?,
            extraData: MyExtraData?
        ) {
            if (list != null) {
                val adapter: RecyclerViewAdapter<DutyItem> = RecyclerViewAdapter(
                    list, null,
                    extraData!!.layout,
                )
                recyclerView.adapter = adapter
                recyclerView.layoutManager = LinearLayoutManager(
                    recyclerView.context,
                    LinearLayoutManager.VERTICAL,
                    false
                )
            }
        }

/*
        @JvmStatic
        @BindingAdapter("flex_list")
        fun setFlexRecyclerViewAdapter(
            recyclerView: RecyclerView,
            list: ArrayList<SkillsModel>?
        ) {
            if (list != null) {
                val adapter: RecyclerViewAdapter<SkillsModel> = RecyclerViewAdapter(
                    list,
                    object : OnItemClickListener<SkillsModel> {
                        override fun onItemClick(view: View, `object`: SkillsModel) {
                            TODO("Not yet implemented")
                        }
                    }, R.layout.item_other_responsbility
                )

                recyclerView.adapter = adapter
                val layoutManager = FlexboxLayoutManager(recyclerView.context)
                layoutManager.setFlexWrap(FlexWrap.WRAP)
                layoutManager.flexDirection = FlexDirection.ROW
                layoutManager.justifyContent = JustifyContent.FLEX_START
                layoutManager.alignItems = AlignItems.FLEX_START
                recyclerView.setLayoutManager(layoutManager)
            }
        }
*/


        private fun isValidContextForGlide(context: Context?): Boolean {
            if (context == null) {
                return false
            }
            if (context is Activity) {
                val activity: Activity = context
                if (activity.isDestroyed || activity.isFinishing) {
                    return false
                }
            }
            return true
        }

        @JvmStatic
        @BindingAdapter("url_progress")
        fun loadImageWithProgress(view: ImageView, url: String?) {
            loadImageInto(view, url, R.drawable.ic_profile)
        }

        @JvmStatic
        @BindingAdapter("onClick")
        fun onClick(view: View, listener: View.OnClickListener?) {
            view.setOnClickListener(listener)
        }

        @JvmStatic
        @BindingAdapter("htmlChatText")
        fun htmlTextBinding(view: TextView, html: String?) {
            if (html != null) {
                view.text = Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY)
            }
        }

        @BindingAdapter("statusIcon")
        fun setStatusIcon(view: ImageView, status: MessageStatus?) {
            val res = when (status) {
                MessageStatus.SENDING -> R.drawable.ic_clock
                MessageStatus.SENT -> R.drawable.ic_single_tick
                MessageStatus.READ -> R.drawable.ic_double_tick
                else -> 0
            }
            if (res != 0) view.setImageResource(res)
        }
    }
