package com.gnoemes.shikimori.ui.auth

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.auth.AuthType
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.ui.theme.ThemeDelegate
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AuthActivity : AppCompatActivity() {

    private val themeDelegate = ThemeDelegate(this)

    private val viewModel: AuthViewModel by lazy {
        ViewModelProvider(this)[AuthViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        themeDelegate.onCreate()
        super.onCreate(savedInstanceState)
        viewModel.authType = readAuthType()
        setContent {
            ShikimoriAppTheme {
                AuthScreen(viewModel, onFinished = { finish() })
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        themeDelegate.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun readAuthType(): AuthType? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(AppExtras.ARGUMENT_AUTH_TYPE, AuthType::class.java) as? AuthType
        } else {
            intent.getSerializableExtra(AppExtras.ARGUMENT_AUTH_TYPE) as? AuthType
        }

    companion object {
        fun shikimoriAuth(context: Context?, type: AuthType) =
            Intent(context, AuthActivity::class.java)
                .apply { putExtra(AppExtras.ARGUMENT_AUTH_TYPE, type) }

        fun anime365Auth(context: Context?) = Intent(context, AuthActivity::class.java)
    }
}