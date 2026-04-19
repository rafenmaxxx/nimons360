package com.nimons360.ui.families

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.nimons360.MainActivity
import com.nimons360.data.local.AppDatabase
import com.nimons360.data.local.PinnedFamilyEntity
import com.nimons360.data.model.family.FamilyItem
import com.nimons360.data.remote.RetrofitClient
import com.nimons360.data.repository.FamilyRepository
import com.nimons360.data.repository.ProfileRepository
import com.nimons360.databinding.FragmentFamiliesBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.nimons360.R
import com.nimons360.ui.home.HomeFragment

class FamiliesFragment : Fragment() {
    private var _binding: FragmentFamiliesBinding? = null
    private val binding get() = _binding!!

    private lateinit var allAdapter: FamilyAdapter
    private lateinit var pinnedAdapter: FamilyAdapter
    private lateinit var database: AppDatabase
    private lateinit var familyRepository: FamilyRepository
    private lateinit var profileRepository: ProfileRepository

    private var currentApiList = listOf<FamilyItem>()
    private var pinnedIds = setOf<Int>()
    private var userId: String? = null

    companion object {
        private const val TAG = "FamiliesFragment"
    }

    private fun showLoading(show: Boolean) {
        binding.progressLoading.visibility = if (show) View.VISIBLE else View.GONE
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFamiliesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        familyRepository = FamilyRepository(
            apiService = RetrofitClient.familyApiService(requireContext().applicationContext)
        )
        profileRepository = ProfileRepository(
            apiService = RetrofitClient.profileApiService(requireContext().applicationContext)
        )
        database = AppDatabase.getDatabase(requireContext())
        setupRecyclerViews()
        setupFilters()
        setupSearch()

        binding.homeProfileIcon.setOnClickListener {
            (activity as? HomeFragment.Host)?.onHomeProfileIconClicked()
        }

        fetchUserAndData()
    }

    private fun fetchUserAndData() {
        viewLifecycleOwner.lifecycleScope.launch {
            profileRepository.getProfile().onSuccess { profile ->
                userId = profile.id.toString()
                binding.homeProfileIcon.text = profile.fullName.take(1).uppercase()
                observePinnedFamilies()
            }.onFailure {
                Log.e(TAG, "Failed to fetch profile", it)
            }

            // tetap load families walau profile gagal
            showLoading(true)
            try {
                fetchFamilies(onlyMine = false)
            } finally {
                showLoading(false)
            }
        }
    }

    private fun setupRecyclerViews() {
        allAdapter = FamilyAdapter(
            onPinClick = { family -> togglePin(family) },
            onItemClick = { family -> navigateToDetail(family.id) }
        )
        pinnedAdapter = FamilyAdapter(
            onPinClick = { family -> togglePin(family) },
            onItemClick = { family -> navigateToDetail(family.id) }
        )

        binding.rvFamilies.layoutManager = LinearLayoutManager(requireContext())
        binding.rvFamilies.adapter = allAdapter

        binding.rvPinnedFamily.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPinnedFamily.adapter = pinnedAdapter
    }

    private fun setupFilters() {
        binding.chipAll.setOnClickListener {
            updateChipStyles(isAllSelected = true)
            fetchFamiliesWithLoading(onlyMine = false)
        }
        binding.chipMyFamilies.setOnClickListener {
            updateChipStyles(isAllSelected = false)
            fetchFamiliesWithLoading(onlyMine = true)
        }
        updateChipStyles(isAllSelected = true)
    }

    private fun updateChipStyles(isAllSelected: Boolean){
        if (isAllSelected){
            binding.chipAll.setChipBackgroundColorResource(R.color.biru)
            binding.chipAll.setTextColor(resources.getColor(R.color.white, null))
            binding.chipMyFamilies.setChipBackgroundColorResource(R.color.white)
            binding.chipMyFamilies.setTextColor(resources.getColor(R.color.black, null))
        } else {
            binding.chipMyFamilies.setChipBackgroundColorResource(R.color.biru)
            binding.chipMyFamilies.setTextColor(resources.getColor(R.color.white, null))
            binding.chipAll.setChipBackgroundColorResource(R.color.white)
            binding.chipAll.setTextColor(resources.getColor(R.color.black, null))
        }
    }

    private fun setupSearch() {
        binding.etSearch.doAfterTextChanged {
            refreshList()
        }
    }

    private suspend fun fetchFamilies(onlyMine: Boolean) {
        val response = if (onlyMine) {
            familyRepository.getMyFamilies()
        } else {
            familyRepository.getAllFamilies()
        }

        response.onSuccess { families ->
            currentApiList = families
            refreshList()
        }.onFailure { error ->
            Log.e(TAG, "fetchFamilies failed", error)
        }
    }

    private fun fetchFamiliesWithLoading(onlyMine: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch {
            showLoading(true)
            try {
                fetchFamilies(onlyMine)
            } finally {
                showLoading(false)
            }
        }
    }

    private fun observePinnedFamilies() {
        val uid = userId ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                database.familyDao().getAllPinned(uid).collectLatest { pinnedEntities ->
                    pinnedIds = pinnedEntities.map { it.id }.toSet()
                    refreshList()
                }
            } catch (e: Exception) {
                Log.e(TAG, "observePinnedFamilies Exception", e)
            }
        }
    }

    private fun refreshList() {
        val query = binding.etSearch.text.toString().trim()
        
        // search/filter logic
        val filteredList = if (query.isEmpty()) {
            currentApiList
        } else {
            currentApiList.filter { it.name.contains(query, ignoreCase = true) }
        }

        val pinnedData = filteredList.filter { item -> pinnedIds.contains(item.id) }
        val unpinnedData = filteredList.filter { item -> !pinnedIds.contains(item.id) }

        // Update adapters using submitList (ListAdapter)
        pinnedAdapter.setPinnedIds(pinnedIds)
        pinnedAdapter.submitList(pinnedData)
        
        allAdapter.setPinnedIds(pinnedIds)
        allAdapter.submitList(unpinnedData)

        // UI visibility
        binding.pinnedLabel.visibility = if (pinnedData.isEmpty()) View.GONE else View.VISIBLE
        binding.familiesLabel.visibility = if (unpinnedData.isEmpty()) View.GONE else View.VISIBLE

        val isMineFilter = binding.chipMyFamilies.isChecked
        val isEmpty = filteredList.isEmpty()

        if (isEmpty) {
            if (isMineFilter) {
                binding.tcNoMyFamilies.visibility = View.VISIBLE
                binding.tvNoFamiliesAll.visibility = View.GONE
            } else {
                binding.tcNoMyFamilies.visibility = View.GONE
                binding.tvNoFamiliesAll.visibility = View.VISIBLE
            }
        } else {
            binding.tcNoMyFamilies.visibility = View.GONE
            binding.tvNoFamiliesAll.visibility = View.GONE
        }
    }

    private fun togglePin(family: FamilyItem) {
        val uid = userId ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val dao = database.familyDao()
                val isPinned = pinnedIds.contains(family.id)
                val entity = PinnedFamilyEntity(family.id, uid, family.name, family.iconUrl)

                if (isPinned) {
                    dao.unpinFamily(entity)
                } else {
                    dao.pinFamily(entity)
                }
            } catch (e: Exception) {
                Log.e(TAG, "togglePin Exception", e)
            }
        }
    }

    private fun navigateToDetail(id: Int) {
        val fragment = DetailFamilyFragment.newInstance(id)
        (activity as? MainActivity)?.replaceFragment(fragment, addToBackStack = true)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
