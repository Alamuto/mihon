package eu.kanade.tachiyomi.data.download

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class DownloadedPageImageTest {

    @Test
    fun `matches the finished page image`() {
        isDownloadedPageImage("001.jpg", "001") shouldBe true
    }

    @Test
    fun `matches the first part of a split page`() {
        isDownloadedPageImage("001__001.jpg", "001") shouldBe true
        isDownloadedPageImage("001__002.jpg", "001") shouldBe false
    }

    @Test
    fun `ignores unfinished downloads`() {
        isDownloadedPageImage("001.tmp", "001") shouldBe false
    }

    @Test
    fun `doesn't match pages that only share a prefix`() {
        isDownloadedPageImage("0010.jpg", "001") shouldBe false
    }
}
