package com.gnoemes.shikimori.entity.common.domain;

import androidx.annotation.NonNull;

public class SearchConstants {

    public static final String ADVANCED = "advanced";
    public static final String GENRE = "genre";
    public static final String TYPE = "kind";
    public static final String STATUS = "status";


    public static final String SEARCH = "search";
    public static final String PAGE = "page";
    public static final String LIMIT = "limit";
    public static final String DURATION = "duration";
    public static final String RATE = "mylist";
    public static final String SCORE = "score";
    public static final String SEASON = "season";
    public static final String ORDER = "order";
    public static final String IDS = "ids";
    public static final String CENSORED = "censored";
    public static final String AGE_RATING = "rating";
    public static final String STUDIO = "studio";
    public static final String FRANCHISE = "franchise";






    public enum ORDER_BY {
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
        RANDOM("random"),;

        private final String orderBy;

        ORDER_BY(String orderBy) {
            this.orderBy = orderBy;
        }

        public boolean equalsType(String otherType) {
            return orderBy.equals(otherType);
        }

        @NonNull
        @Override
        public String toString() {
            return this.orderBy;
        }
    }

    public enum SEASONS {
        FALL("fall"),
        WINTER("winter"),
        SPRING("spring"),
        SUMMER("summer");

        private final String season;

        SEASONS(String season) {
            this.season = season;
        }

        public boolean equalsSeason(String otherSeason) {
            return season.equals(otherSeason);
        }

        @NonNull
        @Override
        public String toString() {
            return season;
        }
    }

    public enum DURATIONS {
        SMALL("S"),
        MEDIUM("D"),
        LONG("F");

        private final String duration;

        DURATIONS(String duration) {
            this.duration = duration;
        }

        public boolean equalsDuration(String otherDuration) {
            return duration.equals(otherDuration);
        }

        @NonNull
        @Override
        public String toString() {
            return duration;
        }
    }
}
