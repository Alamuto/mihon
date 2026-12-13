package tachiyomi.source.local.metadata

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.ZoneOffset

class ParseEpubDateTest {

    private val utc = ZoneOffset.UTC

    @Test
    fun `parses a date and time in UTC`() {
        parseEpubDate("2024-01-15T10:00:00Z", utc) shouldBe 1705312800000
    }

    @Test
    fun `parses a date and time with an offset`() {
        parseEpubDate("2024-01-15T12:00:00+02:00", utc) shouldBe 1705312800000
        parseEpubDate("2024-01-15T12:00:00+0200", utc) shouldBe 1705312800000
    }

    @Test
    fun `parses a date and time without an offset in the given zone`() {
        parseEpubDate("2024-01-15T10:00:00", utc) shouldBe 1705312800000
    }

    @Test
    fun `parses a date without a time at the start of the day`() {
        parseEpubDate("2024-01-15", utc) shouldBe 1705276800000
        parseEpubDate(" 2024-01-15\n", utc) shouldBe 1705276800000
    }

    @Test
    fun `parses a year and month or a year alone`() {
        parseEpubDate("2024-01", utc) shouldBe 1704067200000
        parseEpubDate("2024", utc) shouldBe 1704067200000
    }

    @Test
    fun `returns null for text that isn't a date`() {
        parseEpubDate("January 2024", utc) shouldBe null
        parseEpubDate("", utc) shouldBe null
    }
}
