package com.gnoemes.shikimori.entity.manga.domain

import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.rates.domain.Rate
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MangaTest {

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

    private fun rateOf(mangaType: MangaType) = Rate(
            id = 1,
            score = 8,
            status = RateStatus.WATCHING,
            text = null,
            textHtml = null,
            episodes = null,
            chapters = 3,
            volumes = null,
            rewatches = null,
            createdDateTime = null,
            updatedDateTime = null,
            anime = null,
            manga = manga(mangaType)
    )

    @Test
    fun `novel and light novel manga are ranobe`() {
        assertTrue(manga(MangaType.NOVEL).isRanobe)
        assertTrue(manga(MangaType.LIGHT_NOVEL).isRanobe)
    }

    @Test
    fun `other manga kinds are not ranobe`() {
        assertFalse(manga(MangaType.MANGA).isRanobe)
        assertFalse(manga(MangaType.ONE_SHOT).isRanobe)
        assertFalse(manga(MangaType.DOUJIN).isRanobe)
        assertFalse(manga(MangaType.MANHUA).isRanobe)
    }

    @Test
    fun `ranobe manga kinds link as ranobe content, the rest as manga`() {
        assertEquals(Type.RANOBE, manga(MangaType.NOVEL).linkedType)
        assertEquals(Type.RANOBE, manga(MangaType.LIGHT_NOVEL).linkedType)
        assertEquals(Type.MANGA, manga(MangaType.MANGA).linkedType)
        assertEquals(Type.MANGA, manga(MangaType.ONE_SHOT).linkedType)
    }

    @Test
    fun `rate of a ranobe manga derives the ranobe type`() {
        assertEquals(Type.RANOBE, rateOf(MangaType.LIGHT_NOVEL).type)
        assertEquals(Type.MANGA, rateOf(MangaType.MANGA).type)
    }
}