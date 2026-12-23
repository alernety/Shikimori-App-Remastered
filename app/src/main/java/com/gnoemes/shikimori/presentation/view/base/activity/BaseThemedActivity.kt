package com.gnoemes.shikimori.presentation.view.base.activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.gnoemes.shikimori.ui.theme.ThemeDelegate

abstract class BaseThemedActivity : AppCompatActivity() {

    protected open var applyTheme: Boolean = true

    private val themeDelegate = ThemeDelegate(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        themeDelegate.applyTheme = applyTheme
        themeDelegate.onCreate()
        super.onCreate(savedInstanceState)
    }

    override fun onDestroy() {
        super.onDestroy()
        themeDelegate.onDestroy()
    }
}