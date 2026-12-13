package mihon.core.archive

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ResolveZipPathTest {

    @Test
    fun `resolves a link next to the document`() {
        resolveZipPath("OEBPS/Text", "page1.xhtml", "/") shouldBe "OEBPS/Text/page1.xhtml"
    }

    @Test
    fun `resolves parent directory links`() {
        resolveZipPath("OEBPS/Text", "../Images/001.jpg", "/") shouldBe "OEBPS/Images/001.jpg"
    }

    @Test
    fun `resolves links from the root of the archive`() {
        resolveZipPath("", "OEBPS/content.opf", "/") shouldBe "OEBPS/content.opf"
        resolveZipPath("OEBPS/Text", "/OEBPS/Images/001.jpg", "/") shouldBe "OEBPS/Images/001.jpg"
    }

    @Test
    fun `decodes percent-encoded characters`() {
        resolveZipPath("OEBPS", "Images/Page%20001%C3%A9.jpg", "/") shouldBe "OEBPS/Images/Page 001é.jpg"
    }

    @Test
    fun `keeps a percent sign that doesn't start an escape`() {
        resolveZipPath("OEBPS", "100%.jpg", "/") shouldBe "OEBPS/100%.jpg"
    }

    @Test
    fun `drops the fragment`() {
        resolveZipPath("OEBPS", "page1.xhtml#start", "/") shouldBe "OEBPS/page1.xhtml"
    }

    @Test
    fun `uses the archive's backslash separator for links written with slashes`() {
        resolveZipPath("OEBPS\\Text", "../Images/001.jpg", "\\") shouldBe "OEBPS\\Images\\001.jpg"
    }

    @Test
    fun `ignores current directory segments and extra separators`() {
        resolveZipPath("OEBPS//Text", "./Images//001.jpg", "/") shouldBe "OEBPS/Text/Images/001.jpg"
    }
}
