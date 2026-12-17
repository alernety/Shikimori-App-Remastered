package com.gnoemes.shikimori.presentation.presenter.search.converter

import android.content.Context
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.domain.Manga
import com.gnoemes.shikimori.entity.manga.domain.MangaType
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SearchViewModelConverterImplTest {

    private val context = mockk<Context>()
    private val settings = mockk<SettingsSource>()
    private val converter = SearchViewModelConverterImpl(context, settings)

    private fun manga(type: MangaType) = Manga(
            id = 1,
            name = "name",
            nameRu = null,
            image = Image(null, null, null, null),
            url = "url",
            type = type,
            score = null,
            status = Status.RELEASED,
            volumes = 0,
            chapters = 0,
            dateAired = null,
            dateReleased = null
    )

    @Test
    fun `search items for novel and light novel manga are typed ranobe, the rest manga`() {
        every { settings.isRussianNaming } returns false
        every { context.getString(any()) } returns "%s / %s"

        val items = converter.apply(listOf(manga(MangaType.NOVEL), manga(MangaType.LIGHT_NOVEL), manga(MangaType.MANGA)))

        assertEquals(Type.RANOBE, items[0].type)
        assertEquals(Type.RANOBE, items[1].type)
        assertEquals(Type.MANGA, items[2].type)
    }
}