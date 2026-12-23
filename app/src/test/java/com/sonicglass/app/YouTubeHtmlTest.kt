package com.sonicglass.app

import com.sonicglass.app.ui.youTubeHtml
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeHtmlTest {
    @Test
    fun pageCarriesVideoIdAndOrigin() {
        val html = youTubeHtml("abc123XYZ_-", "https://com.sonicglass.app")
        assertTrue(html.contains("videoId:'abc123XYZ_-'"))
        assertTrue(html.contains("origin:'https://com.sonicglass.app'"))
        assertTrue(html.contains("strict-origin-when-cross-origin"))
        assertTrue(html.contains("SonicBridge.ended()"))
    }
}
