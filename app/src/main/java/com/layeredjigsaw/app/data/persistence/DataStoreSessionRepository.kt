package com.layeredjigsaw.app.data.persistence

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.PieceLocation
import com.layeredjigsaw.app.domain.model.SavedPieceState
import com.layeredjigsaw.app.domain.model.SavedPuzzleSession
import com.layeredjigsaw.app.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class DataStoreSessionRepository(
    private val dataStore: DataStore<Preferences>,
    private val json: Json = defaultJson()
) : SessionRepository {

    override val sessionFlow: Flow<SavedPuzzleSession?> = dataStore.data.map { prefs ->
        decodeSession(prefs[KEY_SESSION_JSON])
    }

    override suspend fun saveSession(session: SavedPuzzleSession) {
        dataStore.edit { prefs ->
            prefs[KEY_SESSION_JSON] = encodeSession(session)
        }
    }

    override suspend fun clearSession() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_SESSION_JSON)
        }
    }

    private fun decodeSession(raw: String?): SavedPuzzleSession? {
        val dto = raw?.takeIf { it.isNotBlank() }?.let { content ->
            runCatching { json.decodeFromString(SessionDto.serializer(), content) }.getOrNull()
        } ?: return null
        return toSavedSession(dto)
    }

    private fun toSavedSession(dto: SessionDto): SavedPuzzleSession? {
        val levelId = dto.levelId.trim().takeIf { it.isNotEmpty() } ?: return null
        val rank = DifficultyRank.entries.firstOrNull { it.name == dto.rank } ?: DifficultyRank.BRONZE
        val activeLayer = LayerId.entries.firstOrNull { it.name == dto.activeLayer } ?: LayerId.BACK
        val pieces = dto.placedPieces.mapNotNull { pieceDto ->
            val pieceId = pieceDto.pieceId.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val location = PieceLocation.entries.firstOrNull { it.name == pieceDto.location } ?: PieceLocation.ON_BOARD
            val clusterId = pieceDto.clusterId.trim().takeIf { it.isNotEmpty() } ?: pieceId
            SavedPieceState(
                pieceId = pieceId,
                x = pieceDto.x,
                y = pieceDto.y,
                location = location,
                clusterId = clusterId
            )
        }

        return SavedPuzzleSession(
            levelId = levelId,
            rank = rank,
            seed = dto.seed,
            activeLayer = activeLayer,
            ghostCharges = dto.ghostCharges.coerceAtLeast(0),
            aimCharges = dto.aimCharges.coerceAtLeast(0),
            ghostRechargesUsed = dto.ghostRechargesUsed.coerceAtLeast(0),
            aimRechargesUsed = dto.aimRechargesUsed.coerceAtLeast(0),
            autoZoomEnabled = dto.autoZoomEnabled,
            placedPieces = pieces
        )
    }

    private fun encodeSession(session: SavedPuzzleSession): String {
        val dto = SessionDto(
            levelId = session.levelId,
            rank = session.rank.name,
            seed = session.seed,
            activeLayer = session.activeLayer.name,
            ghostCharges = session.ghostCharges.coerceAtLeast(0),
            aimCharges = session.aimCharges.coerceAtLeast(0),
            ghostRechargesUsed = session.ghostRechargesUsed.coerceAtLeast(0),
            aimRechargesUsed = session.aimRechargesUsed.coerceAtLeast(0),
            autoZoomEnabled = session.autoZoomEnabled,
            placedPieces = session.placedPieces.map { piece ->
                SavedPieceDto(
                    pieceId = piece.pieceId,
                    x = piece.x,
                    y = piece.y,
                    location = piece.location.name,
                    clusterId = piece.clusterId
                )
            }
        )
        return json.encodeToString(SessionDto.serializer(), dto)
    }

    @Serializable
    private data class SessionDto(
        val levelId: String,
        val rank: String,
        val seed: Long,
        val activeLayer: String,
        val ghostCharges: Int = 2,
        val aimCharges: Int = 1,
        val ghostRechargesUsed: Int = 0,
        val aimRechargesUsed: Int = 0,
        val autoZoomEnabled: Boolean = false,
        val placedPieces: List<SavedPieceDto> = emptyList()
    )

    @Serializable
    private data class SavedPieceDto(
        val pieceId: String,
        val x: Float,
        val y: Float,
        val location: String,
        val clusterId: String
    )

    companion object {
        private val KEY_SESSION_JSON = stringPreferencesKey("active_session_json")

        fun defaultJson(): Json = Json { ignoreUnknownKeys = true }
    }
}
