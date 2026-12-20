package com.gnoemes.shikimori.presentation.view.series

import android.app.Dialog
import android.os.Bundle
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.SettingsExtras
import com.gnoemes.shikimori.entity.series.domain.PlayerType
import com.gnoemes.shikimori.presentation.view.base.fragment.MvpDialogFragment
import com.gnoemes.shikimori.utils.putSetting

class PlayerSelectDialog : MvpDialogFragment() {

    private var callback: Callback? = null

    companion object {
        fun newInstance() = PlayerSelectDialog()
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {

        callback = parentFragment as? Callback

        val players = resources!!.getStringArray(R.array.players)
        val checkBox = MaterialCheckBox(context!!).apply {
            setText(R.string.common_remember_choice)
            val h = (24 * resources!!.displayMetrics.density).toInt()
            val v = (8 * resources!!.displayMetrics.density).toInt()
            setPadding(h, v, h, v)
        }

        lateinit var dialog: Dialog
        dialog = MaterialAlertDialogBuilder(context!!)
            .setView(checkBox)
            .setItems(players) { _, which ->
                putSetting(SettingsExtras.IS_REMEMBER_PLAYER, !checkBox.isChecked)
                callback?.onPlayerSelected(PlayerType.values()[which])
                dialog.dismiss()
            }
            .create()

        return dialog
    }

    interface Callback {
        fun onPlayerSelected(playerType: PlayerType)
    }
}