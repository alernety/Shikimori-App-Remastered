package com.gnoemes.shikimori.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.shikimori.Content
import com.gnoemes.shikimori.entity.common.presentation.shikimori.ContentType
import com.gnoemes.shikimori.entity.common.presentation.shikimori.Link
import com.gnoemes.shikimori.entity.common.presentation.shikimori.Reply
import com.gnoemes.shikimori.entity.common.presentation.shikimori.ShikimoriViews
import com.gnoemes.shikimori.entity.common.presentation.shikimori.Text
import com.gnoemes.shikimori.utils.splitWithSavedNested
import kotlin.math.roundToInt

private const val LINK_TAG = "shikimori_link"
private const val COLLAPSED_HEIGHT_DP = 80
private const val EXPAND_BUTTON_HEIGHT_DP = 32

@Composable
fun DescriptionText(
        content: String?,
        onLinkClicked: (Type, Long) -> Unit,
        modifier: Modifier = Modifier
) {
    if (content.isNullOrBlank()) return

    Column(
            modifier = modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
    ) {
        Text(
                text = stringResource(R.string.common_description),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 16.dp, start = 16.dp, end = 16.dp)
        )
        DescriptionBody(
                content = content,
                onLinkClicked = onLinkClicked,
                modifier = Modifier.padding(top = 8.dp, start = 16.dp, end = 16.dp)
        )
    }
}

@Composable
private fun DescriptionBody(
        content: String,
        onLinkClicked: (Type, Long) -> Unit,
        modifier: Modifier
) {
    val groups = remember(content) { parseGroups(content) }
    val collapsedHeight = with(LocalDensity.current) { COLLAPSED_HEIGHT_DP.dp.roundToPx() }
    var expanded by remember(content) { mutableStateOf(false) }
    var needsCollapse by remember(content) { mutableStateOf(false) }

    Box(modifier = modifier) {
        Column(
                modifier = Modifier
                        .onSizeChanged { size ->
                            if (!expanded && !needsCollapse && size.height >= collapsedHeight) {
                                needsCollapse = true
                            }
                        }
                        .then(
                                if (!expanded && needsCollapse) {
                                    Modifier
                                            .heightIn(max = COLLAPSED_HEIGHT_DP.dp)
                                            .clipToBounds()
                                } else {
                                    Modifier
                                }
                        )
                        .then(
                                if (expanded && needsCollapse) {
                                    Modifier.padding(bottom = EXPAND_BUTTON_HEIGHT_DP.dp)
                                } else {
                                    Modifier
                                }
                        )
        ) {
            groups.forEach { group ->
                if (group.first() is Reply) {
                    ReplyGroup(group = group, onLinkClicked = onLinkClicked)
                } else {
                    TextGroup(group = group, onLinkClicked = onLinkClicked)
                }
            }
        }
        if (needsCollapse) {
            ExpandButton(
                    expanded = expanded,
                    onToggle = { expanded = !expanded },
                    modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun TextGroup(group: List<Content>, onLinkClicked: (Type, Long) -> Unit) {
    val annotated = remember(group) { buildTextGroup(group) }
    LinkText(annotated = annotated, onLinkClicked = onLinkClicked, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun ReplyGroup(group: List<Content>, onLinkClicked: (Type, Long) -> Unit) {
    val replyLabel = stringResource(R.string.comment_reply)
    val annotated = remember(group, replyLabel) { buildReplyGroup(group, replyLabel) }
    LinkText(
            annotated = annotated,
            onLinkClicked = onLinkClicked,
            modifier = Modifier.fillMaxWidth(),
            fontSize = 12.sp,
            textAlign = TextAlign.End
    )
}

@Composable
private fun LinkText(
        annotated: AnnotatedString,
        onLinkClicked: (Type, Long) -> Unit,
        modifier: Modifier,
        fontSize: TextUnit = 16.sp,
        textAlign: TextAlign = TextAlign.Start
) {
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Text(
            text = annotated,
            fontSize = fontSize,
            textAlign = textAlign,
            color = MaterialTheme.colorScheme.onSurface,
            onTextLayout = { layoutResult = it },
            modifier = modifier
                    .pointerInput(annotated) {
                        detectTapGestures { position ->
                            val result = layoutResult ?: return@detectTapGestures
                            val offset = result.getOffsetForPosition(position)
                            annotated.getStringAnnotations(LINK_TAG, offset, offset).firstOrNull()
                                    ?.let { annotation -> navigateFromAction(annotation.item, onLinkClicked) }
                        }
                    }
    )
}

@Composable
private fun ExpandButton(
        expanded: Boolean,
        onToggle: () -> Unit,
        modifier: Modifier
) {
    Box(
            modifier = modifier
                    .fillMaxWidth()
                    .height(EXPAND_BUTTON_HEIGHT_DP.dp)
                    .background(
                            Brush.verticalGradient(
                                    listOf(Color.Transparent, MaterialTheme.colorScheme.surface)
                            )
                    )
                    .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
    ) {
        Icon(
                painter = painterResource(if (expanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
                contentDescription = stringResource(R.string.description_expand),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(4.dp)
        )
    }
}

private fun buildTextGroup(group: List<Content>): AnnotatedString {
    val builder = AnnotatedString.Builder()

    group.forEach { piece ->
        when (piece) {
            is Text -> {
                if (piece.text.startsWith(" ")) builder.append(" ")
                builder.append(AnnotatedString.fromHtml(piece.text))
            }
            is Link -> {
                val start = builder.length
                builder.append(piece.text)
                builder.addStringAnnotation(LINK_TAG, actionOf(piece.type, piece.id), start, builder.length)
            }
            is Reply -> Unit
        }
    }

    return builder.toAnnotatedString()
}

private fun buildReplyGroup(group: List<Content>, replyLabel: String): AnnotatedString {
    val builder = AnnotatedString.Builder()

    group.filterIsInstance<Reply>().forEach { reply ->
        if (builder.length > 0) builder.append(" ")
        builder.append(replyLabel)
        reply.ids.split(",").forEachIndexed { index, id ->
            if (index > 0) builder.append(", ")
            val start = builder.length
            builder.append(id)
            builder.addStringAnnotation(LINK_TAG, actionOf(reply.type, id), start, builder.length)
        }
    }

    return builder.toAnnotatedString()
}

private fun actionOf(type: Type, id: Any): String = type.name + ShikimoriViews.ACTION_DIVIDER + id

private fun navigateFromAction(action: String, onLinkClicked: (Type, Long) -> Unit) {
    val parts = action.split("_")
    val type = parts.getOrNull(0)?.let { part -> runCatching { Type.valueOf(part) }.getOrNull() } ?: return
    val id = parts.getOrNull(1)?.toLongOrNull() ?: return
    onLinkClicked(type, id)
}

private fun parseGroups(content: String): List<List<Content>> {
    val items = content
            .replace(ShikimoriViews.DELIMITER, "")
            .splitWithSavedNested(ShikimoriViews.START_SYMBOL.first(), ShikimoriViews.END_SYMBOL.first())
            .map { ShikimoriViews.deserializeContent(it) }

    val groups = mutableListOf<List<Content>>()
    val group = mutableListOf<Content>()

    items.forEach { item ->
        val lastItem = group.lastOrNull()
        if (lastItem != null && lastItem.contentType != item.contentType) {
            if (!isLinkOrText(item, lastItem)) {
                groups += group.toList()
                group.clear()
            }
        }
        group.add(item)
    }
    if (group.isNotEmpty()) groups += group.toList()

    return groups
}

private fun isLinkOrText(item: Content, lastItem: Content): Boolean =
        (lastItem.contentType == ContentType.LINK || lastItem.contentType == ContentType.TEXT) &&
                (item.contentType == ContentType.LINK || item.contentType == ContentType.TEXT)