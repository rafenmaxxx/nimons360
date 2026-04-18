package com.nimons360.ui.map

import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Button
import android.widget.FrameLayout
import androidx.core.graphics.toColorInt
import com.nimons360.R
class MapMemberDetail : BottomSheetDialogFragment() {

    companion object {
        fun newInstance(name: String, email: String): MapMemberDetail {
            val args = Bundle()
            args.putString("NAME", name)
            args.putString("EMAIL", email)
            val fragment = MapMemberDetail()
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.map_member_detail, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val name = arguments?.getString("NAME") ?: "User"
        val email = arguments?.getString("EMAIL") ?: ""

        val initial = name.take(1).uppercase()

        val tvInitial = view.findViewById<TextView>(R.id.tvInitial)
        val avatarContainer = view.findViewById<FrameLayout>(R.id.avatarContainer)
        val tvName = view.findViewById<TextView>(R.id.tvName)
        val tvEmail = view.findViewById<TextView>(R.id.tvEmail)

        view.findViewById<TextView>(R.id.tvName).text = name
        view.findViewById<TextView>(R.id.tvEmail).text = email

        tvInitial.text = initial
        tvName.text = name
        tvEmail.text = email

        val color = getColorForName(name)
        avatarContainer.background.setTint(color)

        view.findViewById<Button>(R.id.btnClose).setOnClickListener {
            dismiss()
        }
    }

    fun getColorForName(name: String): Int {
        val colors = listOf(
            "#F44336", "#E91E63", "#9C27B0", "#673AB7",
            "#3F51B5", "#2196F3", "#03A9F4", "#00BCD4",
            "#009688", "#4CAF50", "#8BC34A", "#CDDC39"
        )

        val hash = name.hashCode()
        val colorIndex = hash % colors.size
        return colors[colorIndex].toColorInt()
    }
}