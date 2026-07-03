package ai.maidmatch.ui.worker.activities

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.utils.setBackgroundRes
import android.graphics.Color
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.shawnlin.numberpicker.NumberPicker

/**
 * The shared picker dialog for [AddNewExperienceActivity] (Location / Nationality / Family /
 * District / Month / Year / Reason / Language / Role), extracted from the activity (AN-27 god-class
 * trim). `internal` extension function so call sites are unchanged; the recycler-item selection
 * handling stays in the activity's `onItemClick` override, which shares the same `internal` dialog
 * state. The `lateinit ::isInitialized` check is delegated to [AddNewExperienceActivity.dismissOpenDialog]
 * because that check is only legal lexically inside the class.
 */
@Suppress("DEPRECATION") // SOFT_INPUT_ADJUST_RESIZE is deprecated but still the supported way here.
internal fun AddNewExperienceActivity.locationDialog(
    title: String,
    list: ArrayList<RolesResponse>,
    txtOldestChild: TextView
) {
    dismissOpenDialog()
    var selectedItem = 0
    // Wheel data, narrowed by the search box (Location & Nationality). Stays == `list` for the
    // other pickers and when the query is empty, so btnDone selection maths is unchanged there.
    var searchPickerData: List<RolesResponse> = list
    // Work-location and employer-nationality both use the searchable full-height sheet.
    val isSearchablePicker = openDialog == "Location" || openDialog == "Nationality"
    val dialogDistView = inflateLocalizedView(this, R.layout.dialog_child_age)
    val dialogNumberView = inflateLocalizedView(this, R.layout.dialog_number_picker)

    childAgeDialogBuilder = androidx.appcompat.app.AlertDialog.Builder(this, R.style.dialog_theme)
    childAgeDialogBuilder.setCancelable(true)

    if (isSearchablePicker) {
        // Same NumberPicker wheel, plus a search box on top — its own layout so the shared
        // dialog_number_picker.xml (Family/District/Month/Year) is left untouched.
        childAgeDialogBuilder.setView(inflateLocalizedView(this, R.layout.dialog_location_number_picker))
    } else if (openDialog != "Family" && openDialog != "District" &&
        openDialog != "Month" &&
        openDialog != "Year"
    ) {
        childAgeDialogBuilder.setView(dialogDistView)
    } else {
        childAgeDialogBuilder.setView(dialogNumberView)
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
        // Full-height sheet (reaches near the top of the screen). The wheel inside is laid out with
        // a flexible 0dp height, so ADJUST_RESIZE can shrink it to sit above the keyboard instead
        // of clipping the search box/wheel when typing. setDimAmount keeps the screen scrim.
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
    // keyboard would otherwise restore against the activity window and pop straight back up. Routed
    // through every close path: the X / Done / cancel buttons below, plus back & touch-outside via
    // the cancel listener. No-op for the other pickers, which have no search field.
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
    val btnDone = childAgeDialog.findViewById<TextView>(R.id.btnDone) as TextView
    val relativeLayout = childAgeDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout

    if (openDialog == "Reason" || openDialog == "Language") {
        btnDone.visibility = View.GONE
    } else if (openDialog == "Role") {
        val btnLayout = childAgeDialog.findViewById<LinearLayout>(R.id.llBottomButton) as LinearLayout
        btnLayout.visibility = View.VISIBLE
    }/*else if (openDialog != "Family" && openDialog != "District"  && openDialog != "Location") {
            val btnLayout = childAgeDialog.findViewById<LinearLayout>(R.id.llBottomButton) as LinearLayout
            btnLayout.visibility = View.VISIBLE
        }*/
    val btnNo = childAgeDialog.findViewById<TextView>(R.id.btnNo) as TextView
    if (openDialog != "Family" && openDialog != "District" && openDialog != "Nationality" && openDialog != "Location" && openDialog != "Month" && openDialog != "Year") {
        val recyclerView = childAgeDialog.findViewById<RecyclerView>(R.id.recyclerView) as RecyclerView
        linearLayoutManagerDialog = LinearLayoutManager(binding.root.context)
        recyclerView.layoutManager = linearLayoutManagerDialog
        adapterDialog = /*if (openDialog == "Reason") {
                RecyclerViewAdapter(list, this, R.layout.item_dialog_contract_list_card)
            } else {*/
            RecyclerViewAdapter(list, this, R.layout.item_dialog_list_card)
        //      }

        recyclerView.adapter = adapterDialog
    } else {
        val numberPicker = childAgeDialog.findViewById<NumberPicker>(R.id.numberPicker) as NumberPicker
        // Size the wheel and populate its labels BEFORE selecting a value, and clamp the restored
        // index into range. Previously the value was set before displayedValues, and a stale
        // last-index (e.g. after switching work location to a country with a different/empty district
        // list, then back to HK) could land outside the new list — leaving the District wheel in a
        // broken state. (AN — district dropdown misbehaving after re-selecting HK.)
        numberPicker.minValue = 0
        numberPicker.maxValue = (list.size - 1).coerceAtLeast(0)
        val data = arrayOfNulls<String>(list.size)
        list.forEachIndexed { index, element ->
            data[index] = element.name
        }
        numberPicker.displayedValues = data
        numberPicker.setSelectedTypeface(ResourcesCompat.getFont(this, R.font.mabry_pro))
        numberPicker.typeface = ResourcesCompat.getFont(this, R.font.mabry_pro)
        numberPicker.textColor = getColor(R.color._898989)
        numberPicker.selectedTextColor = getColor(R.color.black)
        // (Macau no longer has a district picker — district is HK-only — so the former
        // Macau-specific wheel-height tweak here was dead and has been removed.)
        selectedItem = when (openDialog) {
            "Location" -> lastLocation
            "Nationality" -> lastNationality
            "Family" -> lastFamily
            "District" -> lastDistrict
            "Month" -> lastMonth
            "Year" -> lastYear
            else -> selectedItem
        }.coerceIn(0, (list.size - 1).coerceAtLeast(0))
        numberPicker.value = selectedItem
        numberPicker.wrapSelectorWheel = false
        if (openDialog == "Nationality") {
            numberPicker.wheelItemCount = 15
        } else if (openDialog == "Location") {
            // Full-height sheet — show more rows at once so the (often long) country list fills it.
            numberPicker.wheelItemCount = 15
        } else if (data.size > 5) {
            numberPicker.wheelItemCount = 10
        } else {
            numberPicker.wheelItemCount = data.size
        }
        numberPicker.setOnValueChangedListener { _, _, newVal ->
            selectedItem = newVal
        }
        if (isSearchablePicker) {
            // Scrolling the wheel means the user is done typing — drop the keyboard so the full
            // filtered list is visible.
            numberPicker.setOnScrollListener { _, scrollState ->
                if (scrollState != NumberPicker.OnScrollListener.SCROLL_STATE_IDLE) {
                    val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                        as android.view.inputmethod.InputMethodManager
                    imm.hideSoftInputFromWindow(numberPicker.windowToken, 0)
                }
            }
            val edtSearch = childAgeDialog.findViewById<EditText>(R.id.edtSearch)
            // Pressing the keyboard's Search action just dismisses the keyboard (results already
            // filter live as you type); the filtered wheel is then fully visible.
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
                // Snap the wheel back to the first match after the data swap so the top result is
                // shown for every keystroke (set value last so it isn't clobbered by the resize).
                numberPicker.value = 0
                selectedItem = 0
                val hasResults = searchPickerData.isNotEmpty()
                btnDone.isEnabled = hasResults
                btnDone.alpha = if (hasResults) 1f else 0.5f
            }
        }
    }
    if (openDialog == "Role") {
        txtOldestChild.text = roleList[lastRole].name
        txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_bg)
    }
    val tvAlertTitle =
        childAgeDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
    tvAlertTitle.text = title
    relativeLayout.setOnClickListener {
        hideDialogKeyboardBeforeDismiss()
        childAgeDialog.dismiss()

    }
    imvCross.setOnClickListener {
        hideDialogKeyboardBeforeDismiss()
        childAgeDialog.dismiss()

    }
    btnNo.setOnClickListener {
        hideDialogKeyboardBeforeDismiss()
        childAgeDialog.dismiss()

    }
    btnDone.setOnClickListener {
        when (openDialog) {
            "Family" -> {
                lastFamily = selectedItem
                familyId = familyList[lastFamily].id
                binding.txtErrorFamily.visibility = View.GONE
                binding.txtErrorNext.visibility = View.GONE
                txtOldestChild.text = familyList[lastFamily].name
                txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                validationDone()
            }
            "Role" -> {
                myRoleId = roleList[lastRole].id
                binding.txtErrorLocation.visibility = View.GONE
                binding.txtErrorNext.visibility = View.GONE
                txtOldestChild.text = roleList[lastRole].name
                txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                if (lastRole == 0) {
                    myRoleId = 1
                    binding.txtMyRoleValue.text = getString(R.string.helper)
                    binding.txtMyRoleValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    isMainDuties = false
                    dutiesIds.clear()
                    binding.imvCheck.visibility = View.GONE

                } else {
                    myRoleId = 2
                    binding.txtMyRoleValue.text = getString(R.string.driver)
                    binding.txtMyRoleValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    isMainDuties = true
                    binding.txtDutiesError.visibility = View.GONE
                    dutiesIds.clear()
                    dutiesIds.add(13)
                    binding.imvCheck.visibility = View.VISIBLE
                }
            }
            "District" -> {
                lastDistrict = selectedItem
                districtId = districtList[lastDistrict].id
                binding.txtErrorDistrict.visibility = View.GONE
                binding.txtErrorNext.visibility = View.GONE
                txtOldestChild.text = districtList[lastDistrict].name
                txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                validationDone()
                if (!newExperience && fromProfile && expCount == 2 && isLocalWorker()) {
                    disableMoveToContractBtn(true)
                }
            }

            "Nationality" -> {
                // selectedItem indexes the (possibly search-filtered) wheel; map back to the
                // canonical nationalityList. Guard the empty/no-match case.
                if (searchPickerData.isEmpty()) return@setOnClickListener
                val nationality = searchPickerData[selectedItem]
                lastNationality = nationalityList.indexOf(nationality)
                nationalityId = nationality.id
                binding.txtErrorNationality.visibility = View.GONE
                binding.txtErrorNext.visibility = View.GONE
                txtOldestChild.text = nationality.name
                txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                validationDone()
            }

            "Location" -> {
                // selectedItem now indexes the (possibly search-filtered) wheel data; map back to the
                // canonical locationList. Guard the empty/no-match case so we don't dismiss on nothing.
                if (searchPickerData.isEmpty()) {
                    return@setOnClickListener
                }
                val country = searchPickerData[selectedItem]
                lastLocation = locationList.indexOf(country)
                // work_country_id is the country_list id (string), matching Step4's contract.
                locationId = country.id.toString()
                locationCode = country.code ?: ""
                binding.txtErrorLocation.visibility = View.GONE
                binding.txtErrorNext.visibility = View.GONE
                txtOldestChild.text = country.name
                onWorkLocationSelected()
                validationDone()
            }

 /*           "Language" -> {
                if (languageMap.isNotEmpty()) {
                    binding.txtErrorLanuage.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    var names = ""
                    languageId = ""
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

                    binding.txtLanguageValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                    validationDone()
                }
                else {
                    languageId = ""
                    binding.txtLanguageValue.text = ""
                    binding.txtLanguage.setBackgroundRes(R.drawable.editext_bg_default)
                }
                if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                    childAgeDialog.dismiss()
                }
            }*/
        }
        hideDialogKeyboardBeforeDismiss()
        childAgeDialog.dismiss()
    }
}
