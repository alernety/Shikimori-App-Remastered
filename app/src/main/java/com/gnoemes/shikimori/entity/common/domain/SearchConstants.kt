package com.gnoemes.shikimori.entity.common.domain

object SearchConstants {
    const val ADVANCED = "advanced"
    const val GENRE = "genre"
    const val TYPE = "kind"
    const val STATUS = "status"

    const val SEARCH = "search"
    const val PAGE = "page"
    const val LIMIT = "limit"
    const val DURATION = "duration"
    const val RATE = "mylist"
    const val SCORE = "score"
    const val SEASON = "season"
    const val ORDER = "order"
    const val IDS = "ids"
    const val CENSORED = "censored"
    const val AGE_RATING = "rating"
    const val STUDIO = "studio"
    const val FRANCHISE = "franchise"

    enum class ORDER_BY(private val orderBy: String) {
        ORDER("order"),
        ID("id"),
        RANKED("ranked"),
        TYPE("kind"),
        POPULARITY("popularity"),
        NAME("name"),
        AIRED_ON("aired_on"),
        EPISODES("episodes"),
        VOLUMES("volumes"),
        CHAPTERS("chapters"),
        STATUS("status"),
        RANDOM("random");

        fun equalsType(otherType: String) = orderBy == otherType

        override fun toString(): String = orderBy
    }

    enum class SEASONS(private val season: String) {
        FALL("fall"),
        WINTER("winter"),
        SPRING("spring"),
        SUMMER("summer");

        fun equalsSeason(otherSeason: String) = season == otherSeason

        override fun toString(): String = season
    }

    enum class DURATIONS(private val duration: String) {
        SMALL("S"),
        MEDIUM("D"),
        LONG("F");

        fun equalsDuration(otherDuration: String) = duration == otherDuration

        override fun toString(): String = duration
    }
}