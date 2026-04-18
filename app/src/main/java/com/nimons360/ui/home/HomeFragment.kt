package com.nimons360.ui.home

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.fragment.app.Fragment
import com.nimons360.R

class HomeFragment : Fragment(R.layout.home_activity)

{
	private var host: Host? = null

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

		val profileIcon = view.findViewById<View>(R.id.home_profile_icon)
		profileIcon.isClickable = true
		profileIcon.isFocusable = true
		profileIcon.setOnClickListener {
			Log.d(TAG, "home_profile_icon clicked")
			(activity as? Host ?: host)?.onHomeProfileIconClicked()
		}
	}

	interface Host {
		fun onHomeProfileIconClicked() {

		}
	}

	companion object {
		private const val TAG = "HomeFragment"
	}
}


