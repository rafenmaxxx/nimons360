package com.nimons360.ui.families

import android.content.Context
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
import com.nimons360.databinding.FragmentFamiliesBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FamiliesFragment : Fragment() {
    private var _binding: FragmentFamiliesBinding? = null
    private val binding get() = _binding!!

    private lateinit var allAdapter: FamilyAdapter
    private lateinit var pinnedAdapter: FamilyAdapter
    private lateinit var database: AppDatabase

    private var currentApiList = listOf<FamilyItem>()

    companion object {
        private const val TAG = "FamiliesFragment"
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

        database = AppDatabase.getDatabase(requireContext())
        setupRecyclerViews()
        setupFilters()
        setupSearch()

        binding.fabAddFamily.setOnClickListener {
            (activity as? MainActivity)?.replaceFragment(CreateFamilyFragment(), addToBackStack = true)
        }

        observePinnedFamilies()
        fetchFamilies(onlyMine = false)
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
        binding.chipAll.setOnClickListener { fetchFamilies(onlyMine = false) }
        binding.chipMyFamilies.setOnClickListener { fetchFamilies(onlyMine = true) }
    }

    private fun setupSearch() {
        binding.etSearch.doAfterTextChanged {
            refreshList()
        }
    }

    private fun getSavedToken(): String {
        val sharedPref = requireContext().getSharedPreferences("NIMONS_PREF", Context.MODE_PRIVATE)
        return sharedPref.getString("TOKEN", "") ?: ""
    }

    private fun fetchFamilies(onlyMine: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val token = "Bearer ${getSavedToken()}"
                val response = if (onlyMine) {
                    RetrofitClient.instance.getMyFamilies(token)
                } else {
                    RetrofitClient.instance.getAllFamilies(token)
                }
                if (response.isSuccessful) {
                    currentApiList = response.body()?.data ?: emptyList()
                    refreshList()
                } else {
                    Log.e(TAG, "fetchFamilies Error: ${response.code()} ${response.errorBody()?.string()}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "fetchFamilies Exception", e)
            }
        }
    }

    private fun observePinnedFamilies() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                database.familyDao().getAllPinned().collectLatest {
                    refreshList()
                }
            } catch (e: Exception) {
                Log.e(TAG, "observePinnedFamilies Exception", e)
            }
        }
    }

    private fun refreshList() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val query = binding.etSearch.text.toString().trim()
                val pinnedEntities = database.familyDao().getAllPinnedOnce()
                val pinnedIds = pinnedEntities.map { it.id }.toSet()

                // search
                val filteredList = if (query.isEmpty()) {
                    currentApiList
                } else {
                    currentApiList.filter { it.name.contains(query, ignoreCase = true) }
                }

                val pinnedData = filteredList.filter { item -> pinnedIds.contains(item.id) }
                val unpinnedData = filteredList.filter { item -> !pinnedIds.contains(item.id) }

                pinnedAdapter.setData(pinnedData, pinnedIds)
                allAdapter.setData(unpinnedData, pinnedIds)

                binding.pinnedLabel.visibility = if (pinnedData.isEmpty()) View.GONE else View.VISIBLE
                binding.familiesLabel.visibility = if (unpinnedData.isEmpty()) View.GONE else View.VISIBLE
            } catch (e: Exception) {
                Log.e(TAG, "refreshList Exception", e)
            }
        }
    }

    private fun togglePin(family: FamilyItem) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val dao = database.familyDao()
                val entity = PinnedFamilyEntity(family.id, family.name, family.iconUrl)

                if (dao.isPinned(family.id)) {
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
