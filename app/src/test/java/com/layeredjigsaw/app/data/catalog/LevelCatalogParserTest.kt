package com.layeredjigsaw.app.data.catalog

import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.jupiter.api.Test

class LevelCatalogParserTest {

    private val parser = LevelCatalogParser()

    @Test
    fun `parses valid catalog and normalizes colors and secret flags`() {
        val json = """
            {
              "characters": [
                {
                  "id": "artist",
                  "name": "L'Artiste",
                  "subtitle": "Atelier",
                  "portraitAsset": "puzzles/artist/portrait.webp",
                  "levels": [
                    {
                      "id": "artist_1",
                      "orderIndex": 1,
                      "title": "Matin calme",
                      "themeColorHex": "#e6d8c3",
                      "uiColorHex": "invalid-hex",
                      "backLayerAsset": "puzzles/artist/l1_back.webp",
                      "middleLayerAsset": "puzzles/artist/l1_mid.webp",
                      "frontLayerAsset": "puzzles/artist/l1_front.webp"
                    },
                    {
                      "id": "artist_5",
                      "orderIndex": 5,
                      "title": "Atelier caché"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val characters = parser.parse(json)

        assertThat(characters).hasSize(1)
        val artist = characters.single()
        assertThat(artist.isAvailable).isTrue()
        assertThat(artist.levels).hasSize(2)

        val level1 = artist.levels[0]
        assertThat(level1.themeColorHex).isEqualTo("#E6D8C3")
        assertThat(level1.uiColorHex).isEqualTo(LevelCatalogParser.DEFAULT_UI_COLOR_HEX)
        assertThat(level1.isSecret).isFalse()

        val level6 = artist.levels[1]
        assertThat(level6.isSecret).isTrue()
        assertThat(level6.themeColorHex).isEqualTo(LevelCatalogParser.DEFAULT_THEME_COLOR_HEX)
    }

    @Test
    fun `filters out malformed entries with blank IDs and handles corrupt JSON safely`() {
        val partialJson = """
            {
              "characters": [
                { "id": "   ", "name": "Ignored" },
                {
                  "id": "artist",
                  "levels": [
                    { "id": "", "title": "Bad" },
                    { "id": "artist_1", "title": "Good" }
                  ]
                }
              ]
            }
        """.trimIndent()

        val parsed = parser.parse(partialJson)
        assertThat(parsed).hasSize(1)
        assertThat(parsed.single().levels.map { it.id }).containsExactly("artist_1")
        assertThat(parser.parse("{ not valid json")).isEmpty()
        assertThat(parser.parse("")).isEmpty()
    }

    @Test
    fun `bundled levels_catalog json parses cleanly and references existing assets`() {
        val assetsDir = File("src/main/assets")
        val catalogFile = File(assetsDir, "levels_catalog.json")
        assertThat(catalogFile.exists()).isTrue()

        val characters = parser.parse(catalogFile.readText(Charsets.UTF_8))
        assertThat(characters).isNotEmpty()

        characters.forEach { character ->
            assertThat(character.levels).isNotEmpty()
            assertThat(File(assetsDir, character.portraitAsset).exists()).isTrue()

            character.levels.forEach { level ->
                assertThat(File(assetsDir, level.backLayerAsset).exists()).isTrue()
                assertThat(File(assetsDir, level.middleLayerAsset).exists()).isTrue()
                assertThat(File(assetsDir, level.frontLayerAsset).exists()).isTrue()
                level.museumVideoAsset?.let { video ->
                    assertThat(File(assetsDir, video).exists()).isTrue()
                }
            }
        }
    }
}
