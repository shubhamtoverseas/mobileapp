package ai.maidmatch.ui.dialogs

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.databinding.DialogChildAgeBinding
import ai.maidmatch.interfaces.IDialog
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.MyExtraDataSerializable
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.toOriginal
import ai.maidmatch.utils.Utils
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager

class DialogMultiSelection(
    var iDialog: IDialog,
    var tag: Int,
    var myExtraData: MyExtraData,
    var title: String,
    var layout: Int
) :
    DialogFragment(), OnItemClickListener<RolesResponse>, View.OnClickListener {
    lateinit var list: ArrayList<RolesResponse>
    lateinit var binding: DialogChildAgeBinding
    lateinit var adapter: RecyclerViewAdapter<RolesResponse>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NO_TITLE, R.style.dialog_theme)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(
            inflater,
            R.layout.dialog_child_age,
            container,
            false
        )
        init()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dialog?.window?.apply {
            setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            setDimAmount(0.5F) // Subtle dim effect for better UX
            setGravity(Gravity.BOTTOM)

            // Ensure the dialog is full height and fully visible
            val lp = attributes
            lp.width = WindowManager.LayoutParams.MATCH_PARENT
            lp.height = WindowManager.LayoutParams.MATCH_PARENT
            attributes = lp

            // Let the system handle navigation bar insets properly (no bottom gap)
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(this, true)
        }
    }

    private fun init() {

        val serializable = Utils.stringToObject<MyExtraDataSerializable>(myExtraData.data)
        val myExtraData = serializable.toOriginal()
        list = myExtraData.listRoles!!
        binding.llBottomButton.visibility = View.VISIBLE
        binding.imvCross.setOnClickListener(this)
        binding.btnDone.setOnClickListener(this)
        binding.btnNo.setOnClickListener(this)
        adapter = RecyclerViewAdapter(list, this, layout)
        val layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.setHasFixedSize(true)
        binding.recyclerView.itemAnimator = null
        binding.recyclerView.layoutManager = layoutManager
        binding.recyclerView.adapter = adapter
        binding.tvAlertTitle.text = title
    }

    override fun onItemClick(view: View, `object`: RolesResponse) {
        when {
            `object`.id == 0 -> {
                if (!`object`.isSelect) {
                    Utils.resetListNoPreferenceSelection(list)
                    `object`.isSelect = !`object`.isSelect
                    //noinspection NotifyDataSetChanged
                    adapter.notifyDataSetChanged()
                }
            }
            list[0].id == 0 -> {
                list[0].isSelect = false
                `object`.isSelect = !`object`.isSelect
                adapter.notifyItemChanged(0)
                adapter.notifyItemChanged(list.indexOf(`object`))
            }
            else -> {
                `object`.isSelect = !`object`.isSelect
                adapter.notifyItemChanged(list.indexOf(`object`))
            }
        }    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.imvCross -> {
                dismiss()
            }
            R.id.btnNo -> {
                dismiss()
            }
            R.id.relativeLayout -> {
                dismiss()
            }
            R.id.btnDone -> {
                dismiss()
                val myExtraData = MyExtraData()
                myExtraData.listRoles = list
                iDialog.onDialogClick(true, tag, myExtraData)
            }
        }
    }
}
