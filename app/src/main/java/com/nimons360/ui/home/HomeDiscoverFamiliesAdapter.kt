package com.nimons360.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.nimons360.R
import com.nimons360.data.model.family.FamilyItem

class HomeDiscoverFamiliesAdapter(
    private val onFamilyClick: (Int) -> Unit
) : RecyclerView.Adapter<HomeDiscoverFamiliesAdapter.ViewHolder>() {

    private val items = mutableListOf<FamilyItem>()

    fun submitList(newItems: List<FamilyItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_home_discover_family, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], isLast = position == items.lastIndex)
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val rowRoot: View = itemView.findViewById(R.id.discover_row_root)
        private val iconView: ImageView = itemView.findViewById(R.id.discover_icon)
        private val nameView: TextView = itemView.findViewById(R.id.discover_name)
        private val bubbleContainer: LinearLayout = itemView.findViewById(R.id.discover_member_bubbles)
        private val joinButton: Button = itemView.findViewById(R.id.discover_join)
        private val divider: View = itemView.findViewById(R.id.discover_divider)

        fun bind(item: FamilyItem, isLast: Boolean) {
            nameView.text = item.name
            Glide.with(itemView)
                .load(item.iconUrl)
                .placeholder(R.drawable.logo)
                .into(iconView)

            HomeMemberBubbleBinder.bind(bubbleContainer, item)
            divider.visibility = if (isLast) View.GONE else View.VISIBLE

            val clickAction = View.OnClickListener { onFamilyClick(item.id) }
            joinButton.setOnClickListener(clickAction)
            rowRoot.setOnClickListener(clickAction)
        }
    }
}

