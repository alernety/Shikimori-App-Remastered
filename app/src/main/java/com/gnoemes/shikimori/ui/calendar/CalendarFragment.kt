package com.gnoemes.shikimori.ui.calendar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import com.gnoemes.shikimori.domain.calendar.CalendarInteractor
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class CalendarFragment : Fragment() {

    @Inject
    lateinit var interactor: CalendarInteractor

    @Inject
    lateinit var converter: CalendarViewModelConverter

    private var stateHolder: CalendarStateHolder? = null

    companion object {
        fun newInstance() = CalendarFragment()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val holder = CalendarStateHolder(interactor, converter, (parentFragment as RouterProvider).localRouter)
        stateHolder = holder
        return ComposeView(requireContext()).apply {
            setContent {
                ShikimoriAppTheme {
                    CalendarScreen(holder)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        stateHolder?.start()
    }

    override fun onDestroyView() {
        stateHolder?.dispose()
        stateHolder = null
        super.onDestroyView()
    }
}