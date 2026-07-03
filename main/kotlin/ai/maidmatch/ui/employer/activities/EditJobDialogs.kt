package ai.maidmatch.ui.employer.activities

import ai.maidmatch.R
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.utils.Utils
import android.graphics.Color
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable

/**
 * The selection-dialog subsystem of [EditJobActivity] (the yes/no/consider three-option dialog, the
 * left/right type picker, their highlight helpers) plus the result handler for the multi-select /
 * picker dialogs. Extracted from the activity as extension functions to shrink the god class
 * (AN-27), mirroring the [ai.maidmatch.ui.worker.profile] / [EditJobLookupLists] pattern. Behaviour
 * is unchanged — bodies are relocated verbatim; [EditJobActivity.onDialogClick] keeps the thin
 * override (super call) and delegates its body to [handleDialogClick] here.
 */

internal fun EditJobActivity.open3OptionDialog(
    count: Int,
    txtOldestChild: TextView
) {
    val dialogView = inflateLocalizedView(this, R.layout.dialog_three_option)

    if (isThreeOptionDialogBuilderInitialized && threeOptionDialog.isShowing) {
        threeOptionDialog.dismiss()
    }
    threeOptionDialogBuilder =
        AlertDialog.Builder(this, R.style.dialog_theme)
    threeOptionDialogBuilder.setCancelable(true)
    threeOptionDialogBuilder.setView(dialogView)
    threeOptionDialog = threeOptionDialogBuilder.create()
    threeOptionDialog.window?.apply {
        setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        setDimAmount(0.5F) // Subtle dim effect for better UX
        setGravity(Gravity.BOTTOM)

        // Ensure the dialog is full height and fully visible
        val lp = attributes
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT
        attributes = lp

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            // Handle insets to prevent bottom navigation bar overlap
            decorView.setOnApplyWindowInsetsListener { view, insets ->
                val systemBars = insets.getInsets(WindowInsets.Type.systemBars())
                view.setPadding(0, 0, 0, systemBars.bottom) // Add padding for the bottom bar
                insets
            }
        }
    }
    threeOptionDialog.show()
    val lp = WindowManager.LayoutParams()
    lp.copyFrom(threeOptionDialog.window?.attributes)
    lp.width = WindowManager.LayoutParams.MATCH_PARENT
    lp.height = WindowManager.LayoutParams.MATCH_PARENT
    threeOptionDialog.window?.attributes = lp

    val imvCross = threeOptionDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
    val txtNewbornConsider =
        threeOptionDialog.findViewById<TextView>(R.id.txtNewbornConsider) as TextView
    val relativeLayout = threeOptionDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout
    val txtNewbornNo = threeOptionDialog.findViewById<TextView>(R.id.txtNewbornNo) as TextView
    val txtNewbornYes = threeOptionDialog.findViewById<TextView>(R.id.txtNewbornYes) as TextView
    val tvAlertTitle = threeOptionDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
    tvAlertTitle.text = ""
    selectYesNoConsider(count, txtNewbornYes, txtNewbornNo, txtNewbornConsider)
    imvCross.setOnClickListener {
        threeOptionDialog.dismiss()
    }
    relativeLayout.setOnClickListener {
        threeOptionDialog.dismiss()
    }
    txtNewbornYes.setOnClickListener {
        when (openDialog) {
            "RightCandidate" -> {
                request.higherSalary = 1
                binding.viewErrorRightCandidate.visibility = View.GONE
                binding.txtTitleRightCandidate.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }
            "Bonus" -> {
                request.salaryBonus = 1
                binding.viewErrorBonus.visibility = View.GONE
                binding.txtTitleBonus.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }
        }
        txtOldestChild.text = resources.getString(R.string.yes)
        threeOptionDialog.dismiss()
    }
    txtNewbornNo.setOnClickListener {
        when (openDialog) {
            "RightCandidate" -> {
                request.higherSalary = 0
                binding.viewErrorRightCandidate.visibility = View.GONE
                binding.txtTitleRightCandidate.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }

            "Bonus" -> {
                request.salaryBonus = 0
                binding.viewErrorBonus.visibility = View.GONE
                binding.txtTitleBonus.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }
            //                openDialog.equals("Holiday") -> {
            //                    request.holidayLeave = 2
            //                    binding.viewErrorHolidayLeave.visibility = View.GONE
            //                    binding.txtTitleHolidayLeave.setTextColor(
            //                        ContextCompat.getColor(
            //                            this,
            //                            R.color._898989
            //                        )
            //                    )
            //                }
        }
        txtOldestChild.text = resources.getString(R.string.no)
        threeOptionDialog.dismiss()
    }
    txtNewbornConsider.setOnClickListener {
        when (openDialog) {
            "RightCandidate" -> {
                request.higherSalary = 2
                binding.viewErrorRightCandidate.visibility = View.GONE
                binding.txtTitleRightCandidate.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }

            "Bonus" -> {
                request.salaryBonus = 2
                binding.viewErrorBonus.visibility = View.GONE
                binding.txtTitleBonus.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }
            //                openDialog.equals("Holiday") -> {
            //                    request.holidayLeave = 3
            //                    binding.viewErrorHolidayLeave.visibility = View.GONE
            //                    binding.txtTitleHolidayLeave.setTextColor(
            //                        ContextCompat.getColor(
            //                            this,
            //                            R.color._898989
            //                        )
            //                    )
            //                }
        }
        txtOldestChild.text = resources.getString(R.string.consider)
        threeOptionDialog.dismiss()
    }


}

internal fun EditJobActivity.openTypeSelection(
    title: String,
    list: ArrayList<RolesResponse>,
    txtOldestChild: TextView
) {
    val dialogView = inflateLocalizedView(this, R.layout.dialog_type_select)

    if (isSelectTypeDialogBuilderInitialized && selectTypeDialog.isShowing) {
        selectTypeDialog.dismiss()
    }
    selectTypeDialogBuilder =
        AlertDialog.Builder(this, R.style.dialog_theme)
    selectTypeDialogBuilder.setCancelable(true)
    selectTypeDialogBuilder.setView(dialogView)
    selectTypeDialog = selectTypeDialogBuilder.create()
    selectTypeDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
    selectTypeDialog.window?.setDimAmount(0F)
    selectTypeDialog.show()
    val lp = WindowManager.LayoutParams()
    lp.copyFrom(selectTypeDialog.window?.attributes)
    lp.width = WindowManager.LayoutParams.MATCH_PARENT
    lp.height = WindowManager.LayoutParams.MATCH_PARENT
    selectTypeDialog.window?.attributes = lp
    val imvCross = selectTypeDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
    val relativeLayout = selectTypeDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout
    val txtLeft = selectTypeDialog.findViewById<TextView>(R.id.txtLeft) as TextView
    val txtRight = selectTypeDialog.findViewById<TextView>(R.id.txtRight) as TextView
    val tvAlertTitle =
        selectTypeDialog.findViewById<EditText>(R.id.tvAlertTitle) as TextView
    tvAlertTitle.text = title
    txtLeft.text = list[0].name
    txtRight.text = list[1].name
    if (list[0].isSelect) {
        selectRole(0, txtLeft, txtRight)
    } else {
        selectRole(1, txtLeft, txtRight)
    }
    imvCross.setOnClickListener {
        selectTypeDialog.dismiss()
    }
    relativeLayout.setOnClickListener {
        selectTypeDialog.dismiss()
    }
    txtLeft.setOnClickListener {
        when (openDialog) {
            "Role" -> {
                request.roleId = list[0].id
                txtOldestChild.text = list[0].name
                binding.viewErrorRole.visibility = View.GONE
                binding.txtTitleRole.setTextColor(ContextCompat.getColor(this, R.color._898989))
                request.expectedSalary=null
                binding.txtSalary.text=""
                roleID = request.roleId!!
            }
            "Overseas" -> {
                request.overseasExp = 1
                txtOldestChild.text = list[0].name
                binding.viewErrorContract.visibility = View.GONE
                binding.txtTitleContract.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }
            "Coworker" -> {
                request.coworkerStatus = 1
                txtOldestChild.text = list[0].name
                binding.viewErrorCoworker.visibility = View.GONE
                binding.txtTitleCoworker.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }
        }
        txtOldestChild.text = list[0].name
        selectTypeDialog.dismiss()
    }
    txtRight.setOnClickListener {
        when (openDialog) {
            "Role" -> {
                request.roleId = list[1].id
                txtOldestChild.text = list[1].name
                binding.viewErrorRole.visibility = View.GONE
                binding.txtTitleRole.setTextColor(ContextCompat.getColor(this, R.color._898989))
                request.expectedSalary=null
                binding.txtSalary.text=""
                roleID = request.roleId!!
            }
            "Overseas" -> {
                request.overseasExp = 0
                txtOldestChild.text = list[1].name
                binding.viewErrorContract.visibility = View.GONE
                binding.txtTitleContract.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }
            "Coworker" -> {
                request.coworkerStatus = 0
                txtOldestChild.text = list[0].name
                binding.viewErrorCoworker.visibility = View.GONE
                binding.txtTitleCoworker.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }
        }
        txtOldestChild.text = list[1].name
        selectTypeDialog.dismiss()
    }
}


internal fun EditJobActivity.selectRole(role: Int, txtLeft: TextView, txtRight: TextView) {
    when (role) {
        0 -> {
            txtLeft.setTextColor(ContextCompat.getColor(this, R.color.black))
            txtRight.setTextColor(ContextCompat.getColor(this, R.color._898989))
            txtLeft.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
            txtRight.setBackgroundResource(0)
        }
        1 -> {
            txtRight.setTextColor(ContextCompat.getColor(this, R.color.black))
            txtLeft.setTextColor(ContextCompat.getColor(this, R.color._898989))
            txtRight.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
            txtLeft.setBackgroundResource(0)
        }
    }
}


internal fun EditJobActivity.selectYesNoConsider(
    status: Int,
    txtNewbornYes: TextView,
    txtNewbornNo: TextView,
    txtNewbornConsider: TextView
) {
    when (status) {
        1 -> {
            txtNewbornYes.setTextColor(ContextCompat.getColor(this, R.color.black))
            txtNewbornNo.setTextColor(ContextCompat.getColor(this, R.color._898989))
            txtNewbornConsider.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color._898989
                )
            )
            txtNewbornYes.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
            txtNewbornNo.setBackgroundResource(0)
            txtNewbornConsider.setBackgroundResource(0)
        }
        0 -> {
            txtNewbornNo.setTextColor(ContextCompat.getColor(this, R.color.black))
            txtNewbornYes.setTextColor(ContextCompat.getColor(this, R.color._898989))
            txtNewbornConsider.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color._898989
                )
            )
            txtNewbornNo.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
            txtNewbornYes.setBackgroundResource(0)
            txtNewbornConsider.setBackgroundResource(0)
        }
        2 -> {
            txtNewbornConsider.setTextColor(ContextCompat.getColor(this, R.color.black))
            txtNewbornNo.setTextColor(ContextCompat.getColor(this, R.color._898989))
            txtNewbornYes.setTextColor(ContextCompat.getColor(this, R.color._898989))
            txtNewbornConsider.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
            txtNewbornNo.setBackgroundResource(0)
            txtNewbornYes.setBackgroundResource(0)
        }
    }
}

internal fun EditJobActivity.handleDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
    if (isOk) {
        when (tag) {
            REQUEST_TAG_REASON -> {
                if (extraData.roleModel != null) {
                    request.flexibleStartDate = extraData.roleModel!!.id
                    binding.txtFlexibleDate.text = extraData.roleModel!!.name
                    binding.viewErrorFlexiDate.visibility = View.GONE
                    binding.txtTitleFlexiDate.setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color._898989
                        )
                    )
                    binding.txtTitleFlexiDate.setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color._898989
                        )
                    )
                }

            }
            REQUEST_TAG_NATIONALITY -> {
                if (extraData.listRoles!!.isNotEmpty()) {
                    request.helperNationality =
                        Utils.getIdsFromList(extraData.listRoles!!, true)
                    binding.txtNationality.text =
                        Utils.getCommaSeparatedName(extraData.listRoles!!)
                } else {
                    binding.txtNationality.text = ""
                    request.helperNationality = arrayListOf()
                }
                binding.viewErrorNationality.visibility = View.GONE
                binding.txtTitleNationality.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }
            REQUEST_TAG_SPEAK -> {
                if (extraData.listRoles!!.isNotEmpty()) {
                //    val otherSkills = Utils.getIdsList(request.other_skills!!)
                    request.spokenLanguage = Utils.getCommaSeparatedId(extraData.listRoles!!)
//                       val spokenLanguageArray:ArrayList<Int> = arrayListOf()
//                        for(item in extraData.listRoles!!) {
//                            spokenLanguageArray.add(item.id)
//                        }
//                        request.spokenLanguage =spokenLanguageArray

                    binding.txtShouldSpeak.text =
                        Utils.getCommaSeparatedName(extraData.listRoles!!)
                    binding.viewErrorSpeak.visibility = View.GONE
                    binding.txtTitleSpeak.setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color._898989
                        )
                    )
                } else {
                    binding.txtShouldSpeak.text = ""
                    request.spokenLanguage = null
                    binding.viewErrorSpeak.visibility = View.VISIBLE
                    binding.txtTitleSpeak.setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color._d72b27
                        )
                    )
                }
            }
            REQUEST_TAG_LOCATION -> {
                if (extraData.listRoles!!.isNotEmpty()) {
                    request.currentLocation = Utils.getIdsFromList(extraData.listRoles!!, true)
                    binding.txtCurrentLocation.text =
                        Utils.getCommaSeparatedName(extraData.listRoles!!)
                } else {
                    binding.txtCurrentLocation.text = ""
                    request.currentLocation = arrayListOf()
                }
                binding.viewErrorLocation.visibility = View.GONE
                binding.txtTitleLocation.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }
            REQUEST_TAG_CONTRACT_STATUS -> {
                if (extraData.roleModel != null) {
                    request.contractStatus = extraData.roleModel!!.id
                    binding.txtContactStatus.text = extraData.roleModel!!.name
                    binding.viewErrorContract.visibility = View.GONE
                } else {
                    binding.txtContactStatus.text = resources.getString(R.string.no_preference_)
                    request.contractStatus = 0

                }
            }
            REQUEST_TAG_SPECIAL_COURSE -> {
                if (extraData.listRoles!!.isNotEmpty()) {
                    request.specialCourse = Utils.getCommaSeparatedId(extraData.listRoles!!)
                    binding.txtCourse.text =
                        Utils.getCommaSeparatedName(extraData.listRoles!!)
                } else {
                    binding.txtCourse.text = resources.getString(R.string.no_preference_)
                    request.specialCourse = "0"
                }
                binding.viewErrorSpecialCourse.visibility = View.GONE
                binding.txtTitleSpecialCourse.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }
            REQUEST_TAG_MIN_EDUCATION -> {
                if (extraData.roleModel != null) {
                    request.education = extraData.roleModel!!.id
                    binding.txtMinEducation.text = extraData.roleModel!!.name
//                        if(request.education==3){
//                            binding.collegeNUniversityLayout.visibility = View.VISIBLE
//                            binding.collegeDashView.visibility = View.VISIBLE
//                        }else{
//                            binding.collegeNUniversityLayout.visibility = View.GONE
//                            binding.collegeDashView.visibility = View.GONE
//                        }
                } else {
                    binding.txtMinEducation.text = resources.getString(R.string.no_preference_)
                    request.education = 0
                }
                binding.viewErrorMinEducation.visibility = View.GONE
                binding.txtTitleMinEducation.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
            }
            REQUEST_TAG_EMPLOYER_NATIONALITY -> {
                if (extraData.roleModel != null) {
                    request.nationality = extraData.roleModel!!.id

                    binding.txtEmpNationality.text = extraData.roleModel!!.name
                    lastNationality = extraData.orientation
                    binding.viewErrorEmpNationality.visibility = View.GONE
                    binding.txtTitleEmpNationality.setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color._898989
                        )
                    )
                }
            }
            REQUEST_TAG_EMPLOYER_DISTRICT -> {
                if (extraData.roleModel != null) {
                    request.employerDistrict = extraData.roleModel!!.id
                    binding.txtDistrict.text = extraData.roleModel!!.name
                    lastDistrict = extraData.orientation
                    binding.viewErrorDistrict.visibility = View.GONE
                    binding.txtTitleDistrict.setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color._898989
                        )
                    )
                }
            }
            REQUEST_TAG_HELPER_ACCOMMODATION -> {
                if (extraData.roleModel != null) {
                    request.helperAccommodation = extraData.roleModel!!.id
                    binding.txtAccommodation.text = extraData.roleModel!!.name
                    binding.viewErrorAccommodation.visibility = View.GONE
                    binding.txtTitleAccommodation.setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color._898989
                        )
                    )
                }
            }
            REQUEST_TAG_DAY_OFF -> {
                if (extraData.roleModel != null) {
                    request.dayOff = extraData.roleModel!!.id
                    binding.txtDayOff.text = extraData.roleModel!!.name
                    binding.viewErrorDayOff.visibility = View.GONE
                    binding.txtTitleDayOff.setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color._898989
                        )
                    )

                }
            }
          /*  REQUEST_TAG_EDIT_SUCCESS -> {
              setResult(1001)
               finish()
                switchActivity(Intent(this, HomeActivityEmployer::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true))
                endAct(this)
                finish()
            }*/
        }
    }
}
