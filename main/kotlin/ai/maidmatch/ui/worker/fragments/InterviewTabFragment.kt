package ai.maidmatch.ui.worker.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.utils.reportNonFatal
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentInterviewtabBinding
import ai.maidmatch.ui.worker.activities.CancelledInterviewActivity
import ai.maidmatch.ui.worker.activities.CompletedInterviewActivity
import ai.maidmatch.ui.worker.activities.InvitedInterviewActivity
import ai.maidmatch.ui.worker.activities.UpcomingInterviewActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.FontManager
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.google.android.material.badge.BadgeDrawable
import com.google.android.material.badge.BadgeUtils
import com.google.android.material.badge.ExperimentalBadgeUtils
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator


@AndroidEntryPoint
class InterviewTabFragment : BaseFragment() {

    lateinit var binding: FragmentInterviewtabBinding
    private var workerTabArray: Array<String>? = null
    companion object {
        private const val ARG_TAB_INDEX = "tab_index"
        private const val ARG_INTERVIEW_ID = "interview_id"
    }
    private var tabIndex: Int = 0
    private var interviewID:Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tabIndex = arguments?.getInt(ARG_TAB_INDEX, 0) ?: 0
        interviewID = arguments?.getInt(ARG_INTERVIEW_ID, 0) ?: 0
    }
    fun newInstance(tabIndex: Int, id:Int): InterviewTabFragment {
        val fragment = InterviewTabFragment()
        val args = Bundle()
        args.putInt(ARG_TAB_INDEX, tabIndex)
        args.putInt(ARG_INTERVIEW_ID, id)
        fragment.arguments = args
        return fragment
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_interviewtab, container, false)
        FontManager.applyLocalizedFont(binding.root, requireContext())
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initViewPager()
        hitScreenVisitEventByDefault = false
    }

    class ViewPagerAdapter(fragmentManager: FragmentManager, lifecycle: Lifecycle) :
        FragmentStateAdapter(fragmentManager, lifecycle) {

        override fun getItemCount(): Int {
            return 4
        }
        override fun createFragment(position: Int): Fragment {
            when (position) {
                0 -> return InvitedInterviewFragment()
                1 -> return UpcomingInterviewFragment()
                2 -> return CompletedInterviewFragment()
                3 -> return CancelledInterviewFragment()
            }
            return InvitedInterviewFragment()        }
    }

    private fun initViewPager() {
        try {
            workerTabArray = arrayOf(
                ContextCompat.getString(requireContext(),R.string.invited),
                ContextCompat.getString(requireContext(),R.string.upcoming),
                ContextCompat.getString(requireContext(),R.string.completed),
                ContextCompat.getString(requireContext(),R.string.cancelled)
            )
            val adapter = ViewPagerAdapter(childFragmentManager, lifecycle)
            binding.viewPager.adapter = adapter
            binding.viewPager.setUserInputEnabled(false)
            TabLayoutMediator(binding.tabLayout,binding.viewPager) { tab, position ->
               tab.text = workerTabArray!![position]
            }.attach()

            binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab) {
                    binding.viewPager.currentItem = tab.position
                    updateFragment(tab.position)
                }
                override fun onTabUnselected(tab: TabLayout.Tab) {}
                override fun onTabReselected(tab: TabLayout.Tab) {}
            })
            binding.viewPager.post {
                binding.viewPager.currentItem = tabIndex

                if(interviewID>0){

                    when (tabIndex) {
                        1 -> {
                            val workerId = DataStoreUtils.getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID, requireContext())
                            startActivity(
                                Intent(
                                    requireContext(),
                                    UpcomingInterviewActivity::class.java)
                                    .putExtra(Constants.INTENT_KEY_DATA,interviewID)
                                    .putExtra(Constants.INTENT_KEY_DATA_THREE,workerId)
                                    .putExtra(Constants.INTENT_KEY_DATA_TWO, 5))
                            startAct(requireContext())
                        }
                        2 -> {
                           // val workerId = DataStoreUtils.getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID, requireContext())

                            startActivity(
                                Intent(
                                    requireContext(),
                                    CompletedInterviewActivity::class.java)
                                    .putExtra(Constants.INTENT_KEY_DATA,interviewID)
                                    .putExtra(Constants.INTENT_KEY_DATA_TWO, 6))
                            startAct(requireContext())
                        }
                        3 -> {
                            startActivity(
                                Intent(
                                    requireContext(),
                                    CancelledInterviewActivity::class.java
                                ).putExtra(Constants.INTENT_KEY_DATA, interviewID)
                                    .putExtra(Constants.INTENT_KEY_DATA_TWO, 10))
                            startAct(requireContext())
                        }
                        0 -> {
                            startActivity(
                                Intent(
                                    requireContext(),
                                    InvitedInterviewActivity::class.java)
                                    .putExtra(Constants.INTENT_KEY_DATA,interviewID)
                                    .putExtra(Constants.INTENT_KEY_DATA_TWO, 4)
                            )
                            startAct(requireContext())
                        }
                    }
                }
                else{
                    updateFragment(tabIndex)
                }
            }
        } catch (ex: Exception) {
            ex.reportNonFatal()
        }
    }

    private fun updateFragment(pos: Int): Fragment {
        when (pos) {
            0 -> return InvitedInterviewFragment()
            1 -> return UpcomingInterviewFragment()
            2 -> return CompletedInterviewFragment()
            3 -> return CancelledInterviewFragment()
        }
        return InvitedInterviewFragment()
    }
    //set the badge
    @OptIn(ExperimentalBadgeUtils::class)
    fun setTabBadge(pos: Int, count: Int) {
        if(count == 0) {
            return
        }
        BadgeDrawable.createFromResource(requireContext(), R.xml.badge_style).apply {
            number = count
            verticalOffsetWithText = resources.getDimension(R.dimen._7sdp).toInt()
            backgroundColor = ContextCompat.getColor(requireContext(),R.color._E15955)
            badgeTextColor =ContextCompat.getColor(requireContext(), R.color.white)

            horizontalOffsetWithText = resources.getDimension(R.dimen._14sdp).toInt()

            BadgeUtils.attachBadgeDrawable(this,  binding.tabLayout.getTabAt(pos)!!.view)
        }.setTextAppearance(R.style.TextAppearanceCustom_Badge)
    }

    fun getTabCount(pos: Int): Int {
        if(binding.tabLayout.getTabAt(pos)!!.text == null) {
            return 0
        }
        return binding.tabLayout.getTabAt(pos)!!.text!!.count()
    }

    fun selectTab(pos: Int) {
        binding.viewPager.currentItem = pos
    }

}
