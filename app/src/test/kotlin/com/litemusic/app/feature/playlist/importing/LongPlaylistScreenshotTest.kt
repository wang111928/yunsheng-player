package com.litemusic.app.feature.playlist.importing

import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class LongPlaylistScreenshotTest {
    // ML Kit coordinates captured on the user's 1260 x 8246 screenshot, not invented boxes.
    private fun actualLines(): List<OcrLine> = Json.parseToJsonElement(
        javaClass.getResource("/importing/long-playlist-28-native.json")!!.readText(),
    ).jsonArray.map { element ->
        val obj = element.jsonObject
        OcrLine(obj.getValue("text").jsonPrimitive.content,
            obj.getValue("left").jsonPrimitive.int, obj.getValue("top").jsonPrimitive.int,
            obj.getValue("width").jsonPrimitive.int, obj.getValue("height").jsonPrimitive.int)
    }

    @Test fun actualLongPlaylistProduces28RowsWithoutInterfaceTextOrSubtitles() {
        val qualityRows = qualityBadgePlaylistRows(actualLines())
        assertNotNull(qualityRows)
        assertEquals(28, qualityRows!!.size)
        assertTrue(qualityRows.all { it.artist.isNotBlank() })
        assertEquals("偏偏要", qualityRows.first().title)
        assertEquals("星河万里", qualityRows.last().title)
        assertEquals("偏偏要", qualityRows.first().album)
        assertEquals(qualityRows, parseImportedText(encodeScreenshotSongs(qualityRows)))

        val queries = parseImportedSongText(orderedOcrText(actualLines()))
        assertEquals(28, queries.size)
        assertTrue(queries.all { it.artist.isNotBlank() })
        assertFalse(queries.any { it.title.contains("播放") || it.title.contains("首·") || it.title.contains("收藏") })
        assertFalse(queries.any { it.title.contains("母带") || it.artist.contains("母带") })
        assertEquals("偏偏要", queries.first().title)
        assertEquals("星河万里", queries.last().title)
    }

    @Test fun a120SongListDoesNotTurnSubtitleRowsIntoAnother120Songs() {
        val prototype = qualityBadgeSongRows(actualLines())!!.first()
        val metadata = checkNotNull(prototype.metadata)
        val subtitleOffset = metadata.top - prototype.title.top
        val lines = (1..120).flatMap { index ->
            val top = 600 + index * 220
            listOf(prototype.title.copy(text = "曲目$index", top = top),
                metadata.copy(top = top + subtitleOffset))
        }
        val rows = checkNotNull(qualityBadgePlaylistRows(lines))
        assertEquals(120, rows.size)
        assertEquals(120, parseImportedText(encodeScreenshotSongs(rows)).size)
        assertTrue(rows.all { it.artist.isNotBlank() })
        assertEquals("曲目1", rows.first().title)
        assertEquals("曲目120", rows.last().title)
    }
}
