package ai.maidmatch.adapters

import ai.maidmatch.BR
import ai.maidmatch.models.BaseModel
import android.app.Activity
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.databinding.ViewDataBinding
import androidx.viewpager.widget.PagerAdapter

class SliderLeftRightAdapter<T : BaseModel>(
    context: Context,
    val list: List<T>,
    private val layoutResId: Int
) : PagerAdapter() {

    private val layoutInflater: LayoutInflater =
        context.getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater

    private lateinit var activity: Activity

    fun setActivity(activity: Activity) {
        this.activity = activity
    }

    override fun getCount(): Int = list.size

    override fun isViewFromObject(view: View, obj: Any): Boolean = view === obj

    override fun instantiateItem(container: ViewGroup, position: Int): Any {
        val binding: ViewDataBinding = DataBindingUtil.inflate(
            layoutInflater,
            layoutResId,
            container,
            false
        )
        val item = list[position]
        binding.setVariable(BR.item, item)
        container.addView(binding.root)

        return binding.root
    }

    override fun destroyItem(container: ViewGroup, position: Int, obj: Any) {
        container.removeView(obj as View)
    }
}
