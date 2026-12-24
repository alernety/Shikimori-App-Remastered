package com.gnoemes.shikimori.ui.user

import com.gnoemes.shikimori.entity.user.presentation.UserContentViewModel
import com.gnoemes.shikimori.entity.user.presentation.UserHeadViewModel
import com.gnoemes.shikimori.entity.user.presentation.UserInfoViewModel
import com.gnoemes.shikimori.entity.user.presentation.UserRateViewModel
import com.gnoemes.shikimori.ui.common.ListUiState

data class UserProfileUiState(
    val loading: Boolean = true,
    val showAuth: Boolean = false,
    val failure: ListUiState.Failure? = null,
    val head: UserHeadViewModel? = null,
    val info: UserInfoViewModel? = null,
    val animeRate: UserRateViewModel? = null,
    val mangaRate: UserRateViewModel? = null,
    val animeExpanded: Boolean = false,
    val mangaExpanded: Boolean = false,
    val favorites: UserContentViewModel? = null,
    val friends: UserContentViewModel? = null,
    val clubs: UserContentViewModel? = null,
)