package ai.maidmatch.ui.worker.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentHomeBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.SideMenuModel
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.CHECKIN_END_TIME
import ai.maidmatch.`object`.Constants.WARNING_SHOWN
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.DataStoreUtils.getStringDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.putIntDataInPreferences
import ai.maidmatch.`object`.DataStoreUtils.putStringDataInPreferences
import ai.maidmatch.ui.main.activities.AboutUsActivity
import ai.maidmatch.ui.main.activities.AddressActivity
import ai.maidmatch.ui.main.activities.MyAccountActivity
import ai.maidmatch.ui.worker.activities.CheckInActivity
import ai.maidmatch.ui.worker.activities.CustomerFeedbackActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.utils.CheckInTimerService
import ai.maidmatch.utils.SettingsMenuAction
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager

@AndroidEntryPoint
class HomeFragment : BaseFragment(),
    OnItemClickListener<SideMenuModel> {

    private lateinit var binding: FragmentHomeBinding
    private val navItemList = ArrayList<SideMenuModel>()
    private lateinit var adapter: RecyclerViewAdapter<SideMenuModel>
    private lateinit var viewModel: ApiViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        binding = DataBindingUtil.inflate(
            inflater,
            R.layout.fragment_home,
            container,
            false
        )

        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        setUpNavigationItemList()
        return binding.root
    }

    override fun onResume() {
        super.onResume()
            (activity as HomeActivity).binding.toolbarLayout.ivHome.visibility = View.VISIBLE
            (activity as HomeActivity).binding.toolbarLayout.chatIconContainer.visibility = View.VISIBLE
            (activity as HomeActivity).binding.toolbarLayout.toolbarTitle.text = getString(R.string.home)

    }
    /* ---------------------------------------------------
     * MENU SETUP (FIXED)
     * --------------------------------------------------- */

    private fun setUpNavigationItemList() {
        navItemList.clear()

        navItemList.add(
            SideMenuModel(
                getString(R.string.services),"",
                icon = R.drawable.ic_services,
                action = SettingsMenuAction.OurServices
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.scan),"",
                icon = R.drawable.clarity_qr_code_line,
                action = SettingsMenuAction.Scan
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.feedback), "",
                icon = R.drawable.feedback_star_new,
                action = SettingsMenuAction.Feedback
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.about_us),"",
                icon = R.drawable.ic_info_new,
                action = SettingsMenuAction.AboutUs
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.my_account),"",
                icon = R.drawable.ic_role_helper,
                action = SettingsMenuAction.MyAccount
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.address),"",
                icon = R.drawable.ic_location,
                action = SettingsMenuAction.Address
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.check_in),"",
                icon = R.drawable.ic_check_in,
                action = SettingsMenuAction.CheckIn
            )
        )

        navItemList.add(
            SideMenuModel(
                getString(R.string.settings), "",
                icon = R.drawable.setting_line,
                action = SettingsMenuAction.Settings
            )
        )

        adapter = RecyclerViewAdapter(navItemList, this, R.layout.item_side_menu)
        adapter.setHasStableIds(true)

        binding.navRecyclerView.layoutManager =
            GridLayoutManager(requireContext(), 4)

        binding.navRecyclerView.adapter = adapter
    }

    /* ---------------------------------------------------
     * MENU CLICK HANDLING (SAFE)
     * --------------------------------------------------- */

    override fun onItemClick(view: View, `object`: SideMenuModel) {
        val workerStatus =
            getStringDataFromPreferences(
                Constants.PREFERENCE_WORKER_STATUS,
                requireContext()
            )

        when (`object`.action) {

            SettingsMenuAction.OurServices -> {
                openWebView(Constants.TERMS_CONDITIONS)
            }

            SettingsMenuAction.MyAccount -> {
                startActivity(Intent(requireContext(), MyAccountActivity::class.java))
                startAct(requireContext())
            }

            SettingsMenuAction.Scan -> {
                if (!isLocalWorker()) {
                    onInfo(getString(R.string.this_feature_is_available_only_when_you_are_in_hong_kong_or_macau))
                    return
                }
                if (workerStatus == getString(R.string.available)) {
                    getReplaceFragment(
                        R.id.frame_container,
                        ScanQRCodeFragment(),
                        "Scan"
                    )
                } else {
                    onInfo(getString(R.string.this_action_is_allowed_only_when_your_profile_is_available))
                }
            }

            SettingsMenuAction.Feedback -> {
                startActivity(Intent(requireContext(), CustomerFeedbackActivity::class.java))
                startAct(requireContext())
            }

            SettingsMenuAction.AboutUs -> {
                startActivity(Intent(requireContext(), AboutUsActivity::class.java))
                startAct(requireContext())
            }

            SettingsMenuAction.Address -> {
                startActivity(Intent(requireContext(), AddressActivity::class.java))
                startAct(requireContext())
            }

            SettingsMenuAction.CheckIn -> {
                if (!isLocalWorker()) {
                    onInfo(getString(R.string.this_feature_is_available_only_when_you_are_in_hong_kong_or_macau))
                    return
                }
                if (workerStatus == getString(R.string.available)) {
                    isCheckInActive(requireContext())
                } else {
                    onInfo(getString(R.string.this_action_is_allowed_only_when_your_profile_is_available))
                }
            }

            SettingsMenuAction.Settings -> {
//                startActivity(Intent(requireContext(), MySettingsActivity::class.java))
//                startAct(requireContext())
                getReplaceFragment(
                    R.id.frame_container,
                    MySettingsFragment(),
                    "settings"
                )
            }

            else -> Unit
        }
    }

    /* ---------------------------------------------------
     * CHECK-IN (UNCHANGED, SAFE)
     * --------------------------------------------------- */

    private fun isCheckInActive(context: Context): Boolean {
        viewModel.getCheckInInfo(requireActivity()).observeResource(this, onError = {
                    openScan()
                    processError(it.errorMessage, it.exception, it.statusCode)
                }) {
            if (it.data?.status == true) {
                        if (it.data.message == "Check-in records found successfully.") {
                            val checkInData = it.data.dataObject ?: return@observeResource

                            putStringDataInPreferences(
                                Constants.CHECKIN_AGENCY_NAME,
                                checkInData.agencyName,
                                requireContext()
                            )
                            putStringDataInPreferences(
                                Constants.CHECKIN_BRANCH_NAME,
                                checkInData.branchName,
                                requireContext()
                            )
                            putStringDataInPreferences(
                                Constants.CHECKIN_BRANCH_ADDRESS,
                                checkInData.branchAddress,
                                requireContext()
                            )
                            putIntDataInPreferences(
                                Constants.CHECK_IN_ID,
                                checkInData.id,
                                requireContext()
                            )
                            putIntDataInPreferences(
                                Constants.CHECK_IN_QR_ID,
                                checkInData.qrId,
                                requireContext()
                            )

                            val endTime = parseUtcToMillis(checkInData.validUntil)
                            if (endTime <= System.currentTimeMillis()) {
                                onInfo(getString(R.string.check_in_time_expired_please_try_again))
                                return@observeResource
                            }

                            DataStoreUtils.putLongDataInPreferences(
                                CHECKIN_END_TIME,
                                endTime,
                                requireContext()
                            )
                            DataStoreUtils.putBooleanDataInPreferences(
                                WARNING_SHOWN,
                                false,
                                requireContext()
                            )

                            ContextCompat.startForegroundService(
                                requireContext(),
                                Intent(requireContext(), CheckInTimerService::class.java)
                            )

                            startActivity(
                                Intent(requireActivity(), CheckInActivity::class.java)
                            )
                        } else {
                            openScan()
                        }
                    } else {
                        openScan()
                    }
        }

        val endTime = DataStoreUtils.getLongDataFromPreferences(
            CHECKIN_END_TIME,
            context
        )
        return endTime > System.currentTimeMillis()
    }

    private fun openScan() {
        getReplaceFragment(
            R.id.frame_container,
            ScanQRCodeFragment(),
            "check_in"
        )
    }
}
