package com.gnoemes.shikimori.presentation.view.common.widget.preferences

import android.content.Context
import android.content.res.TypedArray
import android.util.AttributeSet
import androidx.annotation.StyleRes
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.databinding.ViewAscentPreferenceBinding
import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import com.gnoemes.shikimori.utils.ThemeStyles
import com.gnoemes.shikimori.utils.visibleIf

class AscentPreference @JvmOverloads constructor(context: Context,
                                                 attrs: AttributeSet? = null,
                                                 defStyleInt: Int = 0
) : Preference(context, attrs, defStyleInt) {

    private var ascentStyle: Int = R.style.AscentStyle_Auto

    init {
        layoutResource = R.layout.view_ascent_preference
    }

    override fun onGetDefaultValue(a: TypedArray, index: Int): Any {
        return a.getInt(index, AscentTheme.AUTO.index)
    }

    override fun onSetInitialValue(defaultValue: Any?) {
        if (defaultValue is Int) setAscentStyle(ThemeStyles.ascentStyleOf(defaultValue))
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.itemView.isClickable = false
        val binding = ViewAscentPreferenceBinding.bind(holder.itemView)
        with(binding) {
            ascentSummaryView.text = context.getString(R.string.settings_theme_ascent_auto_summary)
            ascentSummaryView.visibleIf { ascentStyle == R.style.AscentStyle_Auto }
            var id = ThemeStyles.ascentIdFromStyle(ascentStyle)
            chipGroup.check(id)
            chipGroup.setOnCheckedChangeListener { group, checkedId ->
                if (checkedId == -1) group.check(id)
                else id = checkedId
                ascentStyle = ThemeStyles.ascentStyleFromId(checkedId)
            }
        }
    }

    fun setAscentStyle(@StyleRes ascentStyle: Int) {
        this.ascentStyle = ascentStyle

        notifyChanged()
        persistInt(ThemeStyles.ascentIndexOf(ascentStyle))
    }

    fun getAscentStyle(): Int = ascentStyle
}