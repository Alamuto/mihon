package mihon.core.archive

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.parser.Parser
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.InputStream

/**
 * Wrapper over ArchiveReader to load files in epub format.
 */
class EpubReader(private val reader: ArchiveReader) : Closeable by reader {

    /**
     * Path separator used by this epub.
     */
    private val pathSeparator = getPathSeparator()

    /**
     * Returns an input stream for reading the contents of the specified zip file entry.
     */
    fun getInputStream(entryName: String): InputStream? {
        return reader.getInputStream(entryName)
    }

    /**
     * Returns the path of all the images found in the epub file.
     */
    fun getImagesFromPages(): List<String> {
        val ref = getPackageHref()
        val doc = getPackageDocument(ref)
        val pages = getPagesFromDocument(doc)
        return getImagesFromPages(pages, ref)
    }

    /**
     * Returns the path to the package document.
     */
    fun getPackageHref(): String {
        val meta = getInputStream(resolveZipPath("META-INF", "container.xml"))
        if (meta != null) {
            val metaDoc = meta.use { Jsoup.parse(it, null, "", Parser.xmlParser()) }
            val path = metaDoc.getElementsByTag("rootfile").first()?.attr("full-path")
            if (path != null) {
                return path
            }
        }
        return resolveZipPath("OEBPS", "content.opf")
    }

    /**
     * Returns the package document where all the files are listed.
     */
    fun getPackageDocument(ref: String): Document {
        return getInputStream(ref)!!.use { Jsoup.parse(it, null, "", Parser.xmlParser()) }
    }

    /**
     * Returns all the pages from the epub.
     */
    private fun getPagesFromDocument(document: Document): List<String> {
        val pages = document.select("manifest > item")
            .filter { node -> "application/xhtml+xml" == node.attr("media-type") }
            .associateBy { it.attr("id") }

        val spine = document.select("spine > itemref").map { it.attr("idref") }
        return spine.mapNotNull { pages[it] }.map { it.attr("href") }
    }

    /**
     * Returns all the images contained in every page from the epub.
     */
    private fun getImagesFromPages(pages: List<String>, packageHref: String): List<String> {
        val result = mutableListOf<String>()
        val basePath = getParentDirectory(packageHref)
        pages.forEach { page ->
            val entryPath = resolveZipPath(basePath, page)
            val document = getInputStream(entryPath)!!.use { Jsoup.parse(it, null, "") }
            val imageBasePath = getParentDirectory(entryPath)

            document.allElements.forEach {
                when (it.tagName()) {
                    "img" -> result.add(resolveZipPath(imageBasePath, it.attr("src")))
                    "image" -> result.add(resolveZipPath(imageBasePath, it.attr("xlink:href")))
                }
            }
        }

        return result
    }

    /**
     * Returns the path separator used by the epub file.
     */
    private fun getPathSeparator(): String {
        val meta = getInputStream("META-INF\\container.xml")
        return if (meta != null) {
            meta.close()
            "\\"
        } else {
            "/"
        }
    }

    private fun resolveZipPath(basePath: String, relativePath: String): String {
        return resolveZipPath(basePath, relativePath, pathSeparator)
    }

    /**
     * Gets the parent directory of a path.
     */
    private fun getParentDirectory(path: String): String {
        val separatorIndex = path.lastIndexOf(pathSeparator)
        return if (separatorIndex >= 0) {
            path.substring(0, separatorIndex)
        } else {
            ""
        }
    }
}

/**
 * Resolves [relativePath], a link from an epub document, against [basePath] into the name of a zip entry whose
 * directories are split by [separator].
 */
internal fun resolveZipPath(basePath: String, relativePath: String, separator: String): String {
    // Links are URIs, so they can carry a fragment and percent-encoded characters and always use "/"
    val path = decodePercentEncoding(relativePath.substringBefore('#'))
    val isAbsolute = path.startsWith("/") || path.startsWith(separator)

    val segments = if (isAbsolute) mutableListOf() else basePath.splitPath(separator).toMutableList()
    path.splitPath(separator).forEach { segment ->
        when (segment) {
            "." -> Unit
            ".." -> segments.removeLastOrNull()
            else -> segments.add(segment)
        }
    }
    return segments.joinToString(separator)
}

private fun String.splitPath(separator: String): List<String> {
    return split("/", separator).filter { it.isNotEmpty() }
}

private fun decodePercentEncoding(value: String): String {
    if ('%' !in value) return value

    val bytes = ByteArrayOutputStream()
    var index = 0
    while (index < value.length) {
        val char = value[index]
        val highDigit = value.getOrNull(index + 1)?.digitToIntOrNull(16)
        val lowDigit = value.getOrNull(index + 2)?.digitToIntOrNull(16)
        val decodedByte = if (char == '%' && highDigit != null && lowDigit != null) highDigit * 16 + lowDigit else null
        if (decodedByte != null) {
            bytes.write(decodedByte)
            index += 3
        } else {
            bytes.write(char.toString().toByteArray(Charsets.UTF_8))
            index += 1
        }
    }
    return bytes.toString(Charsets.UTF_8.name())
}
