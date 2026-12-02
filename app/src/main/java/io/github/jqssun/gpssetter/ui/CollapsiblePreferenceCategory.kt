package io.github.jqssun.gpssetter.ui

import android.content.Context
import android.util.AttributeSet
import android.util.TypedValue
import android.widget.TextView
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceViewHolder
import io.github.jqssun.gpssetter.R

class CollapsiblePreferenceCategory @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : PreferenceCategory(context, attrs) {
    private val sectionTitle = title

    var isExpanded = false
        private set

    var onExpansionRequested: ((CollapsiblePreferenceCategory, Boolean) -> Unit)? = null

    init {
        isSelectable = true
    }

    override fun isEnabled(): Boolean = true

    override fun onClick() {
        onExpansionRequested?.invoke(this, !isExpanded) ?: setExpanded(!isExpanded)
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.findViewById(android.R.id.title)?.let { titleView ->
            if (titleView is TextView) {
                titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
            }
        }
        val state = if (isExpanded) {
            R.string.settings_section_expanded
        } else {
            R.string.settings_section_collapsed
        }
        holder.itemView.contentDescription = context.getString(
            R.string.settings_section_accessibility,
            sectionTitle,
            context.getString(state)
        )
    }

    fun setExpanded(expanded: Boolean) {
        val changed = isExpanded != expanded
        isExpanded = expanded
        title = context.getString(
            if (expanded) R.string.settings_section_expanded_title
            else R.string.settings_section_collapsed_title,
            sectionTitle
        )
        for (index in 0 until preferenceCount) {
            getPreference(index).isVisible = expanded
        }
        if (changed) notifyChanged()
    }
}
