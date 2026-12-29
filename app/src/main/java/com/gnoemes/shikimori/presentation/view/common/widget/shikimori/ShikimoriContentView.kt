package com.gnoemes.shikimori.presentation.view.common.widget.shikimori

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout
import androidx.core.view.GravityCompat
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.shikimori.*
import com.gnoemes.shikimori.utils.splitWithSavedNested

class ShikimoriContentView @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    var linkCallback: ((Type, Long) -> Unit)? = null

    init {
        orientation = VERTICAL
    }

    fun setContent(content: String?) {
        removeAllViews()
        if (content.isNullOrBlank()) return

        val items = content
                .replace(ShikimoriViews.DELIMITER, "")
                .splitWithSavedNested(ShikimoriViews.START_SYMBOL.first(), ShikimoriViews.END_SYMBOL.first())
                .map { ShikimoriViews.deserializeContent(it) }

        setContentItems(items)
    }

    private fun setContentItems(items: List<Content>) {
        val group = mutableListOf<Content>()
        items.forEach {
            val lastItem = group.lastOrNull()
            if (lastItem != null && lastItem.contentType != it.contentType) {
                if (!isLinkOrText(it, lastItem)) {
                    processGroup(group)
                    group.clear()
                }
            }

            group.add(it)
        }

        if (group.isNotEmpty()) processGroup(group)
    }

    private fun processGroup(group: List<Content>) {
        val firstItem = group.firstOrNull()

        when {
            firstItem is Text || firstItem is Link -> addTextGroup(group)
            firstItem is Reply -> addReplyTextGroup(group)
        }
    }

    private fun isLinkOrText(it: Content, lastItem: Content): Boolean {
        return ((lastItem.contentType == ContentType.LINK || lastItem.contentType == ContentType.TEXT) && (it.contentType == ContentType.LINK || it.contentType == ContentType.TEXT))
    }

    private fun addReplyTextGroup(group: List<Content>) {
        val view = ShikimoriTextView(context)
        view.textSize = 12f
        val params = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        params.gravity = GravityCompat.END
        addView(view, params)
        view.processTextContent(group)
        view.linkCallback = linkCallback
    }

    private fun addTextGroup(group: List<Content>) {
        val view = ShikimoriTextView(context)
        addView(view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        view.processTextContent(group)
        view.linkCallback = linkCallback
    }

}