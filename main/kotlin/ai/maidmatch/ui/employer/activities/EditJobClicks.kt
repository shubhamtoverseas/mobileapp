package ai.maidmatch.ui.employer.activities

import ai.maidmatch.R
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.toSerializable
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.ui.dialogs.DialogMultiSelection
import ai.maidmatch.ui.dialogs.DialogNumberPicker
import ai.maidmatch.ui.dialogs.DialogSelection
import ai.maidmatch.ui.employer.activities.job.AddHouseSizeActivity
import ai.maidmatch.ui.employer.activities.job.HelperStartDateJobActivity
import ai.maidmatch.ui.employer.activities.job.MainDutyActivityEmployer
import ai.maidmatch.ui.employer.activities.job.SalaryJobActivity
import ai.maidmatch.ui.worker.activities.AddAnythingActivity
import ai.maidmatch.ui.worker.activities.MoreSkillsActivity
import ai.maidmatch.utils.Utils
import android.content.Intent
import android.view.View

/**
 * The click dispatch for [EditJobActivity] (every form row → its picker/dialog/sub-activity, plus
 * the Done validation+submit). Extracted from the activity as an extension function to shrink the
 * god class (AN-27); [EditJobActivity.onClick] keeps the thin override (super call) and delegates
 * here. Behaviour is unchanged — body relocated verbatim (the two `this@EditJobActivity` references
 * become the extension receiver `this`).
 */
internal fun EditJobActivity.handleClick(view: View?) {
    when (view?.id) {
        R.id.ivBack -> {
           finish()
        }
        R.id.role_layout -> {
            val roleList: ArrayList<RolesResponse> = arrayListOf()
            val roles = RolesResponse()
            roles.id = 1
            roles.name = resources.getString(R.string.helper)
            roleList.add(roles)
            val roles2 = RolesResponse()
            roles2.id = 2
            roles2.name = resources.getString(R.string.driver)
            roleList.add(roles2)
            for (item in roleList) {
                if (request.roleId == item.id) {
                    item.isSelect = true
                }
            }
            openDialog = "Role"
            openTypeSelection(
                resources.getString(R.string.role),
                roleList, binding.txtRoleValue
            )
        }
        R.id.expected_st_date_layout -> {

            val intent = Intent(this, HelperStartDateJobActivity::class.java).apply {
                withSerialized(Constants.INTENT_KEY_DATA, request)           // ✅ JSON string
                putExtra(Constants.INTENT_KEY_DATA_TWO, true)              // ✅ Boolean — OK
            }
            resultLauncher.launch(intent)

        }
        R.id.flexible_rel_lay -> {
            val ids: ArrayList<Int> = arrayListOf()
            ids.add(request.flexibleStartDate!!)
            Utils.markSelectedListItem(flexList, ids)
            val dialog = DialogSelection(
                this,
                REQUEST_TAG_REASON,
                flexList,
                getString(R.string.how_flexible_start_date)
            )
            dialog.show(supportFragmentManager, "")

        }
        R.id.lang_speak_layout -> {
            val ids: ArrayList<Int> = arrayListOf()
            ids.addAll(Utils.getIdsList(request.spokenLanguage!!.replace("[","").replace("]","")))
            Utils.resetListSelection(
                languageList)
            Utils.markSelectedListItem(languageList, ids)
            val myExtraData = MyExtraData()
            myExtraData.listRoles = languageList
            val dataInString = JsonUtil.instance.encodeToString(myExtraData.toSerializable())
            myExtraData.data = dataInString
            val dialog = DialogMultiSelection(
                this,
                REQUEST_TAG_SPEAK,
                myExtraData,
                getString(R.string.should_speak), R.layout.item_dialog_list_card
            )
            dialog.show(supportFragmentManager, "")
        }
        R.id.nationality_layout -> {
            val ids: ArrayList<Int> = arrayListOf()
            if (!request.helperNationality!!.equals("0")) {
                ids.addAll(request.helperNationality!!)
            }
            Utils.resetListSelection(nationalityList)
            Utils.markSelectedListItem(nationalityList, ids)
            val myExtraData = MyExtraData()
            myExtraData.listRoles = nationalityList
            val dataInString = JsonUtil.instance.encodeToString(myExtraData.toSerializable())
            myExtraData.data = dataInString
            val dialog = DialogMultiSelection(
                this,
                REQUEST_TAG_NATIONALITY,
                myExtraData,
                getString(R.string.helper_nationality_), R.layout.item_dialog_list_card
            )
            dialog.show(supportFragmentManager, "")
        }
        R.id.worker_cur_loc_layout -> {
                val ids: ArrayList<Int> = arrayListOf()
                if(request.currentLocation!=null && request.currentLocation!!.isNotEmpty()) {
                    if (!request.currentLocation!!.equals("0")) {
                        ids.addAll(request.currentLocation!!)
                    }
                }
                Utils.resetListSelection(locationList)
                Utils.markSelectedListItem(locationList, ids)
                val myExtraData = MyExtraData()
                myExtraData.listRoles = locationList
            val dataInString = JsonUtil.instance.encodeToString(myExtraData.toSerializable())
                myExtraData.data = dataInString
                val dialog = DialogMultiSelection(
                    this,
                    REQUEST_TAG_LOCATION,
                    myExtraData,
                    getString(R.string.current_location), R.layout.item_dialog_list_card
                )
                dialog.show(supportFragmentManager, "")

        }
        R.id.overseas_exp_layout -> {
            val roleList: ArrayList<RolesResponse> = arrayListOf()
            val roles = RolesResponse()
            roles.id = 1
            roles.name = resources.getString(R.string.yes)
            roleList.add(roles)
            val roles2 = RolesResponse()
            roles2.id = 2
            roles2.name = resources.getString(R.string.no)
            roleList.add(roles2)
            if (request.overseasExp==1) {
                roleList[0].isSelect = true
            } else {
                roleList[1].isSelect = true
            }
            openDialog = "Overseas"
            openTypeSelection(
                resources.getString(R.string.overseas_experience_),
                roleList, binding.txtOverseas
            )
        }
        R.id.contract_status_layout -> {

            val ids: ArrayList<Int> = arrayListOf()
            ids.addAll(listOf(request.contractStatus!!))
         //     // Log.e(TAG, "contract status>> "+ids[0])
            Utils.resetListSelection(contractStatusList)
            Utils.markSelectedListItem(contractStatusList, ids)
            val myExtraData = MyExtraData()
            myExtraData.listRoles = contractStatusList
            val dataInString = JsonUtil.instance.encodeToString(myExtraData.toSerializable())
            myExtraData.data = dataInString
            val dialog = DialogSelection(
                this,
                REQUEST_TAG_CONTRACT_STATUS,
                contractStatusList,
                getString(R.string.contract_status)
            )
            dialog.show(supportFragmentManager, "")

        }


        R.id.main_duties_layout -> {
            resultLauncher.launch(
                Intent(
                    this,
                    Step2ActivityEmployer::class.java
                ).putExtra(Constants.INTENT_KEY_DATA_FIVE,roleID)
                    .withSerialized(Constants.INTENT_KEY_DATA_FOUR,mainDuties)
                    .putExtra(Constants.INTENT_KEY_DATA_THREE, true)
            )
            startAct(this)

        }
        R.id.cooking_layout -> {
            resultLauncher.launch(
                Intent(
                    this,
                    MoreSkillsActivity::class.java
                ).putExtra(Constants.INTENT_KEY_DATA_FIVE,true)
                    .withSerialized(Constants.INTENT_KEY_DATA_TWO,cookingSkills)

            )
            startAct(this)

        }
        R.id.other_resp_layout -> {
            resultLauncher.launch(Intent(this, MainDutyActivityEmployer::class.java)
                    .withSerialized(Constants.INTENT_KEY_DATA, mainDuties)
                    .withSerialized(Constants.INTENT_KEY_DATA_TWO, otherResponsibilities))
            startAct(this)

        }
        R.id.special_course_layout -> {
            if (request.specialCourse != null){
            val ids: ArrayList<Int> = arrayListOf()
            ids.addAll(Utils.getIdsList(request.specialCourse!!))
            Utils.resetListSelection(courseList)
            Utils.markSelectedListItem(courseList, ids)
            }
            val myExtraData = MyExtraData()
            myExtraData.listRoles = courseList
            val dataInString = JsonUtil.instance.encodeToString(myExtraData.toSerializable())
            myExtraData.data = dataInString
            val dialog = DialogMultiSelection(
                this,
                REQUEST_TAG_SPECIAL_COURSE,
                myExtraData,
                getString(R.string.special_course),
                R.layout.item_dialog_contract_list_card
            )
            dialog.show(supportFragmentManager, "")
        }
        R.id.min_education_layout -> {
            val ids: ArrayList<Int> = arrayListOf()
            ids.addAll(listOf(request.education!!))

            Utils.resetListSelection(educationList)
            Utils.markSelectedListItem(educationList, ids)
            val myExtraData = MyExtraData()
            myExtraData.listRoles = educationList
            val dataInString = JsonUtil.instance.encodeToString(myExtraData.toSerializable())
            myExtraData.data = dataInString
            val dialog = DialogSelection(
                this,
                REQUEST_TAG_MIN_EDUCATION,
                educationList,
                getString(R.string.minumum_education)
            )
            dialog.show(supportFragmentManager, "")

        }
        R.id.emp_nationality_layout -> {
            if(request.nationality!=null){
            val ids: ArrayList<Int> = arrayListOf()
            ids.add(request.nationality!!)
            Utils.resetListSelection(empNationalityList)
            Utils.markSelectedListItem(empNationalityList, ids)
                }
            val dialog = DialogNumberPicker(
                this,
                REQUEST_TAG_EMPLOYER_NATIONALITY,
                empNationalityList,
                "Nationality",lastNationality
            )
            dialog.show(supportFragmentManager, "")

        }
        R.id.district_layout -> {
            val ids: ArrayList<Int> = arrayListOf()
            if (request.employerDistrict != null) {
                ids.add(request.employerDistrict!!)
            }
            Utils.resetListSelection(districtList)
            Utils.markSelectedListItem(districtList, ids)
            val dialog = DialogNumberPicker(
                this,
                REQUEST_TAG_EMPLOYER_DISTRICT,
                districtList,
                getString(R.string.district),lastDistrict
            )
            dialog.show(supportFragmentManager, "")

        }
        R.id.house_size_layout -> {
            resultLauncher.launch(
                Intent(
                    this,
                    AddHouseSizeActivity::class.java
                ).putExtra(Constants.INTENT_KEY_DATA, request.houseSize)
            )
            startAct(this)

        }
        R.id.helper_accod_layout -> {

            if(accommodationList.isNotEmpty()){
            val ids: ArrayList<Int> = arrayListOf()
            if(request.helperAccommodation!=null) {
                ids.add(request.helperAccommodation!!)
            }
            Utils.resetListSelection(accommodationList)
            Utils.markSelectedListItem(accommodationList, ids)
            val dialog = DialogSelection(
                this,
                REQUEST_TAG_HELPER_ACCOMMODATION,
                accommodationList,
                getString(R.string.helper_accomodation)
            )
            dialog.show(supportFragmentManager, "")

                }
        }
        R.id.co_worker_layout -> {
            val roleList: ArrayList<RolesResponse> = arrayListOf()
            val roles = RolesResponse()
            roles.id = 1
            roles.name = resources.getString(R.string.yes)
            roleList.add(roles)
            val roles2 = RolesResponse()
            roles2.id = 0
            roles2.name = resources.getString(R.string.no)
            roleList.add(roles2)
            for (item in roleList) {
                if (request.coworkerStatus == item.id) {
                    item.isSelect = true
                }
            }
            openDialog = "Coworker"
            openTypeSelection(
                resources.getString(R.string.co_worker),
                roleList, binding.txtCoworker
            )

        }
        R.id.day_off_layout -> {
            if(request.dayOff!=null) {
                val ids: ArrayList<Int> = arrayListOf()
                ids.add(request.dayOff!!)
                Utils.resetListSelection(dayOffList)
                Utils.markSelectedListItem(dayOffList, ids)
            }
            val dialog = DialogSelection(
                this,
                REQUEST_TAG_DAY_OFF,
                dayOffList,
                getString(R.string.day_off)
            )
            dialog.show(supportFragmentManager, "")

        }
        R.id.expected_sal_layout -> {

            val intent = Intent(this, SalaryJobActivity::class.java).apply {
                withSerialized(Constants.INTENT_KEY_DATA, request)           // ✅ JSON string
            }
            resultLauncher.launch(intent)

        }
        R.id.offer_high_sal_layout -> {
            openDialog = "RightCandidate"
            open3OptionDialog(
                request.higherSalary!!, binding.txtRightCandidate
            )

        }
        R.id.offer_perf_bonus_layout -> {
            openDialog = "Bonus"
            open3OptionDialog(
                request.salaryBonus!!, binding.txtBonus
            )

        }
        R.id.anything_layout -> {
            var about = ""
            if (!request.aboutMe.isNullOrEmpty()) {
                about = request.aboutMe!!
            }
            resultLauncher.launch(
                Intent(
                    this,
                    AddAnythingActivity::class.java
                ).putExtra(Constants.INTENT_KEY_DATA, about)
                    .putExtra(Constants.INTENT_KEY_DATA_TWO, true)
                    .putExtra(Constants.INTENT_KEY_DATA_THREE, binding.txtTitleAnything.text.toString())
            )
            startAct(this)

        }
        R.id.tvRight -> {
            if(checkBasicFields()){
                // all validated and call Edit Job API
                if (Utils.isNetworkAvailableWithoutMessage(this)) {

                    if (fromReactivate) {

                        if(status==2){
                            request.type = "EXTEND_JOB_OFFER"
                        }else{
                            isReactivate = true
                            request.type = "REACTIVE_JOB_OFFER"
                        }
                        request.isClosedActive = status
                        request.allFields = 1
                    } else {
                        request.allFields = 1
                        request.type = "EDIT_JOB_OFFER"
                    }
                    apiEditJob(request)
                } else {
                    internetDialogShow()
                }
            }
        }
    }
}
