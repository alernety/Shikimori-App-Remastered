package com.gnoemes.shikimori.ui.topic.list

import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.widget.Toolbar
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.presentation.view.shikimorimain.ShikimoriMainFragment
import com.gnoemes.shikimori.ui.topic.converter.TopicViewModelConverter
import com.gnoemes.shikimori.ui.topic.provider.TopicResourceProvider
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.addBackButton
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import com.gnoemes.shikimori.utils.gone
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import ru.terrakok.cicerone.Router
import javax.inject.Inject

@AndroidEntryPoint
class TopicListFragment : Fragment() {

    @Inject
    lateinit var interactor: TopicInteractor

    @Inject
    lateinit var converter: TopicViewModelConverter

    @Inject
    lateinit var resourceProvider: TopicResourceProvider

    @Inject
    lateinit var dateTimeConverter: DateTimeConverter

    @Inject
    lateinit var analytics: AnalyticInteractor

    private lateinit var viewModel: TopicListViewModel

    private val router: Router
        get() = (parentFragment as RouterProvider).localRouter

    private val type: ForumType
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            @Suppress("DEPRECATION")
            requireArguments().getSerializable(AppExtras.ARGUMENT_FORUM_TYPE, ForumType::class.java) as ForumType
        } else {
            @Suppress("DEPRECATION")
            requireArguments().getSerializable(AppExtras.ARGUMENT_FORUM_TYPE) as ForumType
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = TopicListViewModel(interactor, converter, resourceProvider, type, router, analytics) { message ->
            message?.let { Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show() }
        }
    }

    companion object {
        fun newInstance(type: ForumType) = TopicListFragment().withArgs { putSerializable(AppExtras.ARGUMENT_FORUM_TYPE, type) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val root = inflater.inflate(R.layout.fragment_base, container, false)
        val toolbar = root.findViewById<Toolbar>(R.id.toolbar)
        if (parentFragment is ShikimoriMainFragment) toolbar.gone()
        else toolbar.addBackButton { router.exit() }
        root.findViewById<FrameLayout>(R.id.fragment_content).addView(
                ComposeView(requireContext()).apply {
                    layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                    )
                    setContent {
                        ShikimoriAppTheme {
                            TopicListScreen(viewModel, dateTimeConverter)
                        }
                    }
                }
        )
        return root
    }

    override fun onDestroy() {
        super.onDestroy()
        viewModel.onDestroy()
    }
}