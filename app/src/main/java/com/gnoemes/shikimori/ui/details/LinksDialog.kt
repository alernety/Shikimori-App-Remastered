package com.gnoemes.shikimori.ui.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.domain.Link
import com.gnoemes.shikimori.entity.common.presentation.DetailsAction

@Composable
internal fun LinksDialog(
        dialog: DetailsDialog.Links,
        onDismiss: () -> Unit,
        onAction: (DetailsAction) -> Unit
) {
    DialogScaffold(
            onDismiss = onDismiss,
            title = stringResource(R.string.common_links),
            navigationIcon = {
                IconButton(onClick = onDismiss) {
                    Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
    ) {
        Column(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            dialog.links.forEach { link ->
                LinkRow(link = link, onDismiss = onDismiss, onAction = onAction)
            }
        }
    }
}

@Composable
private fun LinkRow(link: Link, onDismiss: () -> Unit, onAction: (DetailsAction) -> Unit) {
    Surface(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(4.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
                modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onAction(DetailsAction.Link(link.url, false))
                            onDismiss()
                        }
                        .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                    text = link.name.orEmpty(),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                onAction(DetailsAction.Link(link.url, true))
                onDismiss()
            }) {
                Icon(
                        painter = painterResource(R.drawable.ic_sharing),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}