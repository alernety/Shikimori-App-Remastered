package com.gnoemes.shikimori.presentation.view.common.fragment

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.presentation.view.base.fragment.ComposeBottomSheetDialogFragment
import com.gnoemes.shikimori.presentation.view.base.fragment.SheetTopBar
import com.gnoemes.shikimori.ui.details.DialogDivider
import com.gnoemes.shikimori.utils.dimenAttr
import com.gnoemes.shikimori.utils.withArgs

class DescriptionDialogFragment : ComposeBottomSheetDialogFragment() {

    companion object {
        fun newInstance(title: String? = null, titleRes: Int = 0, text: String? = null) = DescriptionDialogFragment().withArgs {
            putString(ARGUMENT_TITLE, title)
            putInt(ARGUMENT_TITLE_ID, titleRes)
            putString(ARGUMENT_TEXT, text)
        }

        private const val ARGUMENT_TITLE = "ARGUMENT_TITLE"
        private const val ARGUMENT_TITLE_ID = "ARGUMENT_TITLE_ID"
        private const val ARGUMENT_TEXT = "ARGUMENT_TEXT"
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        peekHeight = context.dimenAttr(android.R.attr.actionBarSize)
    }

    @Composable
    override fun SheetContent() {
        val title = arguments?.getString(ARGUMENT_TITLE)
        val titleRes = arguments?.getInt(ARGUMENT_TITLE_ID) ?: 0
        val text = arguments?.getString(ARGUMENT_TEXT)
        Column(modifier = Modifier.fillMaxWidth()) {
            SheetTopBar(title ?: if (titleRes != 0) stringResource(titleRes) else "") { dismiss() }
            DialogDivider()
            Text(
                text = text ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}