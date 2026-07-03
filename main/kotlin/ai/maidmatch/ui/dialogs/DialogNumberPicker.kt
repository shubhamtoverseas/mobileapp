package ai.maidmatch.ui.dialogs

import ai.maidmatch.R
import ai.maidmatch.databinding.DialogLocationNumberPickerBinding
import ai.maidmatch.databinding.DialogNumberPickerBinding
import ai.maidmatch.interfaces.IDialog
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.utils.Utils
import android.content.Context
import android.content.DialogInterface
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.widget.addTextChangedListener
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.DialogFragment

class DialogNumberPicker(
    var iDialog: IDialog,
    var tag: Int,
    var list: ArrayList<RolesResponse>,
    var title: String,
    private var lastPosition: Int
) : DialogFragment(), View.OnClickListener {

    lateinit var binding: DialogNumberPickerBinding
    lateinit var bindingLocation: DialogLocationNumberPickerBinding
    var selectedItem = 0
    // Nationality wheel data, narrowed by the search box; == `list` until the query filters it.
    private var searchPickerData: List<RolesResponse> = list

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NO_TITLE, R.style.dialog_theme)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        if(title=="Nationality"){
            bindingLocation = DataBindingUtil.inflate(
                inflater,
                R.layout.dialog_location_number_picker,
                container,
                false
            )
            init()
            return bindingLocation.root
        }else{
            binding = DataBindingUtil.inflate(
                inflater,
                R.layout.dialog_number_picker,
                container,
                false
            )
            init()
            return binding.root
        }
    }

    @Suppress("DEPRECATION") // SOFT_INPUT_ADJUST_RESIZE is deprecated but still the supported way here.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if(title=="Nationality") {
            bindingLocation.btnDone.setOnClickListener(this)
            bindingLocation.btnNo.setOnClickListener(this)
        }else{
            binding.btnDone.setOnClickListener(this)
          //  binding.btnNo.setOnClickListener(this)
        }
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

            // Nationality picker has a search field: lift the full-height sheet above the keyboard
            // (ADJUST_RESIZE) and keep the keyboard closed on open (STATE_HIDDEN).
            if (title == "Nationality") {
                setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
                )
            }
        }
    //    }
    }

    private fun init() {

        if(title=="Nationality") {
            bindingLocation.imvCross.setOnClickListener(this)
            bindingLocation.relativeLayout.setOnClickListener(this)
            setUpLocationPicker()
        }else{
            binding.imvCross.setOnClickListener(this)
            binding.relativeLayout.setOnClickListener(this)
            binding.tvAlertTitle.text = title
            setUpNumberPicker()
        }

    }

    private fun setUpNumberPicker() {
        if(list.isNotEmpty()) {
            val displayList = arrayOfNulls<String>(list.size)
            list.forEachIndexed { index, element ->
                displayList[index] = element.name
            }

            binding.numberPicker.minValue = 0
            binding.numberPicker.maxValue = displayList.size - 1
            binding.numberPicker.displayedValues = displayList
            binding.numberPicker.setSelectedTypeface(ResourcesCompat.getFont(binding.numberPicker.context, R.font.mabry_pro))
            binding.numberPicker.typeface = ResourcesCompat.getFont(binding.numberPicker.context, R.font.mabry_pro)
            binding.numberPicker.textColor =  binding.numberPicker.context.getColor(R.color._898989)
            binding.numberPicker.selectedTextColor =   binding.numberPicker.context.getColor(R.color.black)
            binding.numberPicker.wrapSelectorWheel = false
            binding.numberPicker.value = lastPosition

            selectedItem = lastPosition
            if (displayList.size > 5) {
                binding.numberPicker.wheelItemCount = 10
            } else {
                binding.numberPicker.wheelItemCount = displayList.size
            }

            binding.numberPicker.setOnValueChangedListener { _, _, newVal ->
                selectedItem = newVal
            }
        }
    }

    private fun setUpLocationPicker() {
        if (list.isEmpty()) return
        val numberPicker = bindingLocation.numberPicker
        numberPicker.minValue = 0
        numberPicker.maxValue = list.size - 1
        numberPicker.displayedValues = Array(list.size) { list[it].name }
        numberPicker.wrapSelectorWheel = false
        numberPicker.value = lastPosition
        numberPicker.setSelectedTypeface(ResourcesCompat.getFont(numberPicker.context, R.font.mabry_pro))
        numberPicker.typeface = ResourcesCompat.getFont(numberPicker.context, R.font.mabry_pro)
        numberPicker.textColor = numberPicker.context.getColor(R.color._898989)
        numberPicker.selectedTextColor = numberPicker.context.getColor(R.color.black)
        selectedItem = lastPosition
        numberPicker.wheelItemCount = if (list.size > 5) 15 else list.size
        numberPicker.setOnValueChangedListener { _, _, newVal -> selectedItem = newVal }
        bindingLocation.tvAlertTitle.text = title

        // Scrolling the wheel means the user is done typing — drop the keyboard.
        numberPicker.setOnScrollListener { _, scrollState ->
            if (scrollState != com.shawnlin.numberpicker.NumberPicker.OnScrollListener.SCROLL_STATE_IDLE) {
                hideSearchKeyboard()
            }
        }
        // Keyboard "Search" action just hides the keyboard (results filter live as you type).
        bindingLocation.edtSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideSearchKeyboard()
                true
            } else {
                false
            }
        }
        bindingLocation.edtSearch.addTextChangedListener { editable ->
            val query = editable?.toString()?.trim().orEmpty()
            searchPickerData = if (query.isEmpty()) {
                list
            } else {
                list.filter { it.name.contains(query, ignoreCase = true) }
            }
            // NumberPicker requires at least one displayed value; show a blank when nothing matches.
            val names = if (searchPickerData.isEmpty()) {
                arrayOf("")
            } else {
                Array(searchPickerData.size) { searchPickerData[it].name }
            }
            // Clear displayedValues before resizing so the picker can't index a stale, larger array.
            numberPicker.displayedValues = null
            numberPicker.minValue = 0
            numberPicker.maxValue = names.size - 1
            numberPicker.displayedValues = names
            // Snap to the first match (set value last so the resize doesn't clobber it).
            numberPicker.value = 0
            selectedItem = 0
        }
    }

    /** Hides the search keyboard and clears focus (Nationality picker only). */
    private fun hideSearchKeyboard() {
        if (title != "Nationality" || !this::bindingLocation.isInitialized) return
        val imm = context?.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(bindingLocation.edtSearch.windowToken, 0)
        bindingLocation.edtSearch.clearFocus()
    }

    override fun onCancel(dialog: DialogInterface) {
        // Hide the IME before the dialog tears down so it doesn't pop back up on the host activity.
        hideSearchKeyboard()
        super.onCancel(dialog)
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.imvCross -> {
                hideSearchKeyboard()
                dismiss()
            }
            R.id.relativeLayout -> {
                hideSearchKeyboard()
                dismiss()
            }
            R.id.btnNo -> {
                hideSearchKeyboard()
                dismiss()
            }            R.id.btnDone -> {
                hideSearchKeyboard()
                dismiss()
                if (title == "Nationality") {
                    // selectedItem indexes the (possibly search-filtered) wheel; map back to the
                    // canonical list so `orientation` stays a valid index into `list`.
                    if (searchPickerData.isNotEmpty()) {
                        val selected = searchPickerData[selectedItem]
                        Utils.resetListSelection(list)
                        selected.isSelect = true
                        val myExtraData = MyExtraData()
                        myExtraData.roleModel = selected
                        myExtraData.orientation = list.indexOf(selected)
                        iDialog.onDialogClick(true, tag, myExtraData)
                    }
                } else if (list.isNotEmpty()) {
                    Utils.resetListSelection(list)
                    list[selectedItem].isSelect = true
                    val myExtraData = MyExtraData()
                    myExtraData.roleModel = list[selectedItem]
                    myExtraData.orientation = selectedItem
                    iDialog.onDialogClick(true, tag, myExtraData)
                }

            }
        }
    }
}
