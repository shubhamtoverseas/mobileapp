package ai.maidmatch.ui.worker.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentMyJobBinding
import ai.maidmatch.`object`.Constants
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil


@AndroidEntryPoint
class MyJobFragment : BaseFragment() {

    lateinit var binding: FragmentMyJobBinding

    companion object {
        private const val ARG_TAB_INDEX = "tab_index"
        private const val ARG_JOB_ID = "job_id"
    }
    private var tabIndex: Int = 0
    private var jobID:Int = 0
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tabIndex = arguments?.getInt(ARG_TAB_INDEX, 0) ?: 0
        jobID = arguments?.getInt(ARG_JOB_ID, 0) ?: 0
    }
    fun newInstance(tabIndex: Int, id:Int): MyJobFragment {
        val fragment = MyJobFragment()
        val args = Bundle()
        args.putInt(ARG_TAB_INDEX, tabIndex)
        args.putInt(ARG_JOB_ID, id)
        fragment.arguments = args
        return fragment
    }
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_my_job, container, false)
        binding.clickListener = this
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        hitScreenVisitEventByDefault = false
        jobStatus()

        binding.txtInvited.setOnClickListener {
            tabIndex = 0
            jobStatus()
        }
        binding.txtApplied.setOnClickListener {
            tabIndex = 1
            jobStatus()
        }
    }
    private fun jobStatus() {
        if (tabIndex == 0) {
            binding.txtInvited.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
            binding.txtApplied.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color._898989
                )
            )
            binding.txtInvited.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
            binding.txtApplied.setBackgroundResource(0)
            getReplaceFragment(
                R.id.flJobStatus,
                JobFragment(),
                getString(R.string.my_job_invited)
            )
        }
        else {
            binding.txtApplied.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
            binding.txtInvited.setTextColor(
               ContextCompat.getColor(
                    requireContext(),
                    R.color._898989
                )
            )
            binding.txtApplied.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
            binding.txtInvited.setBackgroundResource(0)
            getReplaceFragment(
                R.id.flJobStatus,
                JobFragment(),
                getString(R.string.my_job_applied)
            )
        }
        if(jobID>0){
            var tabName ="Invited"
            if(tabIndex !=0){
                tabName = "Applied"
            }
            openJobDetails(jobId = jobID, tabName = tabName)
        }
    }
}










































