package ai.maidmatch.ui.dialogs

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.databinding.DialogChildAgeBinding
import ai.maidmatch.interfaces.IDialog
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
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

class DialogSelection(
    private val iDialog: IDialog,
    private val tag: Int,
    private val mList: ArrayList<RolesResponse>,
    private val title: String
) : DialogFragment(), OnItemClickListener<RolesResponse>, View.OnClickListener {

    private lateinit var binding: DialogChildAgeBinding
    private var selectedRole: RolesResponse? = null
    private lateinit var adapter: RecyclerViewAdapter<RolesResponse>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NO_TITLE, R.style.dialog_theme)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.dialog_child_age, container, false)
        setupDialogProperties()
        initRecyclerView()
        setupListeners()
        return binding.root
    }

    private fun setupDialogProperties() {
        dialog?.window?.apply {
           setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            setDimAmount(0.5F) // Subtle dim effect for better UX
            setGravity(Gravity.BOTTOM)

            // Ensure the dialog is full height and fully visible
            val lp = attributes
            lp.width = WindowManager.LayoutParams.MATCH_PARENT
            lp.height = WindowManager.LayoutParams.MATCH_PARENT
            attributes = lp
        }
    }

    private fun initRecyclerView() {
        adapter = RecyclerViewAdapter(mList, this, R.layout.item_dialog_list_card)
        binding.recyclerView.adapter = adapter
        binding.tvAlertTitle.text = title
        binding.btnDone.visibility = View.GONE
    }

    private fun setupListeners() {
        binding.llBottomButton.visibility = View.GONE
        binding.btnDone.setOnClickListener(this)
        binding.imvCross.setOnClickListener(this)
        binding.relativeLayout.setOnClickListener(this)
    }

    override fun onItemClick(view: View, `object`: RolesResponse) {
        if (mList.firstOrNull()?.id == 0 && `object`.isSelect) return

        adapter.resetListSelection()
        `object`.isSelect = !`object`.isSelect
        selectedRole = `object`
        //noinspection NotifyDataSetChanged
        adapter.notifyDataSetChanged()

        dismissWithResult()
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.relativeLayout, R.id.imvCross -> dismiss()
            R.id.btnDone -> dismissWithResult()
        }
    }

    private fun dismissWithResult() {
        dismiss()
        selectedRole?.let {
            val extraData = MyExtraData().apply { roleModel = it }
            iDialog.onDialogClick(true, tag, extraData)
        }
    }
}
