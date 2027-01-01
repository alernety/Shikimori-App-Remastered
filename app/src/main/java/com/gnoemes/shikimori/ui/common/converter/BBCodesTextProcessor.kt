package com.gnoemes.shikimori.ui.common.converter

interface BBCodesTextProcessor {
    fun process(source: CharSequence): CharSequence
    fun process(source: String): String
}