package com.gnoemes.shikimori.ui.update

interface UpdateCheckRepository {
    suspend fun checkForUpdate()
}