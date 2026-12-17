package com.gnoemes.shikimori.domain.search

import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.entity.common.domain.FilterItem
import com.gnoemes.shikimori.entity.common.domain.SearchConstants
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class SearchQueryBuilderImplTest {

    private val settingsSource = mockk<SettingsSource>()
    private val queryBuilder = SearchQueryBuilderImpl(settingsSource)

    @Test
    @DisplayName("empty filters with null page and limit omit both keys and keep the default order")
    fun emptyFiltersWithoutPaging() {
        every { settingsSource.allowR18Content } returns true

        val query = queryBuilder.createQueryFromFilters(null, null, null).blockingGet()

        assertFalse(query.containsKey(SearchConstants.PAGE))
        assertFalse(query.containsKey(SearchConstants.LIMIT))
        assertEquals(SearchConstants.ORDER_BY.RANKED.toString(), query[SearchConstants.ORDER])
        assertEquals("false", query[SearchConstants.CENSORED])
    }

    @Test
    @DisplayName("non-empty filters with null page and limit omit both keys and keep censored")
    fun filtersWithoutPaging() {
        every { settingsSource.allowR18Content } returns false

        val filters = HashMap<String, MutableList<FilterItem>>().apply {
            put("genre", mutableListOf(FilterItem("=", "1", "Action")))
        }

        val query = queryBuilder.createQueryFromFilters(filters, null, null).blockingGet()

        assertFalse(query.containsKey(SearchConstants.PAGE))
        assertFalse(query.containsKey(SearchConstants.LIMIT))
        assertEquals("1", query["genre"])
        assertEquals("true", query[SearchConstants.CENSORED])
    }
}