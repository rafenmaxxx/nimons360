package com.nimons360.ui.families

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.nimons360.R
import com.nimons360.data.model.family.FamilyItem
import com.nimons360.databinding.ItemFamilyBinding

class FamilyAdapter(
    private val onPinClick: (FamilyItem) -> Unit,
    private val onItemClick: (FamilyItem) -> Unit
) : ListAdapter<FamilyItem, FamilyAdapter.FamilyViewHolder>(FamilyDiffCallback()) {

    private var pinnedIds = setOf<Int>()

    fun setPinnedIds(newPinnedIds: Set<Int>) {
        if (pinnedIds != newPinnedIds) {
            pinnedIds = newPinnedIds
            notifyItemRangeChanged(0, itemCount)
        }
    }

    inner class FamilyViewHolder(private val binding: ItemFamilyBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: FamilyItem) {
            binding.tvFamilyName.text = item.name
            Glide.with(itemView.context)
                .load(item.iconUrl)
                .placeholder(R.drawable.ic_launcher_background)
                .into(binding.ivFamilyIcon)

            val isPinned = pinnedIds.contains(item.id)
            
            binding.btnPin.setImageResource(
                if (isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin_outline
            )
            
            binding.btnPin.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(
                    itemView.context,
                    if (isPinned) R.color.biru else R.color.grey
                )
            )

            binding.btnPin.setOnClickListener { onPinClick(item) }
            itemView.setOnClickListener { onItemClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FamilyViewHolder {
        val binding = ItemFamilyBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return FamilyViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FamilyViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class FamilyDiffCallback : DiffUtil.ItemCallback<FamilyItem>() {
        override fun areItemsTheSame(oldItem: FamilyItem, newItem: FamilyItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: FamilyItem, newItem: FamilyItem): Boolean {
            return oldItem == newItem
        }
    }
}
