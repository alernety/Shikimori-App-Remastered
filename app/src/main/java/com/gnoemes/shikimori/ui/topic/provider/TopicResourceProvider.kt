package com.gnoemes.shikimori.ui.topic.provider

import androidx.annotation.ColorRes
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.entity.topic.domain.TopicType

interface TopicResourceProvider {

    fun getTopicName(type : ForumType) : String

    @ColorRes
    fun getTagColor(type: TopicType) : Int

    fun getCommentsMoreText(limit: Int, diff: Int?): String
}