package com.gnoemes.shikimori.ui.common.provider

interface ShareResourceProvider {
    fun getEpisodeShareFormattedMessage(title : String, episode : Int, url : String, details : List<String> = emptyList()) : String
}