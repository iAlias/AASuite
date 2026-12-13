package com.viami.aamirror.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeLinkTest {

    @Test
    fun `every way of sharing a video leads to the same one`() {
        listOf(
            "https://youtu.be/aqz-KE-bpKQ?si=abc",
            "https://www.youtube.com/watch?v=aqz-KE-bpKQ&t=10s",
            "https://m.youtube.com/watch?app=desktop&v=aqz-KE-bpKQ",
            "https://music.youtube.com/watch?v=aqz-KE-bpKQ",
            "https://youtube.com/shorts/aqz-KE-bpKQ?feature=share",
            "https://www.youtube.com/live/aqz-KE-bpKQ",
            "www.youtube.com/watch?v=aqz-KE-bpKQ",
        ).forEach {
            assertEquals(it, "https://www.youtube.com/tv#/watch?v=aqz-KE-bpKQ", YouTubeLink.onTv(it))
        }
    }

    @Test
    fun `anything else stays in the browser`() {
        listOf(
            "https://www.youtube.com/@channel",
            "https://www.youtube.com/playlist?list=PL0123456789A",
            "https://example.com/watch?v=aqz-KE-bpKQ",
            "https://example.com/?u=https://youtu.be/aqz-KE-bpKQ",
            "https://youtu.be/aqz-KE-bpKQtoolong",
        ).forEach { assertNull(it, YouTubeLink.onTv(it)) }
    }
}
