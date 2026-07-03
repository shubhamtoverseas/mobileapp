package ai.maidmatch.ui.worker.activities

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ExperienceRequest
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep4Binding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.ExperienceValidator
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.worker.ContractEndDateActivity
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expLocalCount
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.utils.setBackgroundRes
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.widget.addTextChangedListener
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Dialog builders extracted from [Step4Activity] (AN-27 god-class reduction): the month/year
 * start-date picker and the generic searchable picker (Location / Nationality / District / etc.).
 * Verbatim relocation as internal extension functions — call sites in the activity are unchanged.
 */
    internal fun Step4Activity.openMonthYearDialog() {

        // ===== CURRENT DATE =====
        val calendar = Calendar.getInstance()
        val currentYear = calendar.get(Calendar.YEAR)
        val currentMonth = calendar.get(Calendar.MONTH) + 1 // 1–12

        var endYearLimit: Int? = null
        var endMonthLimit: Int? = null

        if (!currentContract.endDate.isNullOrEmpty()) {
            val parts = currentContract.endDate!!.split("-")
            endYearLimit = parts[0].toInt()
            endMonthLimit = parts[1].toInt()
        }

        // ===== DIALOG =====
        val dialog = AlertDialog.Builder(this, R.style.dialog_theme)
            .setView(R.layout.dialog_month_year_picker)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        dialog.window?.setDimAmount(0F)
        dialog.show()

        val monthPicker =
            dialog.findViewById<com.shawnlin.numberpicker.NumberPicker>(R.id.monthPicker)!!
        val yearPicker =
            dialog.findViewById<com.shawnlin.numberpicker.NumberPicker>(R.id.yearPicker)!!
        val btnClear = dialog.findViewById<TextView>(R.id.btnNo)!!
        val btnDone = dialog.findViewById<TextView>(R.id.btnDone)!!
        val imvCross = dialog.findViewById<ImageView>(R.id.imvCross)!!

        // ===== YEAR DATA (ASCENDING) =====
        val yearData = startYearList
            .map { it.name.toInt() }
            .sorted()   // ✅ oldest → latest
            .filter { year ->
                year <= currentYear &&
                        (endYearLimit == null || year <= endYearLimit)
            }
            .map { it.toString() }
            .toTypedArray()

        yearPicker.displayedValues = null
        yearPicker.minValue = 0
        yearPicker.maxValue = yearData.size - 1
        yearPicker.displayedValues = yearData

        yearPicker.setSelectedTypeface(ResourcesCompat.getFont(yearPicker.context, R.font.mabry_pro))
        yearPicker.typeface = ResourcesCompat.getFont(yearPicker.context, R.font.mabry_pro)
        yearPicker.textColor = yearPicker.context.getColor(R.color._898989)
        yearPicker.selectedTextColor = yearPicker.context.getColor(R.color.black)
        yearPicker.wrapSelectorWheel = false

        // ===== DEFAULT YEAR SELECTION (FIXED) =====
        val selectedYear = if (!currentContract.startDate.isNullOrEmpty()) {
            currentContract.startDate!!.split("-")[0]
        } else {
            currentYear.toString()
        }

        val yearIndex = yearData.indexOf(selectedYear)
        yearPicker.value = if (yearIndex != -1) yearIndex else yearData.lastIndex
        lastYear = yearPicker.value

        // ===== MONTH SETUP =====
        fun setupMonthPicker(yearIndex: Int) {

            val selectedYear = yearData[yearIndex].toInt()

            startMonthList.clear()
            startMonthList.addAll(getStartAllowedMonths(selectedYear))

            var validMonths = ArrayList(startMonthList)

            // Restrict future months
            if (selectedYear == currentYear) {
                validMonths = ArrayList(validMonths.take(currentMonth))
            }

            // Restrict based on end date
            if (endYearLimit != null && selectedYear == endYearLimit) {
                validMonths = ArrayList(validMonths.take(endMonthLimit!! - 1))
            }

            val monthNames = validMonths.map { it.name }.toTypedArray()

            monthPicker.displayedValues = null
            monthPicker.minValue = 0
            monthPicker.maxValue = monthNames.lastIndex
            monthPicker.displayedValues = monthNames

            monthPicker.setSelectedTypeface(ResourcesCompat.getFont(this, R.font.mabry_pro))
            monthPicker.typeface = ResourcesCompat.getFont(this, R.font.mabry_pro)
            monthPicker.textColor = getColor(R.color._898989)
            monthPicker.selectedTextColor = getColor(R.color.black)

            // ===== DEFAULT MONTH SELECTION (FIXED) =====
            val targetMonth = if (!currentContract.startDate.isNullOrEmpty()) {
                currentContract.startDate!!.split("-")[1].toInt()
            } else {
                currentMonth
            }

            val newMonthIndex = validMonths.indexOfFirst { it.id == targetMonth }
                .takeIf { it != -1 } ?: 0

            monthPicker.value = newMonthIndex
            lastMonth = newMonthIndex
        }

        setupMonthPicker(yearPicker.value)

        yearPicker.setOnValueChangedListener { _, _, newVal ->
            lastYear = newVal
            setupMonthPicker(newVal)
        }

        // ===== CLEAR =====
        btnClear.setOnClickListener {
            val currentYearIndex = yearData.indexOf(currentYear.toString())
            if (currentYearIndex != -1) {
                yearPicker.value = currentYearIndex
                setupMonthPicker(currentYearIndex)
            }

            lastYear = yearPicker.value
            lastMonth = (currentMonth - 1).coerceAtMost(monthPicker.maxValue)
            monthPicker.value = lastMonth
        }

        // ===== CONFIRM =====
        btnDone.setOnClickListener {

            resetStartDateError()

            lastYear = yearPicker.value
            lastMonth = monthPicker.value

            val year = yearData[lastYear]
            val monthNumber = lastMonth + 1

            val selectedStartDate = String.format("%s-%02d", year, monthNumber)

            if (!currentContract.endDate.isNullOrEmpty()) {

                val startValue = yearMonthValue(selectedStartDate)
                val endValue = yearMonthValue(currentContract.endDate!!)

                if (startValue >= endValue) {
                    binding.txtStartDateError.text =
                        getString(R.string.start_date_must_be_before_end_date)

                    showError(
                        binding.txtStartDateError,
                        binding.txtStartDate,
                        binding.txtMonth,
                        binding.txtYear
                    )
                    return@setOnClickListener
                }

                if ((endValue - startValue) < 1) {
                    binding.txtStartDateError.text =
                        getString(R.string.work_experience_must_be_at_least_1_month)

                    showError(
                        binding.txtStartDateError,
                        binding.txtStartDate,
                        binding.txtMonth,
                        binding.txtYear
                    )
                    dialog.dismiss()
                    return@setOnClickListener
                }
            }

            apiStartDate = selectedStartDate
            currentContract.startDate = apiStartDate

            binding.txtYear.text = year
            binding.txtMonth.text = startMonthList[lastMonth].name

            if (!validateCurrentContractDoesNotOverlap(showPopup = true)) {
                dialog.dismiss()
                validationDone()
                return@setOnClickListener
            }

            dialog.dismiss()
            validationDone()
        }

        imvCross.setOnClickListener { dialog.dismiss() }
    }

    @Suppress("DEPRECATION") // SOFT_INPUT_ADJUST_RESIZE is deprecated but still the supported way here.
    internal fun Step4Activity.locationDialog(
        title: String,
        list: ArrayList<RolesResponse>,
        txtOldestChild: TextView
    ) {

        if (isChildAgeDialogBuilderInitialized && childAgeDialog.isShowing) {
            childAgeDialog.dismiss()
        }
        var selectedItem = 0
        // Wheel data, narrowed by the search box (Location & Nationality). Stays == `list` for the
        // other pickers and when the query is empty, so btnDone selection maths is unchanged.
        var searchPickerData: List<RolesResponse> = list
        // Work-location and employer-nationality both use the searchable full-height sheet.
        val isSearchablePicker = openDialog == "Location" || openDialog == "Nationality"
        childAgeDialogBuilder =
            androidx.appcompat.app.AlertDialog.Builder(this, R.style.dialog_theme)
        childAgeDialogBuilder.setCancelable(true)
        if (isSearchablePicker) {
            // NumberPicker wheel plus a search box on top — dedicated layout so the shared
            // dialog_number_picker.xml used by Family/District/Month/Year is left untouched.
            childAgeDialogBuilder.setView(R.layout.dialog_location_number_picker)
        }
        else if (openDialog != "Family" &&
            openDialog != "District" &&
            openDialog != "Location" &&
            openDialog != "Month" &&
            openDialog != "Year") {
            childAgeDialogBuilder.setView(R.layout.dialog_child_age)
        }else {
            childAgeDialogBuilder.setView(R.layout.dialog_number_picker)
        }
        childAgeDialog = childAgeDialogBuilder.create()
        childAgeDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        childAgeDialog.window?.setDimAmount(0F)
        childAgeDialog.setCanceledOnTouchOutside(true)
        childAgeDialog.show()
        val lp = WindowManager.LayoutParams()
        lp.copyFrom(childAgeDialog.window?.attributes)
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT
        childAgeDialog.window?.attributes = lp
        if (isSearchablePicker) {
            // Full-height sheet (reaches near the top of the screen). The wheel inside is laid out
            // with a flexible 0dp height, so ADJUST_RESIZE can shrink it to sit above the keyboard
            // instead of clipping the search box/wheel when typing. setDimAmount keeps the scrim.
            childAgeDialog.window?.apply {
                setDimAmount(0.3f)
                setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
                )
                attributes = attributes.apply {
                    width = WindowManager.LayoutParams.MATCH_PARENT
                    height = WindowManager.LayoutParams.MATCH_PARENT
                }
            }
        }
        // Hide the IME from the dialog's own window *before* it is dismissed (Location search field).
        // Hiding pre-dismiss — while the dialog window still owns the IME — avoids the race where the
        // keyboard would otherwise restore against the activity window and pop straight back up.
        // No-op for the other pickers, which have no search field.
        fun hideDialogKeyboardBeforeDismiss() {
            if (!isSearchablePicker) return
            val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                as android.view.inputmethod.InputMethodManager
            val token = childAgeDialog.currentFocus?.windowToken
                ?: childAgeDialog.window?.decorView?.windowToken
            imm.hideSoftInputFromWindow(token, 0)
        }
        childAgeDialog.setOnCancelListener { hideDialogKeyboardBeforeDismiss() }
        val imvCross = childAgeDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
        val btnDone = childAgeDialog.findViewById<EditText>(R.id.btnDone) as TextView


        if (openDialog == "Reason" || openDialog == "Language") {
            btnDone.visibility = View.GONE
        }else if(openDialog =="My role"){
            val btnLayout = childAgeDialog.findViewById<LinearLayout>(R.id.llBottomButton) as LinearLayout
            btnLayout.visibility = View.VISIBLE
        }
       // val btnNo = childAgeDialog.findViewById<EditText>(R.id.btnNo) as TextView
        if (openDialog != "Family"  && openDialog != "District" && openDialog != "Nationality" &&
            openDialog != "Location" && openDialog != "Month" && openDialog != "Year") {
            val recyclerView = childAgeDialog.findViewById<RecyclerView>(R.id.recyclerView) as RecyclerView
            linearLayoutManagerDialog = LinearLayoutManager(binding.root.context)
            recyclerView.layoutManager = linearLayoutManagerDialog
            adapterDialog =/* if (*//*currentLocationId == 2 && *//*openDialog == "Reason" ) {
                RecyclerViewAdapter(list, this, R.layout.item_dialog_contract_list_card)
            } else {*/
                RecyclerViewAdapter(list, this, R.layout.item_dialog_list_card)
        //    }
            recyclerView.adapter = adapterDialog
        }
        else {
            val numberPicker =
                childAgeDialog.findViewById<com.shawnlin.numberpicker.NumberPicker>(R.id.numberPicker) as com.shawnlin.numberpicker.NumberPicker
            numberPicker.minValue = 0
            numberPicker.setSelectedTypeface(ResourcesCompat.getFont(this, R.font.mabry_pro))
            numberPicker.typeface = ResourcesCompat.getFont(this, R.font.mabry_pro)
            numberPicker.textColor = getColor(R.color._898989)
            numberPicker.selectedTextColor = getColor(R.color.black)
            numberPicker.maxValue = list.size - 1
            when (openDialog) {
                "Location" -> {
                    numberPicker.value = lastLocation
                    selectedItem = lastLocation
                }
                "Nationality" -> {
                    numberPicker.value = lastNationality
                    selectedItem = lastNationality
                }
                "Family" -> {
                    numberPicker.value = lastFamily
                    selectedItem = lastFamily
                }
                "District" -> {
                    numberPicker.value = lastDistrict
                    selectedItem = lastDistrict
                }
                "Month"->{
                    numberPicker.value = lastMonth
                    selectedItem = lastMonth
                }
                "Year"->{
                    numberPicker.value = lastYear
                    selectedItem = lastYear
            }
            }
            val data = arrayOfNulls<String>(list.size)
            list.forEachIndexed { index, element ->
                data[index] = element.name
            }
            numberPicker.displayedValues = data
            numberPicker.wrapSelectorWheel = false
            if(openDialog=="Nationality"){
                numberPicker.wheelItemCount = 15
            }
            else if (openDialog == "Location") {
                // Full-height sheet — show more rows so the (often long) country list fills it.
                numberPicker.wheelItemCount = 15
            }
            else if (data.size > 5) {
                numberPicker.wheelItemCount = 10
            } else {
                numberPicker.wheelItemCount = data.size
            }
            numberPicker.setOnValueChangedListener { _, _, newVal ->
                selectedItem = newVal
            }
            if (isSearchablePicker) {
                // Scrolling the wheel means the user is done typing — drop the keyboard so the
                // full filtered list is visible.
                numberPicker.setOnScrollListener { _, scrollState ->
                    if (scrollState != com.shawnlin.numberpicker.NumberPicker.OnScrollListener.SCROLL_STATE_IDLE) {
                        val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                            as android.view.inputmethod.InputMethodManager
                        imm.hideSoftInputFromWindow(numberPicker.windowToken, 0)
                    }
                }
                val edtSearch = childAgeDialog.findViewById<EditText>(R.id.edtSearch)
                // Pressing the keyboard's Search action just dismisses the keyboard (results
                // already filter live as you type); the filtered wheel is then fully visible.
                edtSearch?.setOnEditorActionListener { _, actionId, _ ->
                    if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                        val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                            as android.view.inputmethod.InputMethodManager
                        imm.hideSoftInputFromWindow(edtSearch.windowToken, 0)
                        edtSearch.clearFocus()
                        true
                    } else {
                        false
                    }
                }
                edtSearch?.addTextChangedListener { editable ->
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
                    // Snap the wheel back to the first match after the data swap so the top result
                    // is shown for every keystroke (set value last so it isn't clobbered by resize).
                    numberPicker.value = 0
                    selectedItem = 0
                }
            }
        }
        if(openDialog=="My role") {

            txtOldestChild.text = roleList[lastRole].name

            txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
        }
        val tvAlertTitle =
            childAgeDialog.findViewById<EditText>(R.id.tvAlertTitle) as TextView
        tvAlertTitle.text = title

        imvCross.setOnClickListener {
            hideDialogKeyboardBeforeDismiss()
            childAgeDialog.dismiss()

        }
//        btnNo.setOnClickListener {
//            childAgeDialog.dismiss()
//
//        }
        btnDone.setOnClickListener {
            when (openDialog) {
             /*   "Language" -> {
                    if (languageMap.isNotEmpty()) {
                    lastLanguage = selectedItem

                    binding.txtErrorLanguage.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    var names = ""
                    for (value in languageMap) {
                        names = names + value.value + ", "
                        languageId = languageId + value.key + ","
                    }
                    if (names.isNotEmpty()) {
                        names = names.substring(0, names.length - 2)
                    }
                    if (languageId.isNotEmpty()) {
                        languageId = languageId.substring(0, languageId.length - 1)
                    }
                    binding.txtLanguageValue.text = names

                        binding.txtLanguageValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    }
                        else {
                            languageId = ""
                        binding.txtLanguageValue.text = ""
                            binding.txtLanguage.setBackgroundRes(R.drawable.edittext_bg_default)

                    }
                    if (isChildAgeDialogBuilderInitialized && childAgeDialog.isShowing) {
                        childAgeDialog.dismiss()
                    }
                  validationDone()
                }*/
                "Month" -> {
                    lastMonth = selectedItem
                    selectedMonth = startMonthList[lastMonth].name
                    txtOldestChild.text = selectedMonth
                    txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                }

                "Year" -> {
                    lastYear = selectedItem
                    selectedYear = startYearList[lastYear].name

                    binding.txtStartDateError.visibility = View.GONE

                    val yearInt = selectedYear.toInt()

                    startMonthList.clear()
                    startMonthList.addAll(getStartAllowedMonths(yearInt))

                    // clear only if invalid
                    val currentMonth = binding.txtMonth.text.toString()

                    val valid = startMonthList.any {
                        it.name == currentMonth
                    }

                    if (!valid) {
                        binding.txtMonth.text = ""
                        lastMonth =0
                    }
                    txtOldestChild.text = selectedYear
                    txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                }
                "Family" -> {
                    lastFamily = selectedItem
                    familyId = familyList[lastFamily].id
                    currentContract.family_size = familyId
                    binding.txtErrorFamily.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    txtOldestChild.text = familyList[lastFamily].name
                    txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    validationDone()
                }

                "Location" -> {
                    // selectedItem indexes the (possibly search-filtered) wheel; map back to the
                    // canonical locationList. Guard the empty/no-match case so we don't act on nothing.
                    if (searchPickerData.isEmpty()) return@setOnClickListener
                    val country = searchPickerData[selectedItem]
                    lastLocation = locationList.indexOf(country)
                    // work_country_id is the country_list id (string); keep work_country_id_val
                    // (locationIdInt) in sync since it is submitted alongside.
                    locationId = country.id.toString()
                    locationIdInt = country.id
                    locationCode = country.code ?: ""
                    currentContract.work_country_id = workCountryCodeName()
                    currentContract.work_country_id_val = locationIdInt
                    binding.txtErrorLocation.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    txtOldestChild.text = country.name
                    txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    if (locationCode != getString(R.string.hk_country_code)) {
                        // Non-HK (incl. Macau) — district not required. Macau is treated like any
                        // overseas location: no district (Peninsula/Cotai removed entirely).
                        districtId = 0
                        binding.txtDistrictValue.isClickable = false
                        binding.txtDistrictValue.isEnabled = false
                        binding.txtDistrictValue.text = resources.getString(R.string.n_a)
                        binding.txtErrorDistrict.visibility = View.GONE
                        binding.txtDistrictValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    } else {
                        // HK only — force a fresh district selection.
                        districtId = -1
                        binding.txtDistrictValue.text = ""
                        binding.txtDistrictValue.setBackgroundRes(R.drawable.editext_bg_default)
                        if (Utils.isNetworkAvailableWithoutMessage(this)) {
                            getDistrict(true)
                        }
                        binding.txtDistrictValue.isClickable = true
                        binding.txtDistrictValue.isEnabled = true
                    }
                    validationDone()
                }

                "My role" -> {
                    currentContract.experience_worker_role = myRoleId
                    myRoleId = roleList[lastRole].id
                    //   locationCode = roleList[lastLocation].name!!
                    binding.txtErrorLocation.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    txtOldestChild.text = roleList[lastRole].name
                    txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    if (lastRole == 0) {
                        myRoleId = 1
                        binding.txtMyRoleValue.text = getString(R.string.helper)
                        binding.txtMyRoleValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    } else {
                        myRoleId=2
                        binding.txtMyRoleValue.text = getString(R.string.driver)
                        binding.txtMyRoleValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                        isMainDuties =true
                        binding.txtDutiesError.visibility = View.GONE
                        dutiesIds.clear()
                        dutiesIds.add(13)
                        binding.imvCheck.visibility = View.VISIBLE
                    }
                }
                "District" -> {
                    lastDistrict = selectedItem
                    districtId = districtList[lastDistrict].id
                    currentContract.district_id = districtId
                    binding.txtErrorDistrict.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    txtOldestChild.text = districtList[lastDistrict].name
                    txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    validationDone()
                }

                "Nationality" -> {
                    // selectedItem indexes the (possibly search-filtered) wheel; map back to the
                    // canonical nationalityList. Guard the empty/no-match case.
                    if (searchPickerData.isEmpty()) return@setOnClickListener
                    val nationality = searchPickerData[selectedItem]
                    lastNationality = nationalityList.indexOf(nationality)
                    nationalityId = nationality.id
                    currentContract.employer_nationality = nationalityId
                    binding.txtErrorNationality.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    txtOldestChild.text = nationality.name
                    txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    validationDone()
                }
            }
            hideDialogKeyboardBeforeDismiss()
            childAgeDialog.dismiss()
        }
    }
