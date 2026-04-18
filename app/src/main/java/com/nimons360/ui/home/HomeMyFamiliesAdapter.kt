package com.nimons360.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.nimons360.R
import com.nimons360.data.model.family.FamilyItem

class HomeMyFamiliesAdapter(
    private val onFamilyClick: (Int) -> Unit
) : RecyclerView.Adapter<HomeMyFamiliesAdapter.ViewHolder>() {

    private val items = mutableListOf<FamilyItem>()

    fun submitList(newItems: List<FamilyItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_home_my_family, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val iconView: ImageView = itemView.findViewById(R.id.my_family_icon)
        private val nameView: TextView = itemView.findViewById(R.id.my_family_name)
        private val memberCountView: TextView = itemView.findViewById(R.id.my_family_member_count)
        private val bubbleContainer: LinearLayout = itemView.findViewById(R.id.my_family_member_bubbles)

        fun bind(item: FamilyItem) {
            nameView.text = item.name
            Glide.with(itemView)
                .load(item.iconUrl)
                .placeholder(R.drawable.logo)
                .into(iconView)

            val memberCount = item.memberCount ?: item.members.size
            if (memberCount > 0) {
                memberCountView.visibility = View.VISIBLE
                memberCountView.text = "$memberCount members"
            } else {
                memberCountView.visibility = View.GONE
            }

            HomeMemberBubbleBinder.bind(bubbleContainer, item)
            itemView.setOnClickListener { onFamilyClick(item.id) }
        }
    }
}

