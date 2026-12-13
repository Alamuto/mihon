package eu.kanade.tachiyomi.util.storage

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class DiskUtilTest {

    @Test
    fun `replaces characters that FAT can't hold`() {
        DiskUtil.buildValidFilename("a/b\\c:d*e?f\"g<h>i|j") shouldBe "a_b_c_d_e_f_g_h_i_j"
    }

    @Test
    fun `strips leading and trailing dots and spaces`() {
        DiskUtil.buildValidFilename(" ..name.. ") shouldBe "name"
    }

    @Test
    fun `names an empty file`() {
        DiskUtil.buildValidFilename(" . ") shouldBe "(invalid)"
    }

    @Test
    fun `keeps non-ASCII characters unless they are disallowed`() {
        DiskUtil.buildValidFilename("é") shouldBe "é"
        DiskUtil.buildValidFilename("é", disallowNonAscii = true) shouldBe "c3a9"
    }

    @Test
    fun `truncates without splitting a character`() {
        // "é" takes 2 bytes, so 3 bytes only fit one
        DiskUtil.truncateToLength("éé", 3) shouldBe "é"
        DiskUtil.truncateToLength("abc", 3) shouldBe "abc"
    }
}
