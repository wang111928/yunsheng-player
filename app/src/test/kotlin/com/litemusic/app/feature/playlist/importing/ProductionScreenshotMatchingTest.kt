package com.litemusic.app.feature.playlist.importing

import com.litemusic.shared.model.Song
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.int
import org.junit.Assert.*
import org.junit.Test

class ProductionScreenshotMatchingTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun fixture(name: String) = checkNotNull(javaClass.getResource("/importing/$name")).readText()

    @Test fun capturedSearchCandidatesConfirmOnlyTheSourceRecordings() {
        val queries = parseImportedText(fixture("long-playlist-28-production.json"))
        val candidates = json.parseToJsonElement(fixture("long-playlist-28-search-candidates.json")).jsonArray
            .associate { row -> row.jsonObject.let { entry ->
                entry.getValue("queryIndex").jsonPrimitive.int to json.decodeFromJsonElement(
                    kotlinx.serialization.builtins.ListSerializer(Song.serializer()), entry.getValue("songs"))
            } }
        assertEquals(28, queries.size)
        val expected = listOf(2655815491L,2076483080L,3379996850L,2615449509L,2699392313L,1818343748L,
            1498076671L,null,1807381939L,1443895170L,1412559986L,1430643739L,1467971543L,1358848433L,
            null,1399112638L,1805105816L,1463399498L,1468515491L,1410210736L,1848190450L,483937795L,
            1500569811L,1922588128L,1336205537L,1456890009L,1867217766L,1843704418L)
        val failures = mutableListOf<String>()
        queries.forEachIndexed { index, query ->
            val match = matchImportedSong(query, candidates[index].orEmpty())
            val id = expected[index]
            if (id == null) {
                assertFalse("No source recording in captured search: ${query.title}", match.selectedByDefault)
            } else if (!match.selectedByDefault || match.song?.id != id) {
                failures += "$index ${query.title}: id=${match.song?.id}, confidence=${match.confidence}, ${match.reason}"
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test fun officialAlbumTrackListRecoversTheOriginalWithoutPickingItsDjOrGuitarVersions() {
        val query = parseImportedText(fixture("long-playlist-28-production.json"))[14]
        val songs = json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(Song.serializer()),
            fixture("season-album-official-tracks.json").removePrefix("\uFEFF"))
        assertEquals(8, songs.size)
        val match = matchImportedSong(query, songs)
        assertTrue(match.selectedByDefault)
        assertEquals(1807537867L, match.song?.id)
        assertEquals("四季予你", match.song?.name)
    }
}
