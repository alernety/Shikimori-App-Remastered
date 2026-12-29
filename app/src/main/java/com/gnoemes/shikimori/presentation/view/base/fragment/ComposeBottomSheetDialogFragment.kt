package com.gnoemes.shikimori.presentation.view.base.fragment

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color.Companion.Unspecified
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.drawable
import com.gnoemes.shikimori.utils.getCurrentAscentTheme
import com.gnoemes.shikimori.utils.wrapTheme
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog

abstract class ComposeBottomSheetDialogFragment : DialogFragment() {

    open var autoExpand = true

    var peekHeight = -1

    @Composable
    abstract fun SheetContent()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
            ComposeView(requireContext()).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent { ShikimoriAppTheme { SheetContent() } }
            }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
            BottomSheetDialog(
                    requireContext().wrapTheme(com.google.android.material.R.style.ThemeOverlay_Material3_BottomSheetDialog),
                    requireContext().getCurrentAscentTheme
            ).apply {
                isCancelable = true
                setCanceledOnTouchOutside(true)
                setOnShowListener {
                    val sheet = findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)!!
                    sheet.background = context.drawable(R.drawable.bg_rate_dialog_window)

                    if (peekHeight == -1) {
                        sheet.layoutParams = sheet.layoutParams.apply { height = ViewGroup.LayoutParams.MATCH_PARENT }
                    } else {
                        BottomSheetBehavior.from(sheet).peekHeight = peekHeight
                    }

                    window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

                    if (autoExpand) {
                        BottomSheetBehavior.from(sheet).state = BottomSheetBehavior.STATE_EXPANDED
                    }

                    BottomSheetBehavior.from(sheet).skipCollapsed = true

                    findViewById<View>(com.google.android.material.R.id.touch_outside)?.setOnClickListener {
                        if (isCancelable) {
                            BottomSheetBehavior.from(sheet).state = BottomSheetBehavior.STATE_HIDDEN
                        }
                    }
                }
            }
}

@Composable
internal fun SheetTopBar(title: String, onClose: (() -> Unit)? = null) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                contentAlignment = Alignment.TopCenter
        ) {
            Icon(
                    painter = painterResource(R.drawable.ic_knob),
                    contentDescription = null,
                    tint = Unspecified
            )
        }
        Row(
                modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
            )
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}