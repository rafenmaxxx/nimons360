package com.nimons360.ui.families

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nimons360.data.model.family.FamilyDetail
import com.nimons360.data.remote.RetrofitClient
import com.nimons360.data.repository.FamilyRepository
import com.nimons360.data.repository.ProfileRepository
import com.nimons360.databinding.DialogJoinFamilyBinding
import com.nimons360.databinding.DialogLeaveFamilyBinding
import com.nimons360.databinding.FragmentDetailFamilyBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class DetailFamilyFragment : Fragment() {
    private var _binding: FragmentDetailFamilyBinding? = null
    private val binding get() = _binding!!
    
    private var familyId: Int = -1
    private var currentFamilyName: String = ""
    private var currentUserEmail: String? = null
    private lateinit var familyRepository: FamilyRepository
    private lateinit var profileRepository: ProfileRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        familyId = arguments?.getInt("FAMILY_ID") ?: -1
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetailFamilyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val appContext = requireContext().applicationContext
        familyRepository = FamilyRepository(
            apiService = RetrofitClient.familyApiService(appContext)
        )
        profileRepository = ProfileRepository(
            apiService = RetrofitClient.profileApiService(appContext)
        )
        setupListeners()
        fetchProfileAndData()
    }

    private fun setupListeners() {
        binding.backBtn.setOnClickListener { 
            activity?.onBackPressedDispatcher?.onBackPressed()
        }
        binding.joinFamilyBtn.setOnClickListener { showJoinDialog() }
        binding.leaveFamilyBtn.setOnClickListener { showLeaveDialog() }
    }

    private fun fetchProfileAndData() {
        viewLifecycleOwner.lifecycleScope.launch {
            // Show loading, hide content
            binding.progressBar.visibility = View.VISIBLE
            binding.detailContent.visibility = View.GONE
            
            profileRepository.getProfile().onSuccess { profile ->
                currentUserEmail = profile.email
            }
            fetchFamilyDetail()
        }
    }

    private fun fetchFamilyDetail() {
        viewLifecycleOwner.lifecycleScope.launch {
            familyRepository.getFamilyDetail(familyId)
                .onSuccess { data ->
                    // Hide loading, show content
                    binding.progressBar.visibility = View.GONE
                    binding.detailContent.visibility = View.VISIBLE
                    
                    currentFamilyName = data.name
                    updateUI(data)
                }
                .onFailure { error ->
                    binding.progressBar.visibility = View.GONE
                    binding.detailContent.visibility = View.VISIBLE
                    Toast.makeText(requireContext(), "Failed to fetch data", Toast.LENGTH_SHORT).show()
                    error.printStackTrace()
                }
        }
    }

    private fun formatDate(dateString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
            inputFormat.timeZone = TimeZone.getTimeZone("UTC")
            val date = inputFormat.parse(dateString)
            val outputFormat = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
            date?.let { outputFormat.format(it) } ?: dateString
        } catch (e: Exception) {
            try {
                // fallback for different format
                val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
                inputFormat.timeZone = TimeZone.getTimeZone("UTC")
                val date = inputFormat.parse(dateString)
                val outputFormat = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
                date?.let { outputFormat.format(it) } ?: dateString
            } catch (e2: Exception) {
                dateString
            }
        }
    }

    private fun updateUI(data: FamilyDetail) {
        binding.familyName.text = data.name
        binding.tvFamilyName.text = data.name
        
        val formattedDate = formatDate(data.createdAt)
        binding.memberCreatedInfo.text = "${data.members.size} members . Created $formattedDate"

        Glide.with(this).load(data.iconUrl).into(binding.ivFamilyIcon)

        binding.rvMembers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMembers.adapter = MemberAdapter(data.members, data.isMember, currentUserEmail)

        if (data.members.isEmpty()) {
            binding.rvMembers.visibility = View.GONE
            binding.tvNoMembers.visibility = View.VISIBLE
        } else {
            binding.rvMembers.visibility = View.VISIBLE
            binding.tvNoMembers.visibility = View.GONE
        }

        if (data.isMember) {
            binding.notMemberLabel.visibility = View.GONE
            binding.cardFamilyCode.visibility = View.VISIBLE
            binding.tvFamilyCode.text = data.familyCode
            binding.joinInfo.visibility = View.GONE
            binding.joinFamilyBtn.visibility = View.GONE
            binding.codeInfo.visibility = View.GONE
            binding.leaveFamilyBtn.visibility = View.VISIBLE
            binding.copyCodeBtn.setOnClickListener { copyToClipboard(data.familyCode ?: "") }
        } else {
            binding.notMemberLabel.visibility = View.VISIBLE
            binding.cardFamilyCode.visibility = View.GONE
            binding.joinInfo.visibility = View.VISIBLE
            binding.joinFamilyBtn.visibility = View.VISIBLE
            binding.codeInfo.visibility = View.VISIBLE
            binding.leaveFamilyBtn.visibility = View.GONE
        }
    }

    private fun showJoinDialog() {
        val dialogBinding = DialogJoinFamilyBinding.inflate(layoutInflater)
        dialogBinding.etFamilyCode.filters=arrayOf(android.text.InputFilter.AllCaps())
        dialogBinding.etFamilyCode.doOnTextChanged { _, _, _, _ -> dialogBinding.tillFamilyCode.error=null }
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()
        dialogBinding.cancelDialogBtn.setOnClickListener { dialog.dismiss() }
        dialogBinding.joinBtn.setOnClickListener {
            val code = dialogBinding.etFamilyCode.text.toString()
            dialogBinding.tillFamilyCode.error=null
            if (code.length == 6) {
                processJoin(code, dialog, dialogBinding)
            } else {
                dialogBinding.tillFamilyCode.error = "Code need to be exactly 6 characters"
            }
        }
        dialog.show()
    }

    private fun processJoin(code: String, dialog: AlertDialog, dialogBinding: DialogJoinFamilyBinding) {
        viewLifecycleOwner.lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            binding.detailContent.visibility = View.GONE
            
            familyRepository.joinFamily(familyId = familyId, familyCode = code)
                .onSuccess {
                    dialog.dismiss()
                    fetchFamilyDetail()
                    Toast.makeText(requireContext(), "Successfuly join family", Toast.LENGTH_SHORT).show()
                }
                .onFailure {
                    binding.progressBar.visibility = View.GONE
                    binding.detailContent.visibility = View.VISIBLE
                    dialogBinding.tillFamilyCode.error="Wrong family code"
                }
        }
    }

    private fun showLeaveDialog() {
        val dialogBinding = DialogLeaveFamilyBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()
        dialogBinding.joinDialogInfo.text = "Are you sure you want to leave $currentFamilyName?"
        dialogBinding.cancelDialogBtn.setOnClickListener { dialog.dismiss() }
        dialogBinding.leaveBtn.setOnClickListener { processLeave(dialog) }
        dialog.show()
    }

    private fun processLeave(dialog: AlertDialog) {
        viewLifecycleOwner.lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            binding.detailContent.visibility = View.GONE
            
            familyRepository.leaveFamily(familyId)
                .onSuccess {
                    dialog.dismiss()
                    fetchFamilyDetail()
                    Toast.makeText(requireContext(), "Successfuly leave family", Toast.LENGTH_SHORT).show()
                }
                .onFailure {
                    binding.progressBar.visibility = View.GONE
                    binding.detailContent.visibility = View.VISIBLE
                    Toast.makeText(requireContext(), "There's an error", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun copyToClipboard(text: String) {
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Family Code", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(requireContext(), "Code copied!", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance(familyId: Int): DetailFamilyFragment {
            val args = Bundle()
            args.putInt("FAMILY_ID", familyId)
            val fragment = DetailFamilyFragment()
            fragment.arguments = args
            return fragment
        }
    }
}
