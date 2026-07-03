package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.utils.reportNonFatal
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.AdvanceFilter
import ai.maidmatch.api.request.FindJobFilterRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAdvancedFilterBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.DatePicker
import android.widget.ImageView
import android.widget.NumberPicker
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import java.util.Calendar

@AndroidEntryPoint
class AdvancedFilterActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityAdvancedFilterBinding
    var anything: String = ""
    private var selectedRole = 1
    internal var isAnyDuty = true
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    internal lateinit var adapterDuties: RecyclerViewAdapter<BaseModel>
    lateinit var locationList: ArrayList<RolesResponse>
    lateinit var skillList: ArrayList<RolesResponse>
    internal lateinit var datePickerDialog: androidx.appcompat.app.AlertDialog
    // Exposed for AdvancedFilterDatePicker.kt: a lateinit `this::foo.isInitialized` check can't run
    // from an extension in another file (AN-27).
    internal val isDatePickerDialogInitialized get() = this::datePickerDialog.isInitialized
    internal lateinit var datePickerDialogBuilder: androidx.appcompat.app.AlertDialog.Builder
    internal var dobValue = ""
    internal var dobValuePicker = ""
    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel
    var request = FindJobFilterRequest()
    private lateinit var chipList: ArrayList<RolesResponse>
    internal val locationMap: HashMap<String?, String> = HashMap()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_advanced_filter)
        setUpToolBar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()        }
    }
    private fun setUpToolBar() {
        binding.clickListener = this
        statusBarColor(R.color.white)
    }

    private fun init() {
        locationList = arrayListOf()
        skillList = arrayListOf()
        chipList = arrayListOf()

        binding.tvLocationValue.text =resources.getString(R.string.any)
        binding.tvDutyValue.text = resources.getString(R.string.any)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            request = intent.serializedExtra<FindJobFilterRequest>(Constants.INTENT_KEY_DATA)!!
        }
        setUpRecyclerView()
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getLocation()
        }
        if(request.advanceFilter?.startDate.isNullOrEmpty()) {
            setCurrentDate()
        }
        else{
            dobValuePicker = request.advanceFilter?.startDate.toString()
        }
        addDataIntoChip()
    }

    private fun setCurrentDate() {
        val cal = Calendar.getInstance()
        cal.timeInMillis = System.currentTimeMillis()

        // Set the selected date in proper formats
        dobValue = DateTimeUtils.getDate(
            cal.timeInMillis,
            Constants.DATE_FORMAT_yyyy_mm_dd
        )
        dobValuePicker = dobValue

        // Update the UI elements
        binding.imvDate.setBackgroundResource(R.drawable.ic_start_date_select)
        request.advanceFilter!!.startDate = ""
        binding.tvDateValue.text = getString(R.string.any)
    }

    // ---------- LOCATION BUILDER ----------
    private fun buildLocationFromMap(): String? {
        if (locationMap.isEmpty()) return null
        return locationMap.keys.joinToString(",")
    }

    // ---------- RESET FILTER (same behaviour as employer screen) ----------
    private fun clearAllFilters() {

        // -------- REQUEST --------
        request.advanceFilter = AdvanceFilter().apply {
            role = 1
            startDate = ""
            currentLocation = null
            skills = null
        }

        chipList.clear()

        // -------- ROLE --------
        selectRole(1)

        // -------- DATE --------
        dobValue = ""
        dobValuePicker = ""
        binding.tvDateValue.text = getString(R.string.any)
        binding.imvDate.setBackgroundResource(R.drawable.ic_start_date_unselect)

        // -------- LOCATION --------
        locationMap.clear()

        locationList.forEachIndexed { index, item ->
            item.isSelect = index == 0
        }
        adapter.notifyDataSetChanged()

        binding.tvLocationValue.text = getString(R.string.any)
        binding.imvLocation.setBackgroundResource(R.drawable.ic_location_unselect)

        putStringDataInPreferences(Constants.INTENT_KEY_DATA_SEVEN, "")

        // -------- SKILLS --------
        isAnyDuty = true
        Utils.resetListSelection(skillList)
        adapterDuties.notifyDataSetChanged()

        binding.tvDutyValue.text = getString(R.string.any)
     //   binding.tvDutyValue.setTextColor(ContextCompat.getColor(this, R.color._979797))
        binding.imvDuties.setBackgroundResource(R.drawable.ic_duties_unselect)

        binding.btnAny.strokeColor = ContextCompat.getColor(this, R.color._009AFA)
        binding.btnAny.strokeWidth =
            resources.getDimension(R.dimen.card_stroke_selected).toInt()

        // -------- RESULT COUNT --------
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getFilterJobsCount(request)
        }
    }

    private fun setUpRecyclerView() {
        adapter = RecyclerViewAdapter(locationList, this, R.layout.item_filter_location)
        binding.recyclerView.itemAnimator = null
        binding.recyclerView.isNestedScrollingEnabled = false
        binding.recyclerView.adapter = adapter
        val layoutManager = FlexboxLayoutManager(this)
        layoutManager.flexWrap = FlexWrap.WRAP
        layoutManager.flexDirection = FlexDirection.ROW
        layoutManager.justifyContent = JustifyContent.FLEX_START
        layoutManager.alignItems = AlignItems.FLEX_START
        binding.recyclerView.layoutManager = layoutManager

        adapterDuties = RecyclerViewAdapter(skillList, this, R.layout.item_skills)
        binding.recyclerViewDuties.isNestedScrollingEnabled = false
        binding.recyclerViewDuties.adapter = adapterDuties
        binding.recyclerViewDuties.layoutManager = GridLayoutManager(this, 3)

    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivCross -> {
                finish()
            }
            R.id.txtLeft -> {
                selectRole(1)
            }
            R.id.txtRight -> {
                selectRole(2)
            }
            R.id.constraintLocation -> {

                if (binding.tvLocationValue.isVisible) {
                    binding.tvLocationValue.visibility = View.GONE
                    binding.recyclerView.visibility = View.VISIBLE
                    binding.imvLocationDown.setImageResource(R.drawable.ic_arrow_down)
                } else {
                    binding.tvLocationValue.visibility = View.VISIBLE
                    binding.recyclerView.visibility = View.GONE
                    binding.imvLocationDown.setImageResource(R.drawable.ic_arrow_down)
                    if(locationMap.isNotEmpty()) {
                        var names = ""
                         var locationID=""
                        for (value in locationMap) {
                            names = names + value.value + ", "
                            locationID = "$locationID$value.key,"
                        }
                        if (names.isNotEmpty()) {
                            names = names.dropLast(2)
                        }
                        if (locationID.isNotEmpty()) {
                            locationID = locationID.dropLast(1)
                        }
                        binding.tvLocationValue.text = names
                        binding.imvLocation.setBackgroundResource(R.drawable.ic_location_pin)
                        request.advanceFilter!!.currentLocation = locationID
                        putStringDataInPreferences(Constants.INTENT_KEY_DATA_SEVEN,names)
                    }
                    else {
                        binding.tvLocationValue.text =resources.getString(R.string.any)
                        request.advanceFilter!!.currentLocation = null
                        putStringDataInPreferences(Constants.INTENT_KEY_DATA_SEVEN,"")
                        binding.imvLocation.setBackgroundResource(R.drawable.ic_location_unselect)
                    }
                    if (Utils.isNetworkAvailableWithoutMessage(this)) {
                        getFilterJobsCount(request)
                    }
                }
            }
            R.id.constraintSkill -> {
                if (binding.tvDutyValue.isVisible) {
                    binding.tvDutyValue.visibility = View.GONE
                    binding.btnAny.visibility = View.VISIBLE
                    binding.recyclerViewDuties.visibility = View.VISIBLE
                    binding.imvDutyDown.setImageResource(R.drawable.ic_arrow_down)
                }
                else {
                    binding.tvDutyValue.visibility = View.VISIBLE
                    binding.recyclerViewDuties.visibility = View.GONE
                    binding.btnAny.visibility = View.GONE
                    binding.imvDutyDown.setImageResource(R.drawable.ic_arrow_down)
                    if (isAnyDuty) {
                        binding.imvDuties.setBackgroundResource(R.drawable.ic_duties_unselect)
                    } else {
                        binding.imvDuties.setBackgroundResource(R.drawable.ic_duties_select)
                    }
                }
            }
            R.id.tvDateValue -> {
                openDatePickerDialog()
            }
            R.id.btnDone -> {
                request.advanceFilter!!.role = selectedRole
                val locationIds = buildLocationFromMap()

                request.advanceFilter!!.currentLocation = locationIds

                if (locationIds != null) {
                    val names = locationMap.values.joinToString(", ")
                    binding.tvLocationValue.text = names
                    binding.imvLocation.setBackgroundResource(R.drawable.ic_location_pin)
                    putStringDataInPreferences(Constants.INTENT_KEY_DATA_SEVEN, names)
                } else {
                    binding.tvLocationValue.text = getString(R.string.any)
                    binding.imvLocation.setBackgroundResource(R.drawable.ic_location_unselect)
                    putStringDataInPreferences(Constants.INTENT_KEY_DATA_SEVEN, "")
                }

                if(skillList.isNotEmpty()){
                    request.advanceFilter!!.skills = Utils.getCommaSeparatedId(skillList)
                }

                chipList = addDataIntoChip()

                getFilterJobsCount(request)
                val intent = Intent()
                intent.withSerialized(Constants.INTENT_KEY_DATA, request)
                intent.withSerialized(Constants.INTENT_KEY_DATA_TWO, chipList)
                setResult(1009, intent)
                finish()
                endAct(this@AdvancedFilterActivity)
            }
            R.id.btnClear -> {
                clearAllFilters()
            }

            R.id.btnAny -> {
                isAnyDuty = true
                Utils.resetListSelection(skillList)
                request.advanceFilter!!.skills = ""
                //noinspection NotifyDataSetChanged
                adapterDuties.notifyDataSetChanged()
                binding.tvDutyValue.text = resources.getString(R.string.any)
                binding.tvDutyValue.setTextColor(ContextCompat.getColor(this, R.color._979797))
                binding.btnAny.strokeColor =
                    ContextCompat.getColor(this, R.color._009AFA)
                binding.btnAny.strokeWidth =  binding.btnAny.context.resources.getDimension(
                    R.dimen.card_stroke_selected
                ).toInt()
            }
        }
    }


    private fun addDataIntoChip(): ArrayList<RolesResponse> {
        chipList.clear()
        if (request.advanceFilter!!.role != null && request.advanceFilter!!.role != 0) {
            val item = RolesResponse()
            if (request.advanceFilter!!.role == 1) {
                item.name = resources.getString(R.string.helper)
            } else {
                item.name = resources.getString(R.string.driver)
            }
            item.selectedValue = "role"
            chipList.add(item)
        }
        if (!request.advanceFilter!!.startDate.isNullOrEmpty()) {
            val item = RolesResponse()
            item.name =
                resources.getString(R.string.start) + " " + request.advanceFilter!!.startDate!!
            item.selectedValue = "start_date"
            chipList.add(item)
        }
        if (request.advanceFilter!!.currentLocation != null && request.advanceFilter!!.currentLocation!!.isNotEmpty()) {

            locationMap.forEach { (id, name) ->
                val role = RolesResponse()
                role.name = name
                role.selectedValue = "job_location"
                role.locationId = id
                chipList.add(role)
            }
        }

        if (!request.advanceFilter!!.skills.isNullOrEmpty()) {
            Utils.getNameFromIdsList(
                request.advanceFilter!!.skills!!,
                chipList,
                skillList,
                "skills"
            )
        }
        return chipList

    }

    internal fun selectRole(role: Int) {
        request.advanceFilter!!.role = role
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getFilterJobsCount(request)
        }
        when (role) {
            1 -> {
                selectedRole = 1
                binding.txtLeft.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.txtRight.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.txtLeft.setBackgroundResource(R.drawable.drawable_bg_14dc35_round)
                binding.txtRight.setBackgroundResource(0)
            }
            2 -> {
                selectedRole = 2
                binding.txtRight.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.txtLeft.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.txtRight.setBackgroundResource(R.drawable.drawable_bg_14dc35_round)
                binding.txtLeft.setBackgroundResource(0)
            }
        }
    }


    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is RolesResponse) {
            when (view.id) {
                R.id.containerMain1 -> {
                    binding.tvLocationValue.text = `object`.name

                        if (`object`.locationId!!.isEmpty()) {
                            locationMap.clear()
                            binding.tvLocationValue.setTextColor(
                                ContextCompat.getColor(
                                    this,
                                    R.color._979797
                                )
                            )
                            Utils.resetListSelection(locationList)
                            locationList[0].isSelect = true
                            //noinspection NotifyDataSetChanged
                            adapter.notifyDataSetChanged()

                    }else {

                        binding.tvLocationValue.setTextColor(
                            ContextCompat.getColor(
                                this,
                                R.color.black
                            )
                        )
                        locationList[0].isSelect = false

                        locationMap.remove(`object`.locationId)
                        adapter.notifyItemChanged(0)
                        if (!locationList[locationList.indexOf(`object`)].isSelect) {
                            locationList[locationList.indexOf(`object`)].isSelect = true
                            locationMap[`object`.locationId] = `object`.name
                        } else {
                            locationList[locationList.indexOf(`object`)].isSelect = false
                            locationMap.remove(`object`.locationId)
                        }
                          // Log.e(TAG, "job loc  "+locationMap.size + locationMap.keys +" " + locationMap.values)
                        adapter.notifyItemChanged(locationList.indexOf(`object`))
                    }
                    //noinspection NotifyDataSetChanged
                    adapter.notifyDataSetChanged()
                }
                R.id.containerMain -> {
                    isAnyDuty = false
                    for (role in skillList) {
                        if (role == `object`) {
                            role.isSelect = !role.isSelect

                        }
                    }
                    adapterDuties.notifyItemChanged(skillList.indexOf(`object`))

                    binding.tvDutyValue.text = Utils.getCommaSeparatedNameNoTitleServer(skillList)
                    binding.tvDutyValue.setTextColor(ContextCompat.getColor(this, R.color.black))
                    binding.btnAny.strokeColor =
                        ContextCompat.getColor(this, R.color._EAEAEA)
                    binding.btnAny.strokeWidth =  binding.btnAny.context.resources.getDimension(
                        R.dimen.card_stroke_unselected
                    ).toInt()

                }
            }
        }
    }

}
