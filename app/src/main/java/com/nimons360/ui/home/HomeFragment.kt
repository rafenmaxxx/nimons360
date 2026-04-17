package com.nimons360.ui.home

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.nimons360.R

class HomeFragment : Fragment(R.layout.home_activity)

{
	private var host: Host? = null

	override fun onAttach(context: Context) {
		super.onAttach(context)
		host = context as? Host
	}

	override fun onDetach() {
		host = null
		super.onDetach()
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)

		view.findViewById<View>(R.id.home_profile_icon).setOnClickListener {
			host?.onHomeProfileIconClicked()
		}
	}

	interface Host {
		fun onHomeProfileIconClicked()
	}
}


