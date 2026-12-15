package com.gnoemes.shikimori.presentation.view.screenshots.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.bumptech.glide.Glide
import com.bumptech.glide.RequestBuilder
import com.bumptech.glide.RequestManager
import com.github.ybq.android.spinkit.SpinKitView
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.anime.domain.Screenshot
import com.gnoemes.shikimori.presentation.view.common.widget.TouchImageView
import io.mockk.*
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("ScreenshotPagerAdapter")
class ScreenshotPagerAdapterTest {

    private val items = listOf(
        Screenshot(original = "https://example.com/img1.jpg", preview = "https://example.com/prev1.jpg"),
        Screenshot(original = "https://example.com/img2.jpg", preview = "https://example.com/prev2.jpg")
    )

    private lateinit var adapter: ScreenshotPagerAdapter

    @BeforeEach
    fun setUp() {
        adapter = ScreenshotPagerAdapter(
            items = items,
            uiVisibilityCallback = {},
            swipeCallback = {},
            dismissCallback = {}
        )
    }

    private fun mockGlideChain() {
        val mockRequestManager = mockk<RequestManager>()
        val mockRequestBuilder = mockk<RequestBuilder<android.graphics.Bitmap>>(relaxed = true)
        mockkStatic(Glide::class)
        every { Glide.with(any<View>()) } returns mockRequestManager
        every { mockRequestManager.asBitmap() } returns mockRequestBuilder
        every { mockRequestBuilder.load(any<String>()) } returns mockRequestBuilder
        every { mockRequestBuilder.into(any()) } returns mockk(relaxed = true)
    }

    private fun setupInflateMocks(): Pair<ViewGroup, FrameLayout> {
        val mockLayoutInflater = mockk<LayoutInflater>()
        val mockContainer = mockk<ViewGroup>(relaxed = true)
        val mockContext = mockk<android.content.Context>()
        val mockInflatedView = mockk<FrameLayout>()
        val mockPhotoView = mockk<TouchImageView>(relaxed = true)
        val mockProgressBar = mockk<SpinKitView>(relaxed = true)

        every { mockContainer.context } returns mockContext

        mockkStatic(LayoutInflater::class)
        every { LayoutInflater.from(mockContext) } returns mockLayoutInflater
        every { mockLayoutInflater.inflate(any<Int>(), isNull()) } returns mockInflatedView

        every { mockInflatedView.findViewById<TouchImageView>(R.id.imageView) } returns mockPhotoView
        every { mockInflatedView.findViewById<SpinKitView>(R.id.progressBar) } returns mockProgressBar

        mockGlideChain()

        return mockContainer to mockInflatedView
    }

    @AfterEach
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `getCount returns number of items`() {
        assertEquals(2, adapter.count)
    }

    @Test
    fun `getCount returns zero for empty list`() {
        val emptyAdapter = ScreenshotPagerAdapter(
            items = emptyList(),
            uiVisibilityCallback = {},
            swipeCallback = {},
            dismissCallback = {}
        )
        assertEquals(0, emptyAdapter.count)
    }

    @Test
    fun `isViewFromObject returns true when view matches object`() {
        val view = mockk<View>()
        assertTrue(adapter.isViewFromObject(view, view))
    }

    @Test
    fun `isViewFromObject returns false when view does not match object`() {
        val view1 = mockk<View>()
        val view2 = mockk<View>()
        assertFalse(adapter.isViewFromObject(view1, view2))
    }

    @Test
    fun `destroyItem removes view from container`() {
        val container = mockk<ViewGroup>(relaxed = true)
        val view = mockk<View>()
        adapter.destroyItem(container, 0, view)
        verify { container.removeView(view) }
    }

    @Test
    fun `instantiateItem inflates layout and resolves progressBar SpinKitView`() {
        val (mockContainer, mockInflatedView) = setupInflateMocks()

        val result = adapter.instantiateItem(mockContainer, 0)

        assertEquals(mockInflatedView, result)

        verify { mockInflatedView.findViewById<SpinKitView>(R.id.progressBar) }

        verify { mockInflatedView.findViewById<TouchImageView>(R.id.imageView) }

        verify { mockContainer.addView(mockInflatedView) }
    }

    @Test
    fun `instantiateItem does not use included_layout_progress id for SpinKitView`() {
        val (mockContainer, mockInflatedView) = setupInflateMocks()

        adapter.instantiateItem(mockContainer, 0)

        verify(exactly = 1) { mockInflatedView.findViewById<SpinKitView>(R.id.progressBar) }

        verify(exactly = 0) { mockInflatedView.findViewById<SpinKitView>(R.id.included_layout_progress) }
    }

    @Test
    fun `instantiateItem works for all positions in adapter`() {
        repeat(items.size) { position ->
            val (mockContainer, _) = setupInflateMocks()

            assertDoesNotThrow(
                { adapter.instantiateItem(mockContainer, position) },
                "instantiateItem should not throw at position $position"
            )
        }
    }
}
