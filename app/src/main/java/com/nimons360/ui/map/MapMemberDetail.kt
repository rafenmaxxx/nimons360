package com.nimons360.ui.map

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.graphics.toColorInt
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.nimons360.R

class MapMemberDetail : BottomSheetDialogFragment() {

    companion object {
        private const val ARG_NAME = "NAME"
        private const val ARG_EMAIL = "EMAIL"
        private const val ARG_BATTERY = "BATTERY"
        private const val ARG_LOCATION = "LOCATION"
        private const val ARG_NETWORK = "NETWORK"


        fun newInstance(
            name: String,
            email: String,
            battery: String,
            location: String,
            network: String
        ): MapMemberDetail {
            return MapMemberDetail().apply {
                arguments = Bundle().apply {
                    putString(ARG_NAME, name)
                    putString(ARG_EMAIL, email)
                    putString(ARG_BATTERY, battery)
                    putString(ARG_LOCATION, location)
                    putString(ARG_NETWORK, network)
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.map_member_detail, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val name = arguments?.getString(ARG_NAME).orEmpty().ifBlank { "User" }
        val email = arguments?.getString(ARG_EMAIL).orEmpty().ifBlank { "-" }
        val initial = name.trim().firstOrNull()?.uppercase() ?: "U"
        val battery = arguments?.getString(ARG_BATTERY).orEmpty().ifBlank { "-" }
        val location = arguments?.getString(ARG_LOCATION).orEmpty().ifBlank { "-" }
        val network = arguments?.getString(ARG_NETWORK).orEmpty().ifBlank { "-" }

        val avatarContainer = view.findViewById<FrameLayout>(R.id.avatarContainer)

        avatarContainer.background?.mutate()?.setTint(getColorForName(name))

        view.findViewById<TextView?>(R.id.tvName)?.text = name
        view.findViewById<TextView?>(R.id.tvEmail)?.text = email
        view.findViewById<TextView?>(R.id.tvInitial)?.text = initial
        view.findViewById<TextView?>(R.id.tvBatteryValue)?.text = battery
        view.findViewById<TextView?>(R.id.tvLocationValue)?.text = location
        view.findViewById<TextView?>(R.id.tvNetworkValue)?.text = network

        view.findViewById<Button>(R.id.btnClose).setOnClickListener {
            dismiss()
        }
    }

    private fun getColorForName(name: String): Int {
        val colors = listOf(
            "#F44336", "#E91E63", "#9C27B0", "#673AB7",
            "#3F51B5", "#2196F3", "#03A9F4", "#00BCD4",
            "#009688", "#4CAF50", "#8BC34A", "#CDDC39"
        )
        val index = Math.floorMod(name.hashCode(), colors.size)
        return colors[index].toColorInt()
    }
}