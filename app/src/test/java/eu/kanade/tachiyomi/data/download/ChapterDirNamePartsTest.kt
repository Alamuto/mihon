package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.util.lang.Hash.md5
import eu.kanade.tachiyomi.util.storage.DiskUtil
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ChapterDirNamePartsTest {

    private val url = "/chapter/1"

    @Test
    fun `uses the chapter name when there is no scanlator`() {
        ChapterDirNameParts("Chapter 1", null, url).dirName(disallowNonAscii = false, enableHash = false) shouldBe
            "Chapter 1"
        ChapterDirNameParts("Chapter 1", " ", url).dirName(disallowNonAscii = false, enableHash = false) shouldBe
            "Chapter 1"
    }

    @Test
    fun `puts the scanlator before the chapter name`() {
        ChapterDirNameParts("Chapter 1", "Group", url).dirName(disallowNonAscii = false, enableHash = false) shouldBe
            "Group_Chapter 1"
    }

    @Test
    fun `names a chapter without a name`() {
        ChapterDirNameParts("  ", null, url).dirName(disallowNonAscii = false, enableHash = false) shouldBe "Chapter"
    }

    @Test
    fun `replaces characters that folders can't hold`() {
        ChapterDirNameParts("Ch. 1: Start?", "A/B", url).dirName(disallowNonAscii = false, enableHash = false) shouldBe
            "A_B_Ch. 1_ Start_"
    }

    @Test
    fun `adds the hash of the chapter url`() {
        ChapterDirNameParts("Chapter 1", null, url).dirName(disallowNonAscii = false, enableHash = true) shouldBe
            "Chapter 1_${md5(url).take(6)}"
    }

    @Test
    fun `encodes non-ASCII characters when they are disallowed`() {
        ChapterDirNameParts("é", null, url).dirName(disallowNonAscii = true, enableHash = false) shouldBe "c3a9"
    }

    @Test
    fun `leaves room for the hash and archive extension in long names`() {
        val dirName = ChapterDirNameParts(
            "あ".repeat(200),
            null,
            url,
        ).dirName(disallowNonAscii = false, enableHash = true)

        "$dirName.cbz".toByteArray().size shouldBeLessThanOrEqual DiskUtil.MAX_FILE_NAME_BYTES
    }

    @Test
    fun `keeps the 0_21_0 name with an unsanitized scanlator`() {
        val parts = ChapterDirNameParts(".Chapter 1", "Group", url)

        parts.splitDirName(disallowNonAscii = false, enableHash = false, sanitizeScanlator = false) shouldBe
            "Group_Chapter 1"
    }
}
