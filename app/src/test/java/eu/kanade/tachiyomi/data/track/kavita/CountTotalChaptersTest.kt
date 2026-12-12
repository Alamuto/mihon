package eu.kanade.tachiyomi.data.track.kavita

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class CountTotalChaptersTest {

    private fun volume(vararg chapterNumbers: String?) = VolumeDto(
        id = 0,
        number = 0,
        name = "",
        pages = 0,
        pagesRead = 0,
        lastModified = "",
        created = "",
        seriesId = 0,
        chapters = chapterNumbers.map { ChapterDto(number = it) },
    )

    @Test
    fun `counts up to the highest chapter number`() {
        countTotalChapters(listOf(volume("1", "2"), volume("3", "12"))) shouldBe 12
    }

    @Test
    fun `counts volumes of one file when there are more of them than chapters`() {
        countTotalChapters(listOf(volume("0"), volume("0"), volume("0"), volume("1"))) shouldBe 3
    }

    @Test
    fun `skips a volume without chapters`() {
        countTotalChapters(listOf(volume(), volume("4"))) shouldBe 4
    }

    @Test
    fun `reads chapter numbers written with a decimal comma`() {
        countTotalChapters(listOf(volume("7,5"))) shouldBe 7
    }

    @Test
    fun `ignores chapters without a usable number`() {
        countTotalChapters(listOf(volume(null, "abc", "2"))) shouldBe 2
    }
}
