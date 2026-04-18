package com.nimons360.ui.home

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.nimons360.R
import com.nimons360.data.remote.RetrofitClient
import com.nimons360.data.repository.FamilyRepository
import com.nimons360.data.repository.ProfileRepository
import kotlinx.coroutines.launch

class HomeFragment : Fragment(R.layout.home_activity) {
	private var host: Host? = null
	private lateinit var profileRepository: ProfileRepository
	private lateinit var familyRepository: FamilyRepository

	private lateinit var profileInitialView: TextView
	private lateinit var myFamiliesList: RecyclerView
	private lateinit var discoverFamiliesList: RecyclerView
	private lateinit var myFamiliesAdapter: HomeMyFamiliesAdapter
	private lateinit var discoverFamiliesAdapter: HomeDiscoverFamiliesAdapter

	override fun onAttach(context: Context) {
		super.onAttach(context)
		host = activity as? Host ?: context as? Host
	}

	override fun onDetach() {
		host = null
		super.onDetach()
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)

		profileRepository = ProfileRepository(
			apiService = RetrofitClient.profileApiService(requireContext().applicationContext)
		)
		familyRepository = FamilyRepository(
			apiService = RetrofitClient.familyApiService(requireContext().applicationContext)
		)

		bindViews(view)
		setupLists()
		loadHomeData()

		val profileIcon = view.findViewById<View>(R.id.home_profile_icon)
		profileIcon.isClickable = true
		profileIcon.isFocusable = true
		profileIcon.setOnClickListener {
			Log.d(TAG, "home_profile_icon clicked")
			(activity as? Host ?: host)?.onHomeProfileIconClicked()
		}
	}

	private fun bindViews(root: View) {
		profileInitialView = root.findViewById(R.id.home_profile_icon)
		myFamiliesList = root.findViewById(R.id.home_my_families_list)
		discoverFamiliesList = root.findViewById(R.id.home_discover_families_list)
	}

	private fun setupLists() {
		myFamiliesAdapter = HomeMyFamiliesAdapter { familyId ->
			host?.onHomeFamilySelected(familyId)
		}
		discoverFamiliesAdapter = HomeDiscoverFamiliesAdapter { familyId ->
			host?.onHomeFamilySelected(familyId)
		}

		myFamiliesList.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
		myFamiliesList.adapter = myFamiliesAdapter

		discoverFamiliesList.layoutManager = LinearLayoutManager(requireContext())
		discoverFamiliesList.adapter = discoverFamiliesAdapter
	}

	private fun loadHomeData() {
		loadProfileInitial()
		loadMyFamilies()
		loadDiscoverFamilies()
	}

	private fun loadProfileInitial() {
		viewLifecycleOwner.lifecycleScope.launch {
			profileRepository.getProfile()
				.onSuccess { profile ->
					val initial = profile.fullName.take(1).uppercase()
					profileInitialView.text = initial
				}
				.onFailure { error ->
					Log.e(TAG, "loadProfileInitial failed", error)
				}
		}
	}

	private fun loadMyFamilies() {
		viewLifecycleOwner.lifecycleScope.launch {
			familyRepository.getMyFamilies()
				.onSuccess { families ->
					myFamiliesAdapter.submitList(families)
				}
				.onFailure { error ->
					Log.e(TAG, "loadMyFamilies failed", error)
				}
		}
	}

	private fun loadDiscoverFamilies() {
		viewLifecycleOwner.lifecycleScope.launch {
			familyRepository.getDiscoverFamilies()
				.onSuccess { families ->
					discoverFamiliesAdapter.submitList(families)
				}
				.onFailure { error ->
					Log.e(TAG, "loadDiscoverFamilies failed", error)
				}
		}
	}

	interface Host {
		fun onHomeProfileIconClicked()
		fun onHomeFamilySelected(familyId: Int)
	}

	companion object {
		private const val TAG = "HomeFragment"
	}
}


