package com.gnoemes.shikimori.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R

const val CHANGELOG_TITLE_TAG = "changelog_title"
const val CHANGELOG_BODY_TAG = "changelog_body"
const val CHANGELOG_DOWNLOAD_TAG = "changelog_download"
const val CHANGELOG_CLOSE_TAG = "changelog_close"

@Composable
fun ChangelogSheet(
        version: String,
        changelog: String?,
        apkUrl: String?,
        onDownload: () -> Unit,
        onClose: () -> Unit
) {
    val linkColor = MaterialTheme.colorScheme.primary
    val baseSize = MaterialTheme.typography.bodyMedium.fontSize
    val body = remember(changelog, linkColor, baseSize) { renderChangelogMarkdown(changelog, linkColor, baseSize) }
    val emptyMessage = stringResource(R.string.update_changelog_empty)
    val uriHandler = LocalUriHandler.current

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
        Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                    text = stringResource(R.string.update_changelog_title, version),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(vertical = 8.dp).testTag(CHANGELOG_TITLE_TAG)
            )
            IconButton(onClick = onClose, modifier = Modifier.testTag(CHANGELOG_CLOSE_TAG)) {
                Icon(Icons.Filled.Close, contentDescription = null)
            }
        }

        Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(bottom = 8.dp)
        ) {
            if (body.text.isBlank()) {
                Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.testTag(CHANGELOG_BODY_TAG)
                )
            } else {
                ClickableText(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        onClick = { offset ->
                            body.getStringAnnotations(CHANGELOG_LINK_TAG, offset, offset)
                                    .firstOrNull()?.item?.let(uriHandler::openUri)
                        },
                        modifier = Modifier.testTag(CHANGELOG_BODY_TAG)
                )
            }
        }

        if (!apkUrl.isNullOrBlank()) {
            Button(
                    onClick = onDownload,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp).testTag(CHANGELOG_DOWNLOAD_TAG)
            ) {
                Text(stringResource(R.string.update_action_download), textAlign = TextAlign.Center)
            }
        }
    }
}