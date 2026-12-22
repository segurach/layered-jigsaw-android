package com.layeredjigsaw.app.data.catalog

import android.content.res.AssetManager
import com.layeredjigsaw.app.domain.model.CharacterDefinition
import com.layeredjigsaw.app.domain.repository.LevelRepository
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AssetLevelRepository(
    private val assetManager: AssetManager,
    private val parser: LevelCatalogParser = LevelCatalogParser(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val catalogAssetPath: String = DEFAULT_CATALOG_PATH
) : LevelRepository {

    override suspend fun loadCharacters(): List<CharacterDefinition> = withContext(ioDispatcher) {
        try {
            val rawJson = assetManager.open(catalogAssetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
            parser.parse(rawJson)
        } catch (_: IOException) {
            emptyList()
        }
    }

    companion object {
        const val DEFAULT_CATALOG_PATH = "levels_catalog.json"
    }
}
