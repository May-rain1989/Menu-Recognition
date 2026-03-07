package com.example.menurecognition

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.FlexboxLayout

class GroupLineAdapter(
    private var data: List<UiGroupLine>
) : RecyclerView.Adapter<GroupLineAdapter.VH>() {

    private val bubbleColorMap: Map<String, Int> = mapOf(

        // 红色
        "Wagyu slice" to R.drawable.bg_bubble_red,
        "A5" to R.drawable.bg_bubble_red,
        "MS 9+" to R.drawable.bg_bubble_red,
        "Angus" to R.drawable.bg_bubble_red,
        "Beef mince" to R.drawable.bg_bubble_red,


        // 蓝色（海鲜）
        "King salmon" to R.drawable.bg_bubble_blue,
        "Tooth fish" to R.drawable.bg_bubble_blue,
        "Green Lip Abalone" to R.drawable.bg_bubble_blue,
        "Lobster" to R.drawable.bg_bubble_blue,

        // 绿色
        "Lime" to R.drawable.bg_bubble_green,
        "Wakame" to R.drawable.bg_bubble_green,
        "Asparagus and Baby Corn" to R.drawable.bg_bubble_green,
        "Chopped Vegetables" to R.drawable.bg_bubble_green,

        // 米色
        "Fried Rice" to R.drawable.bg_bubble_beige,
        "Diced prawns" to R.drawable.bg_bubble_beige,
        "Fennel" to R.drawable.bg_bubble_beige,
        "Potstick Gyoza" to R.drawable.bg_bubble_beige,
        "Enoki mushrooms" to R.drawable.bg_bubble_beige,
        "Silken Tofu" to R.drawable.bg_bubble_beige,
        // 黄色
        "Teriyaki Chicken" to R.drawable.bg_bubble_yellow,
        "Steamed Egg" to R.drawable.bg_bubble_yellow,
        "Foie Gras" to R.drawable.bg_bubble_yellow



    )

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val container: FlexboxLayout = itemView.findViewById(R.id.bubbleContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_group_line, parent, false)
        return VH(v)
    }

    override fun getItemCount() = data.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val group = data[position]
        val ctx = holder.itemView.context
        val inflater = LayoutInflater.from(ctx)

        holder.container.removeAllViews()

        group.bubbles.forEach { bubble ->
            val bubbleView = inflater.inflate(R.layout.item_bubble, holder.container, false)

            bubbleView.findViewById<TextView>(R.id.tvName).text = bubble.name
            bubbleView.findViewById<TextView>(R.id.tvQty).text = bubble.qty.toString()

            // 👇 关键：根据名字决定颜色
            val bgRes = bubbleBackgroundRes(bubble.name)
            bubbleView.setBackgroundResource(bgRes)

            val textColor = holder.itemView.context.getColor(
                bubbleTextColorRes(bgRes)
            )

            bubbleView.findViewById<TextView>(R.id.tvName).setTextColor(textColor)
            bubbleView.findViewById<TextView>(R.id.tvQty).setTextColor(textColor)
            bubbleView.findViewById<TextView>(R.id.tvMul).setTextColor(textColor)

            val lp = FlexboxLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 12, 12)
            }

            holder.container.addView(bubbleView, lp)
        }
    }
    private fun bubbleBackgroundRes(name: String): Int {
        return bubbleColorMap[name] ?: R.drawable.bg_bubble_gray
    }

    private fun bubbleTextColorRes(backgroundRes: Int): Int {
        return when (backgroundRes) {
            R.drawable.bg_bubble_red,
            R.drawable.bg_bubble_blue,
            R.drawable.bg_bubble_green ->
                android.R.color.white   // 深色背景用白字

            else ->
                android.R.color.black   // 浅色背景用黑字
        }
    }
    fun updateData(newData: List<UiGroupLine>) {
        data = newData
        notifyDataSetChanged()
    }
}