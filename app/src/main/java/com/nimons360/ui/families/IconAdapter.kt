package com.nimons360.ui.families

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.nimons360.R
import com.nimons360.databinding.ItemFamilyIconBinding

class IconAdapter(
    private val iconUrls: List<String>,
    private val onIconClick: (String) -> Unit
) : RecyclerView.Adapter<IconAdapter.IconViewHolder>() {

    private var selectedPosition = -1

    inner class IconViewHolder(private val binding: ItemFamilyIconBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(url: String, position: Int) {
            Glide.with(itemView.context)
                .load(url)
                .into(binding.ivIcon)

            if (selectedPosition == position) {
                binding.containerIcon.setBackgroundResource(R.drawable.icon_selected)
            } else {
                binding.containerIcon.setBackgroundResource(R.drawable.icon_default)
            }

            itemView.setOnClickListener {
                val currentPosition = bindingAdapterPosition
                if (currentPosition == RecyclerView.NO_POSITION) return@setOnClickListener

                val previousPosition = selectedPosition
                selectedPosition = currentPosition
                
                notifyItemChanged(previousPosition)
                notifyItemChanged(selectedPosition)
                
                onIconClick(url)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IconViewHolder {
        val binding = ItemFamilyIconBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return IconViewHolder(binding)
    }

    override fun onBindViewHolder(holder: IconViewHolder, position: Int) {
        holder.bind(iconUrls[position], position)
    }

    override fun getItemCount() = iconUrls.size
}
