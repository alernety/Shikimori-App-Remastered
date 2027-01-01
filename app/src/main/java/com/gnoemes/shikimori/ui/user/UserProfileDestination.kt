package com.gnoemes.shikimori.ui.user

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavController
import com.gnoemes.shikimori.ui.common.navigateEvent
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme

@Composable
internal fun UserProfileDestination(controller: NavController) {
    val viewModel: UserProfileViewModel = hiltViewModel()
    val context = LocalContext.current
    val activity = context as? MainActivity
    if (activity != null) {
        LaunchedEffect(activity) {
            viewModel.events.collect { event ->
                controller.navigateEvent(
                        event = event,
                        context = context,
                        onSelectTab = { screenKey, searchData, rateData -> activity.mainStateHolder.selectTab(screenKey, searchData, rateData) },
                        onBack = { activity.mainStateHolder.onBackPressed() }
                )
            }
        }
        LaunchedEffect(activity) {
            viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
        }
        LaunchedEffect(activity) {
            viewModel.openUrls.collect { url -> context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onViewReattached() }
    ShikimoriAppTheme {
        UserProfileScreen(viewModel = viewModel, onBack = { activity?.mainStateHolder?.onBackPressed() })
    }
}
