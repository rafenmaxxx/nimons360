package com.nimons360.ui.families

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.nimons360.data.model.family.MemberDetail
import com.nimons360.databinding.ItemMemberBinding

class MemberAdapter(
    private val members: List<MemberDetail>,
    private val isMember: Boolean,
    private val currentUserEmail: String? = null
) : RecyclerView.Adapter<MemberAdapter.MemberViewHolder>() {

    private val sortedMembers = if (currentUserEmail != null) {
        members.sortedByDescending { it.email == currentUserEmail }
    } else {
        members
    }

    inner class MemberViewHolder(private val binding: ItemMemberBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(member: MemberDetail) {
            binding.tvMemberName.text = member.fullName
            binding.tvMemberEmail.text = member.email

            binding.tvLabelYou.visibility = if (member.email == currentUserEmail) {
                View.VISIBLE
            } else {
                View.GONE
            }

            binding.root.alpha = if (isMember) 1.0f else 0.5f

            val initial = if (member.fullName.isNotEmpty()) {
                member.fullName.take(1).uppercase()
            } else {
                "?"
            }
            binding.tvAvatarInitial.text = initial
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemberViewHolder {
        val binding = ItemMemberBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MemberViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MemberViewHolder, position: Int) {
        holder.bind(sortedMembers[position])
    }

    override fun getItemCount(): Int = sortedMembers.size
}
