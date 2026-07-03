package ai.maidmatch.ui.employer.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentHomeBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.SideMenuModel
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.main.activities.AboutUsActivity
import ai.maidmatch.ui.main.activities.AddressActivity
import ai.maidmatch.ui.main.activities.MyAccountActivity
import ai.maidmatch.ui.worker.activities.CustomerFeedbackActivity
import ai.maidmatch.ui.worker.fragments.MySettingsFragment
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils.putStringDataInPreferences
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.SettingsMenuAction
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.recyclerview.widget.GridLayoutManager


@AndroidEntryPoint
class HomeFragmentEmployer : BaseFragment(), OnItemClickListener<SideMenuModel> {
    private lateinit var binding: FragmentHomeBinding
    private val navItemList: ArrayList<SideMenuModel> = ArrayList()
    lateinit var adapter: RecyclerViewAdapter<SideMenuModel>
    private lateinit var threeOptionDialog: androidx.appcompat.app.AlertDialog
    private lateinit var threeOptionDialogBuilder: androidx.appcompat.app.AlertDialog.Builder

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_home, container, false)
        FontManager.applyLocalizedFont(binding.root, requireContext())
  //     binding.editTextText.setText("https://maidmatch.ai/job-stage-details?page=interview&worker_id=YPylEXve&job_id=6qxnkpVn&employer_id=kOx6wVJQ")
        setUpNavigationItemList()
        return binding.root
    }
    override fun onResume() {
        super.onResume()
        (activity as HomeActivityEmployer).binding.toolbarLayout.ivHome.visibility = View.VISIBLE
        (activity as HomeActivityEmployer).binding.toolbarLayout.chatIconContainer.visibility = View.VISIBLE
        (activity as HomeActivityEmployer).binding.toolbarLayout.toolbarTitle.text = getString(R.string.home)

    }
    private fun setUpNavigationItemList() {
        navItemList.clear()

        navItemList.add(
            SideMenuModel(
               getString(R.string.services),"",
               R.drawable.ic_services,
                SettingsMenuAction.OurServices
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.qr_code),"",
                R.drawable.clarity_qr_code_line,
                SettingsMenuAction.Scan
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.feedback),"",
                R.drawable.feedback_star_new,
                SettingsMenuAction.Feedback
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.about_us),"",
                R.drawable.ic_info_new,
                SettingsMenuAction.AboutUs
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.my_account),"",
                R.drawable.ic_role_helper,
                SettingsMenuAction.MyAccount
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.address), "",
                R.drawable.ic_location,
              SettingsMenuAction.Address
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.language),"",
                R.drawable.ic_nav_language,
                SettingsMenuAction.Language
            )
        )

        navItemList.add(
            SideMenuModel(
               getString(R.string.settings), "",
                 R.drawable.setting_line,
                action = SettingsMenuAction.Settings
            )
        )

        adapter = RecyclerViewAdapter(navItemList, this, R.layout.item_side_menu)
        adapter.setHasStableIds(true)

        binding.navRecyclerView.layoutManager =
            GridLayoutManager(binding.navRecyclerView.context, 4)

        binding.navRecyclerView.adapter = adapter

    }


    override fun onItemClick(view: View, `object`: SideMenuModel) {
        when (`object`.name) {
            ContextCompat.getString(requireContext(), R.string.services) -> {
                openWebView(Constants.TERMS_CONDITIONS)
            }
            ContextCompat.getString(requireContext(), R.string.qr_code)-> {
                getReplaceFragment(
                    R.id.frame_container,
                    MyJobOfferQRCodeFragment(),
                    ContextCompat.getString(requireContext(), R.string.qr_code)
                )
            }
            ContextCompat.getString(requireContext(), R.string.my_account) -> {
                startActivity(Intent(requireContext(), MyAccountActivity::class.java))
                startAct(requireContext())
            }
            ContextCompat.getString(requireContext(), R.string.feedback) -> {
                startActivity(Intent(requireContext(), CustomerFeedbackActivity::class.java))
                startAct(requireContext())
            }
            ContextCompat.getString(requireContext(), R.string.about_us) ->  {
                startActivity(Intent(requireContext(), AboutUsActivity::class.java))
                startAct(requireContext())
            }
            ContextCompat.getString(requireContext(), R.string.language) ->  {
              open3OptionDialog()
              //  loadSelectedLanguage()
            }
            ContextCompat.getString(requireContext(), R.string.settings)  -> {
          /*      startActivity(Intent(requireContext(), MySettingsActivity::class.java))
                startAct(requireContext())*/
                getReplaceFragment(
                    R.id.frame_container,
                    MySettingsFragment(),
                    "settings"
                )
            }
            ContextCompat.getString(requireContext(), R.string.address)  -> {
                startActivity(Intent(requireContext(), AddressActivity::class.java))
                startAct(requireContext())
                }
        }
    }

    private fun open3OptionDialog() {
       // getLanguageListFromAPI()
       var selectedLanguage = 0

        if (this::threeOptionDialogBuilder.isInitialized && threeOptionDialog.isShowing) {
            threeOptionDialog.dismiss()
        }
        threeOptionDialogBuilder =
            androidx.appcompat.app.AlertDialog.Builder(requireContext(), R.style.dialog_theme)
        threeOptionDialogBuilder.setCancelable(true)
        threeOptionDialogBuilder.setView(R.layout.dialog_three_option)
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
        val imvCross = threeOptionDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
        val txtNewbornConsider =
            threeOptionDialog.findViewById<TextView>(R.id.txtNewbornConsider) as TextView
        val txtNewbornNo = threeOptionDialog.findViewById<TextView>(R.id.txtNewbornNo) as TextView
        val txtNewbornYes = threeOptionDialog.findViewById<TextView>(R.id.txtNewbornYes) as TextView
        val btnDone = threeOptionDialog.findViewById<TextView>(R.id.btnDone) as TextView
        val relativeLayout = threeOptionDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout


        btnDone.visibility = View.VISIBLE
        val tvAlertTitle =
            threeOptionDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
        tvAlertTitle.text =getString(R.string.speak_simple_chinease)
        txtNewbornYes.text = Constants.EN_TRADE
        txtNewbornNo.text = getString(R.string.i_speak_english)
        txtNewbornConsider.text = Constants.EN_SIMPLIFIED
        when (MaidMatchApp.LANGUAGE_CODE) {
            Constants.ENGLISH_CODE -> {
               selectedLanguage = 2
               selectYesNoConsider(selectedLanguage, txtNewbornYes, txtNewbornNo, txtNewbornConsider)
            }
            Constants.TRADITIONAL_CHINESE_CODE -> {
               selectedLanguage = 1
               selectYesNoConsider(selectedLanguage, txtNewbornYes, txtNewbornNo, txtNewbornConsider)
            }
            Constants.SIMPLIFIED_CHINESE_CODE -> {
                selectedLanguage = 3
                selectYesNoConsider(selectedLanguage, txtNewbornYes, txtNewbornNo, txtNewbornConsider)
            }
        }
        relativeLayout.setOnClickListener {
            threeOptionDialog.dismiss()
        }
        imvCross.setOnClickListener {
            threeOptionDialog.dismiss()
        }
        txtNewbornYes.setOnClickListener {
            selectedLanguage = 1
            selectYesNoConsider(selectedLanguage, txtNewbornYes, txtNewbornNo, txtNewbornConsider)
        }
        txtNewbornNo.setOnClickListener {
            selectedLanguage = 2
            selectYesNoConsider(selectedLanguage, txtNewbornYes, txtNewbornNo, txtNewbornConsider)
        }
        txtNewbornConsider.setOnClickListener {
            selectedLanguage = 3
            selectYesNoConsider(selectedLanguage, txtNewbornYes, txtNewbornNo, txtNewbornConsider)
        }
        btnDone.setOnClickListener {
            when (selectedLanguage) {
                1 -> {
                    MaidMatchApp.LANGUAGE_CODE = Constants.TRADITIONAL_CHINESE_CODE
                }
                2 -> {
                    MaidMatchApp.LANGUAGE_CODE = Constants.ENGLISH_CODE
                }
                3 -> {
                    MaidMatchApp.LANGUAGE_CODE = Constants.SIMPLIFIED_CHINESE_CODE
                }
            }
            putStringDataInPreferences(
                Constants.PREFERENCE_KEY_USER_LANGUAGE_CODE,
                MaidMatchApp.LANGUAGE_CODE,requireContext()
            )
            threeOptionDialog.dismiss()

            updateLocale(MaidMatchApp.LANGUAGE_CODE)
            requireActivity().recreate()

        }
    }


    private fun selectYesNoConsider(
        status: Int,
        txtNewbornYes: TextView,
        txtNewbornNo: TextView,
        txtNewbornConsider: TextView
    ) {
        when (status) {
            1 -> {
                txtNewbornYes.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
                txtNewbornNo.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
                txtNewbornConsider.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._898989
                    )
                )
                txtNewbornYes.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
                txtNewbornNo.setBackgroundResource(0)
                txtNewbornConsider.setBackgroundResource(0)
            }
            2 -> {
                txtNewbornNo.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
                txtNewbornYes.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
                txtNewbornConsider.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._898989
                    )
                )
                txtNewbornNo.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
                txtNewbornYes.setBackgroundResource(0)
                txtNewbornConsider.setBackgroundResource(0)
            }
            3 -> {
                txtNewbornConsider.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
                txtNewbornNo.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
                txtNewbornYes.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
                txtNewbornConsider.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
                txtNewbornNo.setBackgroundResource(0)
                txtNewbornYes.setBackgroundResource(0)
            }
        }
    }
}
