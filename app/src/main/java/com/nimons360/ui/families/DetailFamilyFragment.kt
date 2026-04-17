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
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nimons360.data.model.family.FamilyDetail
import com.nimons360.data.model.family.JoinFamilyRequest
import com.nimons360.data.model.family.LeaveFamilyRequest
import com.nimons360.data.remote.RetrofitClient
import com.nimons360.databinding.DialogJoinFamilyBinding
import com.nimons360.databinding.DialogLeaveFamilyBinding
import com.nimons360.databinding.FragmentDetailFamilyBinding
import kotlinx.coroutines.launch

class DetailFamilyFragment : Fragment() {
    private var _binding: FragmentDetailFamilyBinding? = null
    private val binding get() = _binding!!
    
    private var familyId: Int = -1
    private var currentFamilyName: String = ""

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
        setupListeners()
        fetchFamilyDetail()
    }

    private fun setupListeners() {
        binding.backBtn.setOnClickListener { 
            activity?.onBackPressedDispatcher?.onBackPressed()
        }
        binding.joinFamilyBtn.setOnClickListener { showJoinDialog() }
        binding.leaveFamilyBtn.setOnClickListener { showLeaveDialog() }
    }

    private fun getSavedToken(): String {
        val sharedPref = requireContext().getSharedPreferences("NIMONS_PREF", Context.MODE_PRIVATE)
        return sharedPref.getString("TOKEN", "") ?: ""
    }

    private fun fetchFamilyDetail() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val token = "Bearer ${getSavedToken()}"
                val response = RetrofitClient.instance.getFamilyDetail(token, familyId)

                if (response.isSuccessful && response.body() != null) {
                    val data = response.body()!!.data
                    currentFamilyName = data.name
                    updateUI(data)
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Failed to fetch dataa", Toast.LENGTH_SHORT).show()
                e.printStackTrace()
            }
        }
    }

    private fun updateUI(data: FamilyDetail) {
        binding.familyName.text = data.name
        binding.tvFamilyName.text = data.name
        binding.memberCreatedInfo.text = "${data.members.size} members . Created ${data.createdAt}"

        Glide.with(this).load(data.iconUrl).into(binding.ivFamilyIcon)

        binding.rvMembers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMembers.adapter = MemberAdapter(data.members, data.isMember)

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
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()
        dialogBinding.cancelDialogBtn.setOnClickListener { dialog.dismiss() }
        dialogBinding.joinBtn.setOnClickListener {
            val code = dialogBinding.etFamilyCode.text.toString()
            if (code.length >= 6) {
                processJoin(code, dialog)
            } else {
                dialogBinding.tillFamilyCode.error = "Kode harus minimal 6 karakter"
            }
        }
        dialog.show()
    }

    private fun processJoin(code: String, dialog: AlertDialog) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.joinFamily(
                    "Bearer ${getSavedToken()}",
                    JoinFamilyRequest(familyId, code)
                )
                if (response.isSuccessful) {
                    dialog.dismiss()
                    fetchFamilyDetail()
                    Toast.makeText(requireContext(), "Successfuly join family", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "Wrong family code", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "There's an error", Toast.LENGTH_SHORT).show()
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
            try {
                val response = RetrofitClient.instance.leaveFamily(
                    "Bearer ${getSavedToken()}",
                    LeaveFamilyRequest(familyId)
                )
                if (response.isSuccessful) {
                    dialog.dismiss()
                    fetchFamilyDetail()
                    Toast.makeText(requireContext(), "Successfuly leave family", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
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
