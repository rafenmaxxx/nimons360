package com.nimons360.ui.families

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.nimons360.R

class IconAdapter (
    private val iconUrls: List<String>,
    private val onIconClick: (String) -> Unit
) : RecyclerView.Adapter<IconAdapter.IconViewHolder>(){
    private  var selectedPosition=-1
    inner class IconViewHolder(view: View): RecyclerView.ViewHolder(view){
        val ivIcon: ImageView=view.findViewById(R.id.ivIcon)
        val container: View=view.findViewById(R.id.containerIcon)
    }

    override  fun onCreateViewHolder(parent: ViewGroup,viewType: Int): IconViewHolder{
        val view= LayoutInflater.from(parent.context)
            .inflate(R.layout.item_family_icon,parent,false)
        return IconViewHolder(view)
    }

    override fun onBindViewHolder(holder: IconViewHolder, position: Int) {
        val url=iconUrls[position]
        Glide.with(holder.itemView.context)
            .load(url)
            .into(holder.ivIcon)
        if (selectedPosition==position){
            holder.container.setBackgroundResource((R.drawable.icon_selected))
        } else {
            holder.container.setBackgroundResource((R.drawable.icon_default))
        }
        holder.itemView.setOnClickListener {
            val previousPosition=selectedPosition
            selectedPosition=holder.adapterPosition
            notifyItemChanged(previousPosition)
            notifyItemChanged(selectedPosition)
            onIconClick(url)
        }
    }

    override fun getItemCount() = iconUrls.size

}