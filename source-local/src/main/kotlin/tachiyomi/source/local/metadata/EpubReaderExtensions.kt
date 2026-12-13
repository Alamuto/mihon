package tachiyomi.source.local.metadata

import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import mihon.core.archive.EpubReader
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.Year
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Fills manga and chapter metadata using this epub file's metadata.
 */
fun EpubReader.fillMetadata(manga: SManga, chapter: SChapter) {
    val ref = getPackageHref()
    val doc = getPackageDocument(ref)

    val title = doc.getElementsByTag("dc:title").first()
    val creator = doc.getElementsByTag("dc:creator").first()
    val description = doc.getElementsByTag("dc:description").first()
    var date = doc.getElementsByTag("dc:date").first()
    if (date == null) {
        date = doc.select("meta[property=dcterms:modified]").first()
    }

    creator?.text()?.let { manga.author = it }
    description?.text()?.let { manga.description = it }

    title?.text()?.let { chapter.name = it }

    doc.getElementsByTag("dc:publisher").eachText()
        .ifEmpty { listOfNotNull(creator?.text()) }
        .takeIf { it.isNotEmpty() }
        ?.let { chapter.scanlators = it }

    date?.text()?.let(::parseEpubDate)?.let { chapter.date_upload = it }
}

/**
 * Parses an epub date, which follows ISO 8601 but may leave out the time or even the month and day, into epoch
 * milliseconds. Dates without a time are taken at the start of the day in [zone].
 */
internal fun parseEpubDate(text: String, zone: ZoneId = ZoneId.systemDefault()): Long? {
    val value = text.trim()
    val parsers = listOf<(String) -> Long>(
        { OffsetDateTime.parse(it).toInstant().toEpochMilli() },
        { OffsetDateTime.parse(it, OFFSET_WITHOUT_COLON).toInstant().toEpochMilli() },
        { LocalDateTime.parse(it).atZone(zone).toInstant().toEpochMilli() },
        { LocalDate.parse(it).atStartOfDay(zone).toInstant().toEpochMilli() },
        { YearMonth.parse(it).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli() },
        { Year.parse(it).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli() },
    )
    return parsers.firstNotNullOfOrNull { parse ->
        try {
            parse(value)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}

private val OFFSET_WITHOUT_COLON = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssZ")
