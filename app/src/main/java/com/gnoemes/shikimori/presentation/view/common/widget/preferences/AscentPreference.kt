package com.gnoemes.shikimori.presentation.view.common.widget.preferences

import android.content.Context
import android.content.res.TypedArray
import android.util.AttributeSet
import androidx.annotation.StyleRes
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.databinding.ViewAscentPreferenceBinding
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
        return a.getInt(index, R.style.AscentStyle_Auto)
    }

    override fun onSetInitialValue(defaultValue: Any?) {
        if (defaultValue is Int) setAscentStyle(styleOf(defaultValue))
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.itemView.isClickable = false
        val binding = ViewAscentPreferenceBinding.bind(holder.itemView)
        with(binding) {
            ascentSummaryView.text = context.getString(R.string.settings_theme_ascent_auto_summary)
            ascentSummaryView.visibleIf { ascentStyle == R.style.AscentStyle_Auto }
            var id = getIdFromStyle(ascentStyle)
            chipGroup.check(id)
            chipGroup.setOnCheckedChangeListener { group, checkedId ->
                if (checkedId == -1) group.check(id)
                else id = checkedId
                ascentStyle = getStyleFromId(checkedId)
            }
        }
    }

    fun setAscentStyle(@StyleRes ascentStyle: Int) {
        this.ascentStyle = ascentStyle

        notifyChanged()
        persistInt(indexOf(ascentStyle))
    }

    fun getAscentStyle(): Int = ascentStyle

    private fun styleOf(index: Int): Int = when (index) {
        0 -> R.style.AscentStyle_Red
        1 -> R.style.AscentStyle_Orange
        2 -> R.style.AscentStyle_Yellow
        3 -> R.style.AscentStyle_Green
        4 -> R.style.AscentStyle_Cyan
        5 -> R.style.AscentStyle_Blue
        6 -> R.style.AscentStyle_Purple
        else -> R.style.AscentStyle_Auto
    }

    private fun indexOf(@StyleRes ascentStyle: Int): Int = when (ascentStyle) {
        R.style.AscentStyle_Red -> 0
        R.style.AscentStyle_Orange -> 1
        R.style.AscentStyle_Yellow -> 2
        R.style.AscentStyle_Green -> 3
        R.style.AscentStyle_Cyan -> 4
        R.style.AscentStyle_Blue -> 5
        R.style.AscentStyle_Purple -> 6
        else -> 7
    }

    private fun getIdFromStyle(@StyleRes style: Int): Int = when (style) {
        R.style.AscentStyle_Auto -> R.id.autoView
        R.style.AscentStyle_Red -> R.id.redView
        R.style.AscentStyle_Orange -> R.id.orangeView
        R.style.AscentStyle_Yellow -> R.id.yellowView
        R.style.AscentStyle_Green -> R.id.greenView
        R.style.AscentStyle_Cyan -> R.id.cyanView
        R.style.AscentStyle_Blue -> R.id.blueView
        R.style.AscentStyle_Purple -> R.id.purpleView
        else -> 0
    }

    private fun getStyleFromId(id: Int): Int = when (id) {
        R.id.autoView -> R.style.AscentStyle_Auto
        R.id.redView -> R.style.AscentStyle_Red
        R.id.orangeView -> R.style.AscentStyle_Orange
        R.id.yellowView -> R.style.AscentStyle_Yellow
        R.id.greenView -> R.style.AscentStyle_Green
        R.id.cyanView -> R.style.AscentStyle_Cyan
        R.id.blueView -> R.style.AscentStyle_Blue
        R.id.purpleView -> R.style.AscentStyle_Purple
        else -> 0
    }
}