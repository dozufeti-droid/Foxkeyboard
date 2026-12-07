package unicode.sinhala.keyboard

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import unicode.sinhala.keyboard.ai.FoxTargetLanguage

/** Local, recycled two-column picker. No translation work, network calls or prompt loading. */
internal class FoxLanguageGridAdapter(
    private var selected: FoxTargetLanguage,
    private val onSelect: (FoxTargetLanguage) -> Unit
) : RecyclerView.Adapter<FoxLanguageGridAdapter.Holder>() {
    private val languages = FoxTargetLanguage.values()

    class Holder(
        val card: LinearLayout, val title: TextView, val nativeName: TextView
    ) : RecyclerView.ViewHolder(card)

    override fun getItemCount(): Int = languages.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val context = parent.context
        fun dp(n: Int) = (n * context.resources.displayMetrics.density + 0.5f).toInt()
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(5), dp(10), dp(5))
            layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(62)).apply {
                setMargins(dp(4), dp(4), dp(4), dp(4))
            }
            isFocusable = true
            isClickable = true
        }
        val title = TextView(context).apply {
            textSize = 13f
            setTextColor(Color.rgb(240, 244, 246))
            setTypeface(typeface, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val nativeName = TextView(context).apply {
            textSize = 11f
            setTextColor(Color.rgb(176, 190, 197))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        card.addView(title, LinearLayout.LayoutParams(-1, -2))
        card.addView(nativeName, LinearLayout.LayoutParams(-1, -2))
        val holder = Holder(card, title, nativeName)
        card.setOnClickListener {
            val index = holder.bindingAdapterPosition
            if (index != RecyclerView.NO_POSITION) onSelect(languages[index])
        }
        return holder
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val language = languages[position]
        val active = language == selected
        val density = holder.card.resources.displayMetrics.density
        holder.title.text = language.buttonLabel
        holder.nativeName.text = if (active) "${language.nativeLabel}  ✓" else language.nativeLabel
        holder.card.isSelected = active
        holder.card.contentDescription = "${language.label}, ${language.nativeLabel}" + if (active) ", selected" else ""
        holder.card.background = GradientDrawable().apply {
            cornerRadius = 12f * density
            setColor(if (active) Color.rgb(54, 89, 110) else Color.rgb(55, 67, 75))
            setStroke((density * if (active) 2 else 1).toInt().coerceAtLeast(1),
                if (active) Color.rgb(144, 202, 249) else Color.rgb(67, 81, 91))
        }
    }

    fun updateSelection(value: FoxTargetLanguage) {
        if (value == selected) return
        val previous = selected.ordinal
        selected = value
        notifyItemChanged(previous)
        notifyItemChanged(value.ordinal)
    }
}
