package com.layeredjigsaw.app.data.catalog

import com.layeredjigsaw.app.domain.model.CharacterDefinition
import com.layeredjigsaw.app.domain.model.LevelDefinition
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class LevelCatalogParser(
    private val json: Json = defaultJson()
) {

    fun parse(rawJson: String): List<CharacterDefinition> {
        val dto = rawJson.takeIf { it.isNotBlank() }?.let { content ->
            runCatching { json.decodeFromString(CatalogDto.serializer(), content) }.getOrNull()
        }
        return dto?.characters.orEmpty().mapNotNull(::toCharacterDefinition)
    }

    private fun toCharacterDefinition(raw: CharacterDto): CharacterDefinition? {
        val id = raw.id?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val name = raw.name?.trim()?.takeIf { it.isNotEmpty() } ?: id
        val subtitle = raw.subtitle?.trim().orEmpty()
        val portrait = raw.portraitAsset?.trim().orEmpty()
        val normalizedLevels = raw.levels.orEmpty()
            .mapIndexedNotNull { index, levelDto ->
                toLevelDefinition(raw = levelDto, characterId = id, fallbackOrder = index + 1)
            }
            .sortedBy { it.orderIndex }

        return CharacterDefinition(
            id = id,
            name = name,
            subtitle = subtitle,
            portraitAsset = portrait,
            isAvailable = raw.isAvailable ?: normalizedLevels.isNotEmpty(),
            levels = normalizedLevels
        )
    }

    private fun toLevelDefinition(raw: LevelDto, characterId: String, fallbackOrder: Int): LevelDefinition? {
        val id = raw.id?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val order = raw.orderIndex?.takeIf { it >= 1 } ?: fallbackOrder
        val title = raw.title?.trim()?.takeIf { it.isNotEmpty() } ?: id

        return LevelDefinition(
            id = id,
            characterId = characterId,
            orderIndex = order,
            title = title,
            narrativeText = raw.narrativeText?.trim().orEmpty(),
            narrativeSilver = raw.narrativeSilver?.trim().orEmpty(),
            narrativeGold = raw.narrativeGold?.trim().orEmpty(),
            themeColorHex = normalizeHexColor(raw.themeColorHex, DEFAULT_THEME_COLOR_HEX),
            uiColorHex = normalizeHexColor(raw.uiColorHex, DEFAULT_UI_COLOR_HEX),
            backLayerAsset = raw.backLayerAsset?.trim().orEmpty(),
            middleLayerAsset = raw.middleLayerAsset?.trim().orEmpty(),
            frontLayerAsset = raw.frontLayerAsset?.trim().orEmpty(),
            museumVideoAsset = raw.museumVideoAsset?.trim()?.takeIf { it.isNotEmpty() },
            musicBackAsset = raw.musicBackAsset?.trim()?.takeIf { it.isNotEmpty() },
            musicMiddleAsset = raw.musicMiddleAsset?.trim()?.takeIf { it.isNotEmpty() },
            musicFrontAsset = raw.musicFrontAsset?.trim()?.takeIf { it.isNotEmpty() },
            isSecret = raw.isSecret ?: (order >= SECRET_ORDER_THRESHOLD)
        )
    }

    private fun normalizeHexColor(raw: String?, fallback: String): String {
        val trimmed = raw?.trim().orEmpty()
        return if (HEX_COLOR_REGEX.matches(trimmed)) trimmed.uppercase() else fallback
    }

    @Serializable
    private data class CatalogDto(
        val characters: List<CharacterDto>? = null
    )

    @Serializable
    private data class CharacterDto(
        val id: String? = null,
        val name: String? = null,
        val subtitle: String? = null,
        val portraitAsset: String? = null,
        val isAvailable: Boolean? = null,
        val levels: List<LevelDto>? = null
    )

    @Serializable
    private data class LevelDto(
        val id: String? = null,
        val orderIndex: Int? = null,
        val title: String? = null,
        val narrativeText: String? = null,
        val narrativeSilver: String? = null,
        val narrativeGold: String? = null,
        val themeColorHex: String? = null,
        val uiColorHex: String? = null,
        val backLayerAsset: String? = null,
        val middleLayerAsset: String? = null,
        val frontLayerAsset: String? = null,
        val museumVideoAsset: String? = null,
        val musicBackAsset: String? = null,
        val musicMiddleAsset: String? = null,
        val musicFrontAsset: String? = null,
        val isSecret: Boolean? = null
    )

    companion object {
        const val DEFAULT_THEME_COLOR_HEX = "#F9F7F2"
        const val DEFAULT_UI_COLOR_HEX = "#3F3F3F"
        private const val SECRET_ORDER_THRESHOLD = 5
        private val HEX_COLOR_REGEX = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")

        fun defaultJson(): Json = Json {
            ignoreUnknownKeys = true
            isLenient = false
        }
    }
}
