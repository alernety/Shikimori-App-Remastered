package com.gnoemes.shikimori.ui.calendar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.domain.calendar.CalendarInteractor
import com.gnoemes.shikimori.ui.common.navigateNavigationEvent
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.receiveAsFlow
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
        val holder = CalendarStateHolder(interactor, converter)
        stateHolder = holder
        return ComposeView(requireContext()).apply {
            setContent {
                ShikimoriAppTheme {
                    CalendarScreen(holder)
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            stateHolder?.events?.receiveAsFlow()?.collect { navigateNavigationEvent(it) }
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