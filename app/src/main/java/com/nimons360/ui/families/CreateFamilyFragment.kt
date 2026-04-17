package com.nimons360.ui.families

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.bumptech.glide.Glide
import com.nimons360.data.model.family.CreateFamilyRequest
import com.nimons360.data.remote.RetrofitClient
import com.nimons360.databinding.FragmentCreateFamilyBinding
import kotlinx.coroutines.launch

class CreateFamilyFragment : Fragment() {
    private var _binding: FragmentCreateFamilyBinding? = null
    private val binding get() = _binding!!
    private var selectedUrl: String? = null

    private val familyIcons = listOf(
        "https://mad.labpro.hmif.dev/assets/family_icon_1.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_2.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_3.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_4.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_5.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_6.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_7.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_8.png"
    )

    companion object {
        private const val TAG = "CreateFamilyFragment"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateFamilyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        
        binding.cancelBtn.setOnClickListener { 
            activity?.onBackPressedDispatcher?.onBackPressed()
        }
        
        binding.btnCreate.setOnClickListener {
            val name = binding.etFamilyName.editText?.text.toString()
            if (name.isEmpty()) {
                Toast.makeText(requireContext(), "Family name cannot be empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (selectedUrl == null) {
                Toast.makeText(requireContext(), "Please select an icon", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            createFamilyBe(name, selectedUrl!!)
        }
    }

    private fun setupRecyclerView() {
        val adapter = IconAdapter(familyIcons) { url ->
            selectedUrl = url
            Glide.with(this).load(url).into(binding.iconPreview)
        }

        binding.rvIconPicker.apply {
            layoutManager = GridLayoutManager(requireContext(), 5)
            this.adapter = adapter
        }
    }

    private fun getSavedToken(): String {
        val sharedPref = requireContext().getSharedPreferences("NIMONS_PREF", Context.MODE_PRIVATE)
        return sharedPref.getString("TOKEN", "") ?: ""
    }

    private fun createFamilyBe(name: String, iconUrl: String) {
        val token = "Bearer ${getSavedToken()}"
        val request = CreateFamilyRequest(name, iconUrl)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.createFamily(token, request)
                if (response.isSuccessful && response.body() != null) {
                    val familyData = response.body()!!.data
                    Toast.makeText(requireContext(), "Family ${familyData.name} Created!", Toast.LENGTH_SHORT).show()
                    
                    // Navigate to detail or go back
                    activity?.onBackPressedDispatcher?.onBackPressed()
                } else {
                    val errorMsg = response.errorBody()?.string() ?: "Failed to create family"
                    Log.e(TAG, "createFamilyBe Error: ${response.code()} $errorMsg")
                    Toast.makeText(requireContext(), "Error: $errorMsg", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "createFamilyBe Exception", e)
                Toast.makeText(requireContext(), "There's an error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
