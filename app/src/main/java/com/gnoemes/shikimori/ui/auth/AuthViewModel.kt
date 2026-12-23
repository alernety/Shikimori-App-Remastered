package com.gnoemes.shikimori.ui.auth

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.ViewModel
import com.gnoemes.shikimori.BuildConfig
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.auth.AuthInteractor
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.app.domain.SettingsExtras
import com.gnoemes.shikimori.entity.app.domain.exceptions.BaseException
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.app.domain.exceptions.ServiceCodeException
import com.gnoemes.shikimori.entity.auth.AuthType
import com.gnoemes.shikimori.utils.putString
import com.gnoemes.shikimori.utils.rx.GraphQLFallbackNotifier
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.regex.Pattern
import javax.inject.Inject

sealed class Command {
    data class LoadUrl(val url: String) : Command()
    data class ScrapeHtml(val script: String) : Command()
    data class ShowMessage(val message: String?) : Command()
    data object Finish : Command()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val interactor: AuthInteractor,
    private val graphQLFallbackNotifier: GraphQLFallbackNotifier,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    var authType: AuthType? = null

    private val isShikimori: Boolean
        get() = authType != null

    val initialUrl: String
        get() = when (authType) {
            AuthType.SIGN_IN -> SHIKIMORI_SIGN_IN_URL
            AuthType.SIGN_UP -> SHIKIMORI_SIGN_UP_URL
            else -> ANIME_365_SIGN_IN
        }

    private val _webViewVisible = MutableStateFlow(true)
    val webViewVisible: StateFlow<Boolean> = _webViewVisible.asStateFlow()

    private val _progressVisible = MutableStateFlow(true)
    val progressVisible: StateFlow<Boolean> = _progressVisible.asStateFlow()

    val commands = Channel<Command>(Channel.UNLIMITED)

    private val disposables = CompositeDisposable()
    private val handler = Handler(Looper.getMainLooper())
    private var finishCounter = 0

    init {
        disposables.add(graphQLFallbackNotifier.observe().subscribe({ throwable ->
            showSystemMessage(throwable.localizedMessage ?: SOMETHING_WENT_WRONG)
        }, {}))
    }

    fun onNavigationRequested(url: String?) {
        if (!isShikimori) return
        val matcherFixed = Pattern.compile(SHIKIMORI_PATTERN).matcher(url.orEmpty())
        val matcherOld = Pattern.compile(SHIKIMORI_PATTERN_OLD).matcher(url.orEmpty())
        val matcher = when {
            matcherFixed.find() -> matcherFixed
            matcherOld.find() -> matcherOld
            else -> null
        }
        if (matcher != null) {
            val authCode =
                if (matcher.group().isNullOrEmpty()) ""
                else url!!.substring(url.lastIndexOf("/")).replaceFirst("/", "")
            signIn(authCode)
            _webViewVisible.value = false
            _progressVisible.value = true
        }
    }

    fun onPageStarted(url: String?) {
        _progressVisible.value = true
        if (isShikimori) {
            if (url == BuildConfig.ShikimoriBaseUrl) {
                commands.trySend(Command.LoadUrl(Constants.AUTH_URL))
            }
        } else {
            if (url == ANIME_365 || url == "$ANIME_365/users/profile") {
                commands.trySend(Command.LoadUrl(TOKEN_URL))
            }
        }
    }

    fun onPageFinished(url: String?) {
        if (!isShikimori) {
            if (url == ANIME_365_SIGN_IN) finishCounter++

            if (finishCounter > 1) {
                finishCounter = 0
                handler.postDelayed({ commands.trySend(Command.LoadUrl(ANIME_365)) }, 750)
            }

            if (url == TOKEN_URL) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    commands.trySend(Command.ScrapeHtml(SCRAPE_JS))
                } else {
                    showSystemMessage("Авторизация на вашей версии Android временно не возможна")
                    commands.trySend(Command.Finish)
                }
                _webViewVisible.value = false
                _progressVisible.value = true
            }
        }
        _progressVisible.value = false
    }

    fun onHtmlScraped(html: String?) {
        val matcher = Pattern.compile("\\{.*\\}").matcher(html.orEmpty())
        if (matcher.find()) {
            val code = matcher
                .group()
                .replace("\\", "")
                .split("\"")
                .takeLast(2)
                .firstOrNull()

            if (!code.isNullOrBlank()) onSuccess(code)
        }
    }

    fun signIn(authCode: String?) {
        disposables.add(interactor.signIn(authCode ?: "")
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe({ commands.trySend(Command.Finish) }, ::processErrors))
    }

    private fun onSuccess(code: String) {
        context.getSharedPreferences(USER_PREFERENCES, Context.MODE_PRIVATE)
            .putString(SettingsExtras.ANIME_365_TOKEN, code)
        showSystemMessage(context.getString(R.string.settings_anime_365_success))
        commands.trySend(Command.Finish)
    }

    private fun processErrors(throwable: Throwable) {
        when ((throwable as? BaseException)?.tag) {
            NetworkException.TAG -> showSystemMessage(throwable.localizedMessage)
            ServiceCodeException.TAG ->
                showSystemMessage("HTTP error ${(throwable as ServiceCodeException).serviceCode}")
            else -> {
                Log.e("Error", "Error processing request", throwable)
                showSystemMessage(SOMETHING_WENT_WRONG)
            }
        }
    }

    private fun showSystemMessage(message: String?) {
        commands.trySend(Command.ShowMessage(message))
    }

    override fun onCleared() {
        disposables.clear()
        handler.removeCallbacksAndMessages(null)
        super.onCleared()
    }

    companion object {
        private const val SHIKIMORI_PATTERN_OLD =
            "https?://(?:www\\.)?shikimori\\.one/oauth/authorize/(?:.*)"
        private const val SHIKIMORI_PATTERN =
            "https?://(?:www\\.)?shikimori\\.io/oauth/authorize/(?:.*)"
        private const val SHIKIMORI_SIGN_UP_URL = "https://shikimori.io/users/sign_up"
        private const val SHIKIMORI_SIGN_IN_URL = "https://shikimori.io/users/sign_in"

        private const val ANIME_365 = "https://smotret-anime.org"
        private const val ANIME_365_SIGN_IN = "$ANIME_365/users/login"
        private const val TOKEN_URL = "$ANIME_365/api/accessToken?app=sapp"
        private const val SCRAPE_JS =
            "(function() { return JSON.stringify(document.getElementsByTagName('html')[0].innerHTML); })();"

        private const val USER_PREFERENCES = "user_preferences"
        private const val SOMETHING_WENT_WRONG = "Something went wrong"
    }
}