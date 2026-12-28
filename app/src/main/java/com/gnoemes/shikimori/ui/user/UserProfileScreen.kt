package com.gnoemes.shikimori.ui.user

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.user.presentation.UserHeadViewModel
import com.gnoemes.shikimori.entity.user.presentation.UserInfoViewModel
import com.gnoemes.shikimori.entity.user.presentation.UserProfileAction
import com.gnoemes.shikimori.ui.components.NetworkErrorContent
import com.gnoemes.shikimori.ui.components.ShikimoriImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(viewModel: UserProfileViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val navigationIcon: (@Composable () -> Unit)? = if (viewModel.isTabMode) {
        null
    } else {
        {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = null)
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = state.head?.name.orEmpty(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = navigationIcon ?: {},
            actions = {
                if (viewModel.isTabMode) {
                    IconButton(onClick = viewModel::onSettingsClicked) {
                        Icon(
                            painterResource(R.drawable.ic_settings_outline),
                            contentDescription = stringResource(R.string.more_settings),
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.primary,
                titleContentColor = MaterialTheme.colorScheme.onPrimary,
                navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                state.showAuth -> AuthContent(
                    onSignUp = viewModel::onSignUp,
                    onSignIn = viewModel::onSignIn,
                )
                state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.failure != null -> NetworkErrorContent(
                    Modifier.clickable { viewModel.refresh() },
                )
                else -> {
                    val head = state.head
                    val info = state.info
                    if (head != null && info != null) {
                        LazyColumn(Modifier.fillMaxSize()) {
                            item {
                                ProfileHeader(
                                    head = head,
                                    onAvatarClicked = if (info.isMe) viewModel::onEditProfileClicked else null,
                                )
                            }
                            item { InfoCard(info, onAction = viewModel::onAction) }
                            state.animeRate?.let { rate ->
                                item {
                                    RateCard(
                                        rate = rate,
                                        expanded = state.animeExpanded,
                                        onAction = viewModel::onAction,
                                        onArrowClicked = viewModel::onArrowClicked,
                                    )
                                }
                            }
                            state.mangaRate?.let { rate ->
                                item {
                                    RateCard(
                                        rate = rate,
                                        expanded = state.mangaExpanded,
                                        onAction = viewModel::onAction,
                                        onArrowClicked = viewModel::onArrowClicked,
                                    )
                                }
                            }
                            val sections = if (info.isMe) {
                                listOfNotNull(state.friends, state.clubs, state.favorites)
                            } else {
                                listOfNotNull(state.favorites, state.friends, state.clubs)
                            }
                            sections.forEach { section ->
                                item {
                                    ContentSection(
                                        section = section,
                                        onAction = viewModel::onAction,
                                        onContentClicked = viewModel::onContentClicked,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileHeader(head: UserHeadViewModel, onAvatarClicked: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShikimoriImage(
            url = head.image.x160,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .then(if (onAvatarClicked != null) Modifier.clickable(onClick = onAvatarClicked) else Modifier)
                .testTag("profile_avatar"),
            placeholder = painterResource(R.drawable.ic_avatar_placeholder),
        )
        Column(Modifier.padding(start = 16.dp)) {
            Text(
                text = head.lastOnline,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun InfoCard(info: UserInfoViewModel, onAction: (UserProfileAction) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = AnnotatedString.fromHtml(info.info),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionIcon(
                    iconRes = if (info.isMe) R.drawable.ic_mail else R.drawable.ic_message_outline,
                    label = stringResource(R.string.profile_write),
                    onClick = { onAction(if (info.isMe) UserProfileAction.MessageBox else UserProfileAction.Message) },
                )
                if (!info.isMe) {
                    ActionIcon(
                        iconRes = if (info.isFriend) R.drawable.ic_delete_person else R.drawable.ic_add_person,
                        label = stringResource(R.string.profile_friendship),
                        onClick = { onAction(UserProfileAction.ChangeFriendshipStatus(!info.isFriend)) },
                    )
                }
                if (!info.isMe) {
                    ActionIcon(
                        iconRes = R.drawable.ic_ignore,
                        label = stringResource(R.string.profile_ignore),
                        tint = if (info.isIgnored) MaterialTheme.colorScheme.primary else Color.Unspecified,
                        onClick = { onAction(UserProfileAction.ChangeIgnoreStatus(!info.isIgnored)) },
                    )
                }
                ActionIcon(
                    iconRes = R.drawable.ic_history,
                    label = stringResource(R.string.profile_history),
                    onClick = { onAction(UserProfileAction.History) },
                )
                ActionIcon(
                    iconRes = R.drawable.ic_global,
                    label = stringResource(R.string.profile_about_me),
                    onClick = { onAction(UserProfileAction.About) },
                )
            }
        }
    }
}

@Composable
private fun ActionIcon(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
    tint: Color = Color.Unspecified,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick) {
            Icon(painterResource(iconRes), contentDescription = label, tint = tint)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}