package com.nimons360.ui.home

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.nimons360.R
import com.nimons360.data.model.family.FamilyItem

object HomeMemberBubbleBinder {

    private val memberBubbleColors = intArrayOf(
        R.color.home_member_blue,
        R.color.home_member_red,
        R.color.home_member_green,
        R.color.home_member_purple,
        R.color.home_member_orange,
        R.color.home_member_magenta
    )

    fun bind(container: LinearLayout, item: FamilyItem) {
        container.removeAllViews()

        val names = item.members
            .mapNotNull { member ->
                member.fullName?.takeIf { it.isNotBlank() }
                    ?: member.name?.takeIf { it.isNotBlank() }
                    ?: member.email?.substringBefore("@").takeIf { !it.isNullOrBlank() }
            }

        val memberCount = item.memberCount ?: names.size
        if (memberCount <= 0 || names.isEmpty()) {
            container.visibility = android.view.View.GONE
            return
        }

        container.visibility = android.view.View.VISIBLE

        if (memberCount <= 4) {
            names.take(memberCount).forEachIndexed { index, name ->
                container.addView(createInitialBubble(container.context, name, index, false, 0))
            }
            return
        }

        names.take(3).forEachIndexed { index, name ->
            container.addView(createInitialBubble(container.context, name, index, false, 0))
        }
        val othersCount = memberCount - 3
        container.addView(createInitialBubble(container.context, "+$othersCount", 3, true, othersCount))
    }

    private fun createInitialBubble(
        context: Context,
        value: String,
        index: Int,
        isCountBubble: Boolean,
        othersCount: Int
    ): TextView {
        val bubble = TextView(context)
        bubble.layoutParams = LinearLayout.LayoutParams(dp(context, 26), dp(context, 26)).apply {
            marginStart = if (index == 0) 0 else dp(context, -6)
        }
        bubble.gravity = Gravity.CENTER
        bubble.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        bubble.setTypeface(null, Typeface.BOLD)
        bubble.setBackgroundResource(R.drawable.home_member_circle)

        if (isCountBubble) {
            bubble.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.home_member_gray))
            bubble.setTextColor(ContextCompat.getColor(context, R.color.teks_hitam_agak_abu))
            bubble.text = "+$othersCount"
        } else {
            val initial = value.take(1).uppercase()
            val colorRes = memberBubbleColors[index % memberBubbleColors.size]
            bubble.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, colorRes))
            bubble.setTextColor(ContextCompat.getColor(context, R.color.putih_terang))
            bubble.text = initial
        }

        return bubble
    }

    private fun dp(context: Context, value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
    }
}


