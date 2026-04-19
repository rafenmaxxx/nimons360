package com.nimons360.ui.families

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.bumptech.glide.Glide
import com.nimons360.data.remote.RetrofitClient
import com.nimons360.data.repository.FamilyRepository
import com.nimons360.databinding.FragmentCreateFamilyBinding
import kotlinx.coroutines.launch

class CreateFamilyFragment : Fragment() {
    private var _binding: FragmentCreateFamilyBinding? = null
    private val binding get() = _binding!!
    private var selectedUrl: String? = null
    private lateinit var familyRepository: FamilyRepository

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
        familyRepository = FamilyRepository(
            apiService = RetrofitClient.familyApiService(requireContext().applicationContext)
        )
        setupRecyclerView()
        
        binding.cancelBtn.setOnClickListener { 
            parentFragmentManager.popBackStack()
        }
        
        binding.btnCreate.setOnClickListener {
            val name = binding.etFamilyName.editText?.text.toString()
            if (name.isEmpty()) {
                binding.etFamilyName.error = "Family name cannot be empty"
                Toast.makeText(requireContext(), "Family name cannot be empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (name.length>40){
                Toast.makeText(requireContext(), "Family name cannot be longer than 40 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (selectedUrl == null) {
                Toast.makeText(requireContext(), "Please select an icon", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            createFamilyBe(name, selectedUrl!!)
        }

        binding.etFamilyName.editText?.doOnTextChanged { _, _, _, _ -> binding.etFamilyName.error=null }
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

    private fun createFamilyBe(name: String, iconUrl: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            familyRepository.createFamily(name = name, iconUrl = iconUrl)
                .onSuccess { familyData ->
                    Toast.makeText(requireContext(), "Family ${familyData.name} Created!", Toast.LENGTH_SHORT).show()
                    activity?.onBackPressedDispatcher?.onBackPressed()
                }
                .onFailure { error ->
                    Log.e(TAG, "createFamilyBe failed", error)
                    Toast.makeText(requireContext(), "There's an error", Toast.LENGTH_SHORT).show()
                }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
