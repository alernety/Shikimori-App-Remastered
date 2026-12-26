package com.gnoemes.shikimori.ui.details

sealed class DetailsEvent {
    data class SystemMessage(val message: String) : DetailsEvent()
}