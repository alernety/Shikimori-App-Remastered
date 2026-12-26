package com.gnoemes.shikimori.ui.forum.converter

import android.content.Context
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.forum.domain.Forum
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ForumConverterImplTest {

    private val context = mockk<Context> {
        every { getString(R.string.forum_all) } returns "all"
        every { getString(R.string.forum_news) } returns "news"
        every { getString(R.string.forum_games) } returns "games"
        every { getString(R.string.forum_hidden) } returns "hidden"
        every { getString(R.string.forum_premoderation) } returns "premoderation"
        every { getString(R.string.forum_tierlists) } returns "tierlists"
        every { getString(R.string.forum_reviews) } returns "reviews"
    }
    private val converter = ForumConverterImpl(context)

    private fun forum(id: Long, type: ForumType) = Forum(id, "raw $id", type, "url/$id")

    @Test
    fun `unlistable forum types are dropped from the list`() {
        val result = converter.apply(
                listOf(
                        forum(1, ForumType.HIDDEN),
                        forum(2, ForumType.PREMODERATION),
                        forum(3, ForumType.TIERLISTS),
                        forum(4, ForumType.REVIEWS),
                        forum(5, ForumType.NEWS)
                )
        )

        assertEquals(listOf(ForumType.ALL, ForumType.NEWS), result.map { it.type })
    }

    @Test
    fun `an empty all entry is inserted at the head`() {
        val result = converter.apply(listOf(forum(1, ForumType.NEWS)))

        assertEquals(Forum(0, "all", ForumType.ALL, ""), result.first())
    }

    @Test
    fun `every forum name is replaced with its localized name`() {
        val result = converter.apply(listOf(forum(1, ForumType.NEWS), forum(2, ForumType.GAMES)))

        assertEquals(listOf("all", "news", "games"), result.map { it.name })
    }
}