package ai.maidmatch.ui.worker.fragments
import dagger.hilt.android.AndroidEntryPoint



import ai.maidmatch.BuildConfig
import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentMySettingsBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.SideMenuModel
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.main.activities.LanguageSelectActivity
import ai.maidmatch.ui.main.activities.NotificationActivity
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.DataStoreUtils.getIntDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.getStringDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.putBooleanDataInPreferences
import ai.maidmatch.`object`.DataStoreUtils.putIntDataInPreferences
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.LocaleUtils
import ai.maidmatch.utils.SettingsMenuAction
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.facebook.login.LoginManager
import com.lokalise.sdk.Lokalise

@AndroidEntryPoint
class MySettingsFragment :
    BaseFragment(),
    OnItemClickListener<SideMenuModel> {

    private lateinit var binding: FragmentMySettingsBinding
    private lateinit var userModel: UserViewModel
    private val navItemList = ArrayList<SideMenuModel>()
    private lateinit var adapter: RecyclerViewAdapter<SideMenuModel>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        binding = DataBindingUtil.inflate(
            inflater,
            R.layout.fragment_my_settings,
            container,
            false
        )

        FontManager.applyLocalizedFont(binding.root, requireContext())

        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)

        setUpToolBar()
        setupListWithAdapter()
        binding.appClearCacheTxt.setOnClickListener{
            expCount = 0
            AddNewExperienceActivity.isAddNewExp = false
            Utils.putFirstTimeRun(requireContext(), -1)

            apiLogout(true)
            putBooleanDataInPreferences(Constants.PREFERENCE_KEY_FROM_SIGNUP, true,requireContext())
            DataStoreUtils.clearUserSession(requireContext())
            Utils.removeAllNotifications(requireContext())
            putIntDataInPreferences(
                Constants.PREFERENCE_KEY_USER_IS_GOOGLE_CONNECTED,
                0,
                requireContext()
            )

            startActivity(
                Intent(requireActivity(), LanguageSelectActivity::class.java))
            startAct(requireContext())

        }
        return binding.root
    }

    /* --------------------------------------------------- */
    /* TOOLBAR */
    /* --------------------------------------------------- */
    override fun onResume() {
        super.onResume()
        if(activity is HomeActivityEmployer) {
            (activity as? HomeActivityEmployer)?.showBackOnToolbar(true)
        }else{
            (activity as? HomeActivity)?.showBackOnToolbar(true)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if(activity is HomeActivityEmployer) {
            (activity as? HomeActivityEmployer)?.showBackOnToolbar(false)
        }else{
            (activity as? HomeActivity)?.showBackOnToolbar(false)
        }
    }
    private fun setUpToolBar() {
        if(activity is HomeActivity){
            (activity as HomeActivity).binding.toolbarLayout.ivHome.visibility = View.VISIBLE
            (activity as HomeActivity).binding.toolbarLayout.chatIconContainer.visibility = View.GONE
            (activity as HomeActivity).binding.toolbarLayout.toolbarTitle.text = getString(R.string.settings)
        }else if (activity is HomeActivityEmployer){
            (activity as HomeActivityEmployer).binding.toolbarLayout.ivHome.visibility = View.VISIBLE
            (activity as HomeActivityEmployer).binding.toolbarLayout.chatIconContainer.visibility = View.GONE
            (activity as HomeActivityEmployer).binding.toolbarLayout.toolbarTitle.text = getString(R.string.settings)
        }
    }

    /* --------------------------------------------------- */
    /* MENU */
    /* --------------------------------------------------- */

    private fun setupListWithAdapter() {
        navItemList.clear()

        binding.appVersion.text = buildString {
        append("v")
        append(BuildConfig.VERSION_NAME)
    }

        navItemList.add(
            SideMenuModel(
                getString(R.string.notifications),
                "",
                R.drawable.ic_setting_notification,
                SettingsMenuAction.Notifications
            )
        )

        if (getIntDataFromPreferences(
                Constants.PREFERENCE_KEY_USER_ROLE,
                requireContext()
            ) == Constants.HELPER
        ) {
            navItemList.add(
                SideMenuModel(
                    getString(R.string.language),
                    "",
                    R.drawable.filter_active_language,
                    SettingsMenuAction.Language
                )
            )
        }

        navItemList.add(
            SideMenuModel(
                getString(R.string.logout),
                "",
                R.drawable.ic_setting_logout,
                SettingsMenuAction.Logout
            )
        )

        adapter = RecyclerViewAdapter(navItemList, this, R.layout.item_side_menu_employer)
        adapter.setHasStableIds(true)
        binding.navRecyclerView.adapter = adapter
    }

    /* --------------------------------------------------- */
    /* ITEM CLICK */
    /* --------------------------------------------------- */

    override fun onItemClick(view: View, `object`: SideMenuModel) {
        when (`object`.action) {

            SettingsMenuAction.Notifications -> {
                startActivity(Intent(requireContext(), NotificationActivity::class.java))
            }

            SettingsMenuAction.Language -> openLanguageDialog()

            SettingsMenuAction.Logout -> {
                yesNoOnInfo(
                    "",
                    getString(R.string.you_want_to_logout),
                    getString(R.string.no),
                    getString(R.string.yes),
                    this,
                    1003
                )
            }

            else -> Unit
        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == 1003) {
            apiLogout(false)
        }
    }

    /* --------------------------------------------------- */
    /* LOGOUT */
    /* --------------------------------------------------- */

    private fun apiLogout(isReset:Boolean) {
        val requestBuilder = RequestBuilder()
        requestBuilder.deviceToken =
            getStringDataFromPreferences(Constants.PREFERENCE_KEY_DEVICE_TOKEN,requireContext())
        userModel.logoutAPI(requireActivity(),requestBuilder).observeResource(this, owner = viewLifecycleOwner) {
            if (it.data?.status == true) {
                        if(!isReset) {
                            resetAppOrLogoutData()
                        }
                    } else {
                        onInfo(it.data?.message ?: "")
                    }
        }
    }

    private fun resetAppOrLogoutData() {
        expCount = 0
        AddNewExperienceActivity.isAddNewExp = false

        DataStoreUtils.clearUserSession(requireContext())
        Utils.removeAllNotifications(requireContext())
        putIntDataInPreferences(
            Constants.PREFERENCE_KEY_USER_IS_GOOGLE_CONNECTED,
            0,
            requireContext()
        )

        when (getStringDataFromPreferences(
            Constants.PREFERENCE_KEY_USER_LOGIN_TYPE,
            requireContext()
        )) {
            "google" -> googleAuthLogout()
            "app" -> goToLogin()
            else -> {
                LoginManager.getInstance().logOut()
                goToLogin()
            }
        }
    }

    /* --------------------------------------------------- */
    /* LANGUAGE */
    /* --------------------------------------------------- */

    private fun openLanguageDialog() {
        val dialog = AlertDialog.Builder(requireContext(), R.style.dialog_theme)
            .setView(R.layout.dialog_type_select)
            .setCancelable(true)
            .create()

        dialog.window?.apply {
            setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            setDimAmount(0.5f)
            setGravity(Gravity.BOTTOM)
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
        }

        dialog.show()

        val txtEnglish = dialog.findViewById<TextView>(R.id.txtLeft)!!
        val txtIndonesia = dialog.findViewById<TextView>(R.id.txtRight)!!
        val close = dialog.findViewById<ImageView>(R.id.imvCross)!!

        txtEnglish.text = getString(R.string.i_speak_english)
        txtIndonesia.text = getString(R.string.speak_indonesia)
        if (MaidMatchApp.LANGUAGE_CODE ==Constants.ENGLISH_CODE) {
            selectRole(0, txtEnglish, txtIndonesia)
        } else {
            selectRole(1, txtEnglish, txtIndonesia)
        }
        close.setOnClickListener { dialog.dismiss() }

        txtEnglish.setOnClickListener {
            changeLanguage(Constants.ENGLISH_CODE, dialog)
        }

        txtIndonesia.setOnClickListener {
            changeLanguage(Constants.INDONESIAN_API_CODE, dialog)
        }
    }

    private fun changeLanguage(language: String, dialog: AlertDialog) {
        MaidMatchApp.LANGUAGE_CODE = language
        DataStoreUtils.putStringDataInPreferences(
            Constants.PREFERENCE_KEY_USER_LANGUAGE_CODE,
            language,
            requireContext()
        )

        LocaleUtils.setLokaliseLocale(language, requireContext())
        Lokalise.updateTranslations()

        startActivity(Intent(requireContext(), HomeActivity::class.java))
        requireActivity().finishAffinity()
        dialog.dismiss()
    }
}
